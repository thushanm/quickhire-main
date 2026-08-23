#!/usr/bin/env bash
set -Eeuo pipefail

: "${PROJECT_ID:?Set PROJECT_ID to your Google Cloud project ID}"

REGION="${REGION:-asia-southeast1}"
ARTIFACT_REPOSITORY="${ARTIFACT_REPOSITORY:-quickhire}"
SQL_INSTANCE="${SQL_INSTANCE:-quickhire-mysql}"
SQL_TIER="${SQL_TIER:-db-f1-micro}"
DB_USER="${DB_USER:-quickhire}"
DB_SECRET="${DB_SECRET:-quickhire-db-password}"
GCS_BUCKET="${GCS_BUCKET:-${PROJECT_ID}-quickhire-files}"
RUNTIME_SERVICE_ACCOUNT="${RUNTIME_SERVICE_ACCOUNT:-quickhire-runtime}"
DEPLOY_FRONTEND="${DEPLOY_FRONTEND:-true}"
BOOTSTRAP_INFRA="${BOOTSTRAP_INFRA:-true}"
IMAGE_TAG="${IMAGE_TAG:-$(date -u +%Y%m%d-%H%M%S)}"

export CLOUDSDK_CORE_DISABLE_PROMPTS=1

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
RUNTIME_SERVICE_ACCOUNT_EMAIL="${RUNTIME_SERVICE_ACCOUNT}@${PROJECT_ID}.iam.gserviceaccount.com"
IMAGE_ROOT="${REGION}-docker.pkg.dev/${PROJECT_ID}/${ARTIFACT_REPOSITORY}"

log() {
  printf '\n==> %s\n' "$1"
}

require_command() {
  if ! command -v "$1" >/dev/null 2>&1; then
    printf 'Required command not found: %s\n' "$1" >&2
    exit 1
  fi
}

require_source() {
  if [[ ! -f "${ROOT_DIR}/$1/pom.xml" && ! -f "${ROOT_DIR}/$1/package.json" ]]; then
    printf 'Source directory is incomplete: %s\n' "$1" >&2
    printf 'Clone the complete repository with: git clone <repository-url>\n' >&2
    exit 1
  fi
}

service_url() {
  gcloud run services describe "$1" \
    --project "$PROJECT_ID" \
    --region "$REGION" \
    --format='value(status.url)'
}

build_image() {
  local service_name="$1"
  local source_directory="$2"
  local image="${IMAGE_ROOT}/${service_name}:${IMAGE_TAG}"
  local build_id
  local build_status

  log "Building ${service_name}"
  build_id="$(
    gcloud builds submit "${ROOT_DIR}/${source_directory}" \
      --project "$PROJECT_ID" \
      --region "$REGION" \
      --tag "$image" \
      --async \
      --format='value(id)' \
      --quiet
  )"

  if [[ -z "$build_id" ]]; then
    printf 'Cloud Build did not return a build ID for %s.\n' "$service_name" >&2
    exit 1
  fi

  printf 'Cloud Build details: https://console.cloud.google.com/cloud-build/builds;region=%s/%s?project=%s\n' \
    "$REGION" "$build_id" "$PROJECT_ID"

  while true; do
    build_status="$(gcloud builds describe "$build_id" \
      --project "$PROJECT_ID" \
      --region "$REGION" \
      --format='value(status)' \
      --quiet)"

    case "$build_status" in
      PENDING|QUEUED|WORKING|STATUS_UNKNOWN)
        printf 'Cloud Build %s status: %s\n' "$build_id" "$build_status"
        sleep 10
        ;;
      SUCCESS)
        printf 'Cloud Build %s completed successfully.\n' "$build_id"
        break
        ;;
      FAILURE|INTERNAL_ERROR|TIMEOUT|CANCELLED|EXPIRED)
        printf 'Cloud Build %s ended with status %s. Open the details URL above for logs.\n' \
          "$build_id" "$build_status" >&2
        exit 1
        ;;
      *)
        printf 'Cloud Build %s returned unexpected status: %s\n' \
          "$build_id" "$build_status" >&2
        exit 1
        ;;
    esac
  done
}

require_command gcloud
require_command curl
require_source "services/quickhire-user-service"
require_source "services/quickhire-job-service"
require_source "services/quickhire-file-service"
require_source "platform/quickhire-api-gateway"
require_source "quickhire-frontend"

