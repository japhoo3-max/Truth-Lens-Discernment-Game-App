#!/usr/bin/env bash
# Reference deployment script for TRUTH LENS™ Phase 14.1.2 Backend on Google Cloud Run.
# NOTE: Execute only after authenticating gcloud with a dedicated project owner/deployer identity.
set -euo pipefail

: "${GCP_PROJECT_ID:?Set GCP_PROJECT_ID}"
: "${OIDC_CLIENT_ID:?Set OIDC_CLIENT_ID (Google Web OAuth Client ID for Credential Manager)}"
REGION="${GCP_REGION:-europe-west2}"
SERVICE_NAME="${CLOUD_RUN_SERVICE:-truthlens-ai-backend}"
RUNTIME_SA_NAME="truthlens-backend-sa"
RUNTIME_SA_EMAIL="${RUNTIME_SA_NAME}@${GCP_PROJECT_ID}.iam.gserviceaccount.com"
# Optional: override JWT_ISSUER with the final Cloud Run *.run.app URL after first deploy
JWT_ISSUER_VALUE="${JWT_ISSUER:-https://${SERVICE_NAME}.run.app}"
OIDC_ALLOWED_AZP_IDS_VALUE="${OIDC_ALLOWED_AZP_IDS:-}"
OIDC_REQUIRE_NONCE_VALUE="${OIDC_REQUIRE_NONCE:-false}"

echo "1. Enabling required GCP services (Run, Secret Manager, Firestore, Artifact Registry, Cloud Build)..."
gcloud services enable \
  run.googleapis.com \
  secretmanager.googleapis.com \
  firestore.googleapis.com \
  cloudbuild.googleapis.com \
  artifactregistry.googleapis.com \
  --project="${GCP_PROJECT_ID}"

echo "2. Creating least-privilege runtime service account..."
gcloud iam service-accounts create "${RUNTIME_SA_NAME}" \
  --display-name="TRUTH LENS Backend Runtime SA" \
  --project="${GCP_PROJECT_ID}" || true

# Grant ONLY Firestore user for opaque token hashes/rate limits (NO claim text stored)
gcloud projects add-iam-policy-binding "${GCP_PROJECT_ID}" \
  --member="serviceAccount:${RUNTIME_SA_EMAIL}" \
  --role="roles/datastore.user"

echo "3. Ensure secrets exist in Google Cloud Secret Manager and grant per-secret accessor roles (never in CLI history):"
echo "   gcloud secrets create truthlens-gemini-api-key --replication-policy=automatic --project=${GCP_PROJECT_ID}"
echo "   gcloud secrets create truthlens-jwt-secret --replication-policy=automatic --project=${GCP_PROJECT_ID}"
echo "   gcloud secrets add-iam-policy-binding truthlens-gemini-api-key --member=serviceAccount:${RUNTIME_SA_EMAIL} --role=roles/secretmanager.secretAccessor --project=${GCP_PROJECT_ID}"
echo "   gcloud secrets add-iam-policy-binding truthlens-jwt-secret --member=serviceAccount:${RUNTIME_SA_EMAIL} --role=roles/secretmanager.secretAccessor --project=${GCP_PROJECT_ID}"

echo "4. Deploying Cloud Run service (non-root container, TLS enforced, shared Firestore state, OIDC auth)..."
# Note on --allow-unauthenticated:
# Cloud Run ingress permits public HTTPS so mobile clients can reach /healthz and /v1/auth/oidc
# without GCP IAM tokens; /v1/investigations/claim-decomposition enforces app-level Bearer HS256 JWT auth.
gcloud run deploy "${SERVICE_NAME}" \
  --source=. \
  --project="${GCP_PROJECT_ID}" \
  --region="${REGION}" \
  --service-account="${RUNTIME_SA_EMAIL}" \
  --allow-unauthenticated \
  --ingress=all \
  --min-instances=0 \
  --max-instances=5 \
  --concurrency=40 \
  --timeout=30s \
  --cpu=1 \
  --memory=256Mi \
  --set-secrets="GEMINI_API_KEY=truthlens-gemini-api-key:latest,JWT_HS256_SECRET=truthlens-jwt-secret:latest" \
  --set-env-vars="NODE_ENV=production,STATE_STORE_BACKEND=firestore,GCP_PROJECT_ID=${GCP_PROJECT_ID},OIDC_CLIENT_ID=${OIDC_CLIENT_ID},OIDC_ALLOWED_AZP_IDS=${OIDC_ALLOWED_AZP_IDS_VALUE},OIDC_REQUIRE_VERIFIED_EMAIL=true,OIDC_REQUIRE_NONCE=${OIDC_REQUIRE_NONCE_VALUE},GEMINI_MODEL=gemini-2.5-flash,JWT_ISSUER=${JWT_ISSUER_VALUE},JWT_AUDIENCE=truthlens-android,RATE_LIMIT_WINDOW_MS=60000,RATE_LIMIT_MAX_REQUESTS_PER_USER=10,RATE_LIMIT_MAX_REQUESTS_PER_IP=20,MAX_REQUEST_BODY_BYTES=32768,MAX_RESPONSE_BODY_BYTES=262144,MODEL_TIMEOUT_MS=20000"

echo "5. Configure TTL policy on Firestore collection 'truthlens_auth_state' field 'expiresAtEpochMs' and set Cloud Logging retention <= 14 days."
