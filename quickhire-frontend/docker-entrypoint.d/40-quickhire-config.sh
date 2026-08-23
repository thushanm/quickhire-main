#!/bin/sh
set -eu

api_base_url="${API_GATEWAY_URL:-http://localhost:8080}"
escaped_api_base_url="$(printf '%s' "$api_base_url" | sed 's/\\/\\\\/g; s/"/\\"/g')"

printf 'window.__QUICKHIRE_CONFIG__ = { API_BASE_URL: "%s" };\n' "$escaped_api_base_url" \
  > /usr/share/nginx/html/config.js