if [[ "$BOOTSTRAP_INFRA" == "true" ]]; then
  log "Enabling Google Cloud APIs"
  if ! gcloud services enable \
    serviceusage.googleapis.com \
    run.googleapis.com \
    cloudbuild.googleapis.com \
    artifactregistry.googleapis.com \
    sqladmin.googleapis.com \
    secretmanager.googleapis.com \
    storage.googleapis.com \
    iam.googleapis.com \
    iamcredentials.googleapis.com \
    cloudresourcemanager.googleapis.com \
    --project "$PROJECT_ID" \
    --quiet; then
    printf 'Unable to enable the required Google Cloud APIs.\n' >&2
    printf 'Grant the deployment identity roles/serviceusage.serviceUsageAdmin, or enable the APIs once as a project administrator.\n' >&2
    exit 1
  fi

  log "Creating the Artifact Registry repository"
  if ! gcloud artifacts repositories describe "$ARTIFACT_REPOSITORY" \
      --project "$PROJECT_ID" --location "$REGION" >/dev/null 2>&1; then
    gcloud artifacts repositories create "$ARTIFACT_REPOSITORY" \
      --project "$PROJECT_ID" \
      --location "$REGION" \
      --repository-format docker \
      --description "QuickHire container images" \
      --quiet
  fi

  log "Creating the Cloud Run runtime service account"
  if ! gcloud iam service-accounts describe "$RUNTIME_SERVICE_ACCOUNT_EMAIL" \
      --project "$PROJECT_ID" >/dev/null 2>&1; then
    gcloud iam service-accounts create "$RUNTIME_SERVICE_ACCOUNT" \
      --project "$PROJECT_ID" \
      --display-name "QuickHire Cloud Run runtime" \
      --quiet
  fi

  gcloud projects add-iam-policy-binding "$PROJECT_ID" \
    --member "serviceAccount:${RUNTIME_SERVICE_ACCOUNT_EMAIL}" \
    --role roles/cloudsql.client \
    --condition=None \
    --quiet >/dev/null

  log "Creating the Cloud SQL MySQL instance"
  if ! gcloud sql instances describe "$SQL_INSTANCE" \
      --project "$PROJECT_ID" >/dev/null 2>&1; then
    gcloud sql instances create "$SQL_INSTANCE" \
      --project "$PROJECT_ID" \
      --region "$REGION" \
      --database-version MYSQL_8_0 \
      --tier "$SQL_TIER" \
      --storage-type SSD \
      --storage-size 10GB \
      --availability-type ZONAL \
      --assign-ip \
      --quiet
  fi

  for database_name in quickhire_user quickhire_job; do
    if ! gcloud sql databases describe "$database_name" \
        --instance "$SQL_INSTANCE" --project "$PROJECT_ID" >/dev/null 2>&1; then
      gcloud sql databases create "$database_name" \
        --instance "$SQL_INSTANCE" \
        --project "$PROJECT_ID" \
        --charset utf8mb4 \
        --collation utf8mb4_unicode_ci \
        --quiet
    fi
  done

  log "Creating the database password secret"
  if ! gcloud secrets describe "$DB_SECRET" --project "$PROJECT_ID" >/dev/null 2>&1; then
    gcloud secrets create "$DB_SECRET" \
      --project "$PROJECT_ID" \
      --replication-policy automatic \
      --quiet
  fi

  if [[ -n "${DB_PASSWORD:-}" ]]; then
    database_password="$DB_PASSWORD"
    printf '%s' "$database_password" | gcloud secrets versions add "$DB_SECRET" \
      --project "$PROJECT_ID" --data-file=- --quiet >/dev/null
  elif [[ -z "$(gcloud secrets versions list "$DB_SECRET" --project "$PROJECT_ID" --filter='state=ENABLED' --format='value(name)' --limit=1)" ]]; then
    database_password="$(openssl rand -hex 24)"
    printf '%s' "$database_password" | gcloud secrets versions add "$DB_SECRET" \
      --project "$PROJECT_ID" --data-file=- --quiet >/dev/null
  else
    database_password="$(gcloud secrets versions access latest --secret "$DB_SECRET" --project "$PROJECT_ID")"
  fi

  if gcloud sql users list --instance "$SQL_INSTANCE" --project "$PROJECT_ID" \
      --filter="name=${DB_USER}" --format='value(name)' | grep -Fxq "$DB_USER"; then
    gcloud sql users set-password "$DB_USER" \
      --instance "$SQL_INSTANCE" \
      --project "$PROJECT_ID" \
      --password "$database_password" \
      --quiet
  else
    gcloud sql users create "$DB_USER" \
      --instance "$SQL_INSTANCE" \
      --project "$PROJECT_ID" \
      --password "$database_password" \
      --quiet
  fi
  unset database_password

  gcloud secrets add-iam-policy-binding "$DB_SECRET" \
    --project "$PROJECT_ID" \
    --member "serviceAccount:${RUNTIME_SERVICE_ACCOUNT_EMAIL}" \
    --role roles/secretmanager.secretAccessor \
    --condition=None \
    --quiet >/dev/null

  log "Creating the private Cloud Storage bucket"
  if ! gcloud storage buckets describe "gs://${GCS_BUCKET}" \
      --project "$PROJECT_ID" >/dev/null 2>&1; then
    gcloud storage buckets create "gs://${GCS_BUCKET}" \
      --project "$PROJECT_ID" \
      --location "$REGION" \
      --uniform-bucket-level-access \
      --public-access-prevention \
      --quiet
  fi

  gcloud storage buckets add-iam-policy-binding "gs://${GCS_BUCKET}" \
    --member "serviceAccount:${RUNTIME_SERVICE_ACCOUNT_EMAIL}" \
    --role roles/storage.objectAdmin \
    --quiet >/dev/null
