# QuickHire

QuickHire is a React and Spring Boot microservices application. The repository now supports a complete Google Cloud deployment using Cloud Run, Cloud SQL for MySQL, Cloud Storage, Secret Manager, Artifact Registry, and Cloud Build.

## Production architecture

```text
Browser
  -> quickhire-frontend (Cloud Run / Nginx)
  -> quickhire-api-gateway (Cloud Run)
      -> quickhire-user-service (Cloud Run) -> Cloud SQL / quickhire_user
      -> quickhire-job-service (Cloud Run)  -> Cloud SQL / quickhire_job
      -> quickhire-file-service (Cloud Run) -> Cloud Storage
```

The cloud profile uses direct Cloud Run service URLs, so Eureka and Config Server are not required in production. They remain available for the existing local development architecture.

Uploaded files are stored in a private Cloud Storage bucket. Downloads pass through the API gateway, so resumes and logos do not require a public bucket.

## One-command Google Cloud deployment

The first deployment creates billable Google Cloud resources, including a Cloud SQL instance. Review Google Cloud pricing and make sure billing is enabled before running it.

1. Push this complete monorepo to GitHub.
2. Open **Google Cloud Console -> Cloud Shell**.
3. Clone the repository with its submodules:

   ```bash
   git clone YOUR_ROOT_REPOSITORY_URL
   cd quickhire-main
   ```

4. Run the deployment:

   ```bash
   PROJECT_ID=YOUR_GOOGLE_CLOUD_PROJECT_ID \
   REGION=asia-southeast1 \
   bash deploy-gcp.sh
   ```

The script performs all of the following:

- enables the required Google Cloud APIs;
- creates Artifact Registry, a runtime service account, and IAM permissions;
- creates the MySQL Cloud SQL instance and both databases;
- generates and stores the database password in Secret Manager;
- creates a private Cloud Storage bucket;
- builds all five container images with Cloud Build;
- deploys and connects the three backend services, gateway, and frontend;
- verifies the gateway, database connection, and frontend URL.

At completion, the script prints the live frontend and API gateway URLs.

Cloud Build logs remain available in Google Cloud Console. In CI, the deployment submits each build asynchronously and polls its Cloud Build status without streaming the default log bucket. This keeps build failures visible without granting the deployment identity the broad project Viewer role merely to stream logs.

### Keep an existing frontend service

The default deployment updates or creates a Cloud Run service named `quickhire-frontend`. This is recommended because the new container receives the gateway URL at runtime.

To keep a different frontend deployment, it must already use the deployed gateway URL. Then run:

```bash
PROJECT_ID=YOUR_PROJECT_ID \
DEPLOY_FRONTEND=false \
FRONTEND_URL=https://YOUR-FRONTEND-URL \
bash deploy-gcp.sh
```

### Later deployments

After the infrastructure exists, skip provisioning and only rebuild/redeploy the application:

```bash
PROJECT_ID=YOUR_PROJECT_ID BOOTSTRAP_INFRA=false bash deploy-gcp.sh
```

Useful optional variables are `REGION`, `SQL_INSTANCE`, `SQL_TIER`, `GCS_BUCKET`, `DB_USER`, `DEPLOY_FRONTEND`, and `FRONTEND_URL`. Never commit `DB_PASSWORD`; when omitted, the first deployment generates it and stores it in Secret Manager.

## GitHub Actions deployment

The workflow at `.github/workflows/deploy-gcp.yml` supports automatic deployment from `main` and manual deployment from the Actions page. It defaults to the repository's existing Google Cloud project (`dulcet-basis-459207-a7`) and region (`asia-southeast1`). To override them, use **GitHub -> Settings -> Secrets and variables -> Actions -> Variables**:

- `GCP_PROJECT_ID`: a different Google Cloud project ID;
- `GCP_WORKLOAD_IDENTITY_PROVIDER`: the full provider resource name, for example `projects/123456789/locations/global/workloadIdentityPools/github/providers/quickhire` (use the numeric project number);
- `GCP_DEPLOY_SERVICE_ACCOUNT`: the deployment service-account email.

These three non-secret identifiers may instead be added as repository secrets using the same names. The Google Cloud provider and service-account IAM policy must trust this repository. Workload Identity Federation is the recommended authentication method.

As a fallback, add a repository secret named `GCP_CREDENTIALS_JSON` containing the complete service-account key JSON. The existing `GCP_SA_KEY` secret used by the service-specific workflows is also accepted, so it does not need to be duplicated. When Workload Identity Federation is configured, it takes precedence over the JSON-key fallback; each authentication step still receives exactly one method.

Optional GitHub repository variables:

- `GCP_REGION` (default `asia-southeast1`)
- `GCP_PROJECT_NUMBER` (default `554268323399`; override it together with `GCP_PROJECT_ID` when deploying to a different project)
- `GCP_BOOTSTRAP_INFRA` (default `true`; set it to `false` after the first successful infrastructure deployment if the deployment identity only has application deployment permissions)
- `GCP_DEPLOY_FRONTEND` (default `true`)
- `GCP_FRONTEND_URL` (required only when frontend deployment is disabled)

The first workflow run enables the required APIs and provisions the deployment infrastructure. The deployment identity therefore needs Service Usage Admin (`roles/serviceusage.serviceUsageAdmin`) in addition to permission to create the listed resources. If your deployment identity cannot enable APIs, enable them once as a project administrator before rerunning the workflow. Google recommends Workload Identity Federation instead of storing a service-account key in GitHub.

Cloud Run exposes both deterministic and service-alias URLs. The gateway CORS configuration allows the two exact frontend URLs generated for this project, so either frontend URL can call the API without opening CORS to unrelated origins.
In the `cloud` profile, CORS is handled only by the API gateway; downstream services keep their localhost CORS configuration for local development without rejecting requests forwarded by the gateway.

## Push to GitHub

The frontend, platform services, and business services are tracked together in this repository. One normal commit includes the full application:

```bash
git add .
git commit -m "Add automated Google Cloud deployment"
git push
```

## Local development

Local defaults are unchanged:

- Config Server: `9000`
- Eureka: `8761`
- API Gateway: `8080`
- User service: `8081`
- Job service: `8082`
- File service: `8089`
- Vite frontend: `5173`

The frontend uses `http://localhost:8080` unless `VITE_API_BASE_URL` or the container runtime value `API_GATEWAY_URL` is provided.

## Deployment files

- `deploy-gcp.sh` — first-time provisioning and repeat deployments
- `.github/workflows/deploy-gcp.yml` — GitHub Actions deployment
- service-level `Dockerfile` files — reproducible Java 17 and Node 22 containers
- `application-cloud.yaml` files — Cloud Run production profiles

Official references: [Cloud Run](https://cloud.google.com/run/docs), [Cloud SQL Java Connector](https://github.com/GoogleCloudPlatform/cloud-sql-jdbc-socket-factory), [Cloud Storage Java client](https://cloud.google.com/java/docs/reference/google-cloud-storage/latest/overview), and [Google GitHub authentication](https://github.com/google-github-actions/auth).