fi

if [[ -z "${PROJECT_NUMBER:-}" ]]; then
  PROJECT_NUMBER="$(gcloud projects describe "$PROJECT_ID" \
    --format='value(projectNumber)' \
    --quiet)"
fi
FRONTEND_DETERMINISTIC_URL="${FRONTEND_DETERMINISTIC_URL:-https://quickhire-frontend-${PROJECT_NUMBER}.${REGION}.run.app}"

SQL_CONNECTION_NAME="$(gcloud sql instances describe "$SQL_INSTANCE" \
  --project "$PROJECT_ID" --format='value(connectionName)' --quiet)"

build_image "user-service" "services/quickhire-user-service"
build_image "job-service" "services/quickhire-job-service"
build_image "file-service" "services/quickhire-file-service"
build_image "api-gateway" "platform/quickhire-api-gateway"
if [[ "$DEPLOY_FRONTEND" == "true" ]]; then
  build_image "frontend" "quickhire-frontend"
elif [[ -z "${FRONTEND_URL:-}" ]]; then
  printf 'Set FRONTEND_URL when DEPLOY_FRONTEND=false.\n' >&2
  exit 1
fi

log "Deploying the user service"
gcloud run deploy quickhire-user-service \
  --project "$PROJECT_ID" \
  --region "$REGION" \
  --image "${IMAGE_ROOT}/user-service:${IMAGE_TAG}" \
  --service-account "$RUNTIME_SERVICE_ACCOUNT_EMAIL" \
  --allow-unauthenticated \
  --port 8080 \
  --cpu 1 \
  --memory 768Mi \
  --min-instances 0 \
  --max-instances 3 \
  --concurrency 80 \
  --timeout 300 \
  --set-env-vars "SPRING_PROFILES_ACTIVE=cloud,SPRING_CONFIG_IMPORT=optional:classpath:/,SPRING_CLOUD_CONFIG_ENABLED=false,CLOUD_SQL_INSTANCE=${SQL_CONNECTION_NAME},DB_NAME=quickhire_user,DB_USER=${DB_USER},EUREKA_ENABLED=false" \
  --set-secrets "DB_PASSWORD=${DB_SECRET}:latest" \
  --quiet
USER_SERVICE_URL="$(service_url quickhire-user-service)"

log "Deploying the job service"
gcloud run deploy quickhire-job-service \
  --project "$PROJECT_ID" \
  --region "$REGION" \
  --image "${IMAGE_ROOT}/job-service:${IMAGE_TAG}" \
  --service-account "$RUNTIME_SERVICE_ACCOUNT_EMAIL" \
  --allow-unauthenticated \
  --port 8080 \
  --cpu 1 \
  --memory 768Mi \
  --min-instances 0 \
  --max-instances 3 \
  --concurrency 80 \
  --timeout 300 \
  --set-env-vars "SPRING_PROFILES_ACTIVE=cloud,SPRING_CONFIG_IMPORT=optional:classpath:/,SPRING_CLOUD_CONFIG_ENABLED=false,CLOUD_SQL_INSTANCE=${SQL_CONNECTION_NAME},DB_NAME=quickhire_job,DB_USER=${DB_USER},USER_SERVICE_URL=${USER_SERVICE_URL},EUREKA_ENABLED=false" \
  --set-secrets "DB_PASSWORD=${DB_SECRET}:latest" \
  --quiet
JOB_SERVICE_URL="$(service_url quickhire-job-service)"

log "Deploying the file service"
gcloud run deploy quickhire-file-service \
  --project "$PROJECT_ID" \
  --region "$REGION" \
  --image "${IMAGE_ROOT}/file-service:${IMAGE_TAG}" \
  --service-account "$RUNTIME_SERVICE_ACCOUNT_EMAIL" \
  --allow-unauthenticated \
  --port 8080 \
  --cpu 1 \
  --memory 768Mi \
  --min-instances 0 \
  --max-instances 3 \
  --concurrency 40 \
  --timeout 300 \
  --set-env-vars "SPRING_PROFILES_ACTIVE=cloud,SPRING_CONFIG_IMPORT=optional:classpath:/,SPRING_CLOUD_CONFIG_ENABLED=false,GCS_BUCKET=${GCS_BUCKET},USER_SERVICE_URL=${USER_SERVICE_URL},FILE_PUBLIC_BASE_URL=https://invalid.local/api/files/download?path=,EUREKA_ENABLED=false" \
  --quiet
FILE_SERVICE_URL="$(service_url quickhire-file-service)"

cors_origin="${FRONTEND_URL:-*}"
log "Deploying the API gateway"
gcloud run deploy quickhire-api-gateway \
  --project "$PROJECT_ID" \
  --region "$REGION" \
  --image "${IMAGE_ROOT}/api-gateway:${IMAGE_TAG}" \
  --service-account "$RUNTIME_SERVICE_ACCOUNT_EMAIL" \
  --allow-unauthenticated \
  --port 8080 \
  --cpu 1 \
  --memory 512Mi \
  --min-instances 0 \
  --max-instances 3 \
  --concurrency 80 \
  --timeout 300 \
  --set-env-vars "SPRING_PROFILES_ACTIVE=cloud,SPRING_CONFIG_IMPORT=optional:classpath:/,SPRING_CLOUD_CONFIG_ENABLED=false,USER_SERVICE_URL=${USER_SERVICE_URL},JOB_SERVICE_URL=${JOB_SERVICE_URL},FILE_SERVICE_URL=${FILE_SERVICE_URL},FRONTEND_URL=${cors_origin},FRONTEND_DETERMINISTIC_URL=${FRONTEND_DETERMINISTIC_URL},EUREKA_ENABLED=false" \
  --quiet
API_GATEWAY_URL="$(service_url quickhire-api-gateway)"

log "Connecting private file downloads through the API gateway"
gcloud run services update quickhire-file-service \
  --project "$PROJECT_ID" \
  --region "$REGION" \
  --update-env-vars "FILE_PUBLIC_BASE_URL=${API_GATEWAY_URL}/api/files/download?path=" \
  --quiet

if [[ "$DEPLOY_FRONTEND" == "true" ]]; then
  log "Deploying the frontend"
  gcloud run deploy quickhire-frontend \
    --project "$PROJECT_ID" \
    --region "$REGION" \
    --image "${IMAGE_ROOT}/frontend:${IMAGE_TAG}" \
    --allow-unauthenticated \
    --port 8080 \
    --cpu 1 \
    --memory 256Mi \
    --min-instances 0 \
    --max-instances 3 \
    --concurrency 80 \
    --timeout 60 \
    --set-env-vars "API_GATEWAY_URL=${API_GATEWAY_URL}" \
    --quiet
  FRONTEND_URL="$(service_url quickhire-frontend)"

  log "Restricting gateway CORS to the deployed frontend"
  gcloud run services update quickhire-api-gateway \
    --project "$PROJECT_ID" \
    --region "$REGION" \
    --update-env-vars "FRONTEND_URL=${FRONTEND_URL},FRONTEND_DETERMINISTIC_URL=${FRONTEND_DETERMINISTIC_URL}" \
    --quiet
fi

log "Verifying the deployed application"
curl --fail --silent --show-error --retry 12 --retry-delay 5 --retry-all-errors \
  "${API_GATEWAY_URL}/actuator/health" >/dev/null
curl --fail --silent --show-error --retry 12 --retry-delay 5 --retry-all-errors \
  "${API_GATEWAY_URL}/api/users" >/dev/null
curl --fail --silent --show-error --retry 12 --retry-delay 5 --retry-all-errors \
  "${FRONTEND_URL}" >/dev/null

upload_probe_status="$(curl --silent --show-error --output /dev/null --write-out '%{http_code}' \
  --request POST \
  --header "Origin: ${FRONTEND_URL}" \
  --form-string 'probe=1' \
  "${API_GATEWAY_URL}/api/files/resume/upload")"
if [[ "$upload_probe_status" != "400" ]]; then
  printf 'Upload route verification failed: expected HTTP 400 for an intentionally incomplete request, received %s.\n' \
    "$upload_probe_status" >&2
  exit 1
fi

printf '\nQuickHire deployment completed successfully.\n'
printf 'Frontend:    %s\n' "$FRONTEND_URL"
printf 'API Gateway: %s\n' "$API_GATEWAY_URL"
printf 'Region:      %s\n' "$REGION"
printf 'Image tag:   %s\n' "$IMAGE_TAG"
