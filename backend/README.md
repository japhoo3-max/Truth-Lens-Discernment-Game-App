# TRUTH LENS™ — Phase 14.1.2 Hardened Backend Service

Standalone, zero-dependency Node.js 22 ESM HTTP/JSON backend mediating **Claim Decomposition (`POST /v1/investigations/claim-decomposition`)** between the TRUTH LENS™ Android application and Google's Gemini REST API. See `DEPLOYMENT_AND_ACCEPTANCE_HANDOFF.md` for the full owner-operated deployment sequence, live Gemini acceptance suite, and rollback guide.

> **Security Invariants:**
> 1. The Android APK **never** embeds `GEMINI_API_KEY`, `JWT_HS256_SECRET`, or any symmetric client assertion secret.
> 2. Legacy symmetric HMAC client assertion (`POST /v1/auth/session`) is **forcibly disabled** when `NODE_ENV=production` or `K_SERVICE` (Cloud Run) is present.
> 3. Live AI access remains disabled on the Android client while `AiBackendConfiguration.endpointUrl` is null/blank and `INTERNET` permission is absent from `AndroidManifest.xml`.

---

## 1. Architecture
```
Android App (TRUTH LENS™)
  ├── User signs in via Jetpack Credential Manager (Google Sign-In → asymmetric RS256 OIDC ID Token)
  ├── POST /v1/auth/oidc { idToken, nonce? } ──▶ Backend verifies RS256 signature via Google JWKS + aud/azp/iss/iat/exp/nonce
  │                                                └── Enforces single-use OIDC replay guard & stores ONLY SHA-256 refresh hash + family ID
  ◀── Short-lived HS256 Session JWT (900s) + Single-Use Rotating Refresh Token (7d)
  │
  ├──[HTTPS + Bearer JWT + Privacy-Minimized Claim Only]──▶ Cloud Run Backend (non-root `node`)
  │                                                           ├── 1. JWT Signature + Revocation Check (StateStore, fail-closed 503)
  │                                                           ├── 2. Shared Per-User & Per-IP Rate Limiter
  │                                                           ├── 3. Privacy Minimizer & Schema Check
  │                                                           ├── 4. Delimiter-Isolated Prompt Builder
  │                                                           ├── 5. Server-Only Gemini REST Adapter
  │                                                           └── 6. Epistemic + Secret-Leak Validator
  ◀──[Validated JSON Proposal v1.0.0 + Versioning Metadata]───┘
```

---

## 2. Production Authentication Lifecycle (Zero Shared Mobile Secret)
- **User Identity:** Verified Google account via Android Credential Manager (`GetSignInWithGoogleOption`). The backend pseudonymizes `sha256(iss + "|" + sub)` before placing `sub` into the session JWT—raw email addresses are never stored or logged.
- **Session Issuance (`POST /v1/auth/oidc`):** Verifies the RS256 OIDC ID token against Google's public JWKS (`https://www.googleapis.com/oauth2/v3/certs`), enforces `iss`, `aud` (`OIDC_CLIENT_ID`), `azp` (`OIDC_ALLOWED_AZP_IDS`), `iat`, `exp`, `nbf`, `email_verified === true`, optional SHA-256/raw `nonce`, and atomic single-use `oidc_used:` replay protection before minting a session token pair.
- **Access-Token Lifetime:** `900` seconds (`15` minutes) HS256 JWT containing `iss`, `aud`, `sub`, `jti`, `fid`, `iat`, and `exp`.
- **Refresh-Token Rotation (`POST /v1/auth/refresh`):** Opaque 256-bit random token (`604800s` / `7` days TTL), stored server-side solely as a SHA-256 hex digest. Rotation uses atomic `compareAndSet` (`FirestoreRestStateStore` `updateTime` precondition). Any replay/reuse of an already-rotated token revokes the entire `familyId` immediately (`401 REFRESH_REUSED_REVOKED`).
- **Revocation & Logout (`POST /v1/auth/revoke`):** Writes `revoked_jti:<jti>` and `revoked_family:<fid>` to shared state with TTL matching remaining token lifetime, invalidating tokens across all Cloud Run instances immediately. Android simultaneously clears `InMemoryAiSessionTokenStore`.
- **Token Storage on Android:** Held ephemerally in `InMemoryAiSessionTokenStore` (or Android Keystore-backed encrypted prefs). Explicitly excluded from `InvestigationDossier` JSON exports, Markdown reports, and `.truthlensbackup` archives.
- **Device Loss & Account Recovery:** Because user investigation data resides locally on-device (or inside user-exported `.truthlensbackup` files) and the backend retains zero claim content, revoking the user's Google session or issuing a logout/refresh-family revocation cuts off future backend access on lost devices; new sessions require fresh Credential Manager authentication on a trusted device.

---

## 3. Shared Cloud Run State (`STATE_STORE_BACKEND=firestore`)
In-memory Maps fail across Cloud Run horizontal scaling and container restarts. `src/stateStore.mjs` provides:
- `InMemoryStateStore`: Local development & unit tests (`sharedAcrossInstances() === false`).
- `FirestoreRestStateStore`: Cloud Run production mode (`sharedAcrossInstances() === true`), using Cloud Firestore REST API + Cloud Run Metadata Server access tokens + `currentDocument.updateTime` preconditions for atomic refresh rotation, shared `jti`/family revocations, and shared sliding-window rate limits.
- **Zero Claim Persistence:** Only opaque SHA-256 token hashes, `familyId` revocation flags, `jti` revocation flags, and numeric rate-limit timestamps are stored, all with finite `expiresAtEpochMs` TTL values.

---

## 4. Privacy, Data Retention & Deletion Policy
- **What the Backend Receives:** Strictly `requestId`, `schemaVersion`, `capability`, `dossierId`, `submittedStatement`, optional `optionalWorkingClaim`, and optional `optionalUserFocusQuestion`. Smuggled `userNotes`, `evidenceLedger`, `revisionHistory`, `dossiers`, `backupPassword`, or `encryptionKey` are rejected (`400 INVALID_REQUEST`).
- **Application-Controlled Retention:** Zero claim text, user notes, or AI responses are persisted to disk or Firestore by this service. Structured stdout audit logs record only `timestampEpochMs`, `route`, `method`, `status`, `requestId`, `schemaVersion`, `errorCode`, and `latencyMs`—never HTTP request/response bodies, bearer tokens, or API keys.
- **Infrastructure & Third-Party Provider Retention:**
  - *Google Cloud Run:* Cloud Run request access logs record standard HTTP request metadata (method, path, status, latency, IP) without logging HTTP request/response payloads unless debug payload logging is explicitly enabled (must remain OFF). Configure Cloud Logging bucket retention to `<= 14 days`.
  - *Google Gemini API:* Retention depends on the billing tier configured on the `GCP_PROJECT_ID` owning `GEMINI_API_KEY`. Standard/free Gemini API tiers may log prompts/outputs for abuse monitoring or model improvement; **production deployment MUST use a paid Gemini API billing tier (and/or Vertex AI Zero Data Retention agreement)** and verify project data-logging terms in Google Cloud Console before enabling public access.
  - *User Deletion:* Dossiers live exclusively on the user's Android device and are deleted locally in the Berean Notebook.

---

## 5. Deployment (Google Cloud Run + Secret Manager)
Deployment credentials and a `GEMINI_API_KEY` are intentionally NOT stored in this repository. Use `deploy/cloudrun-deploy.sh` from an authenticated owner workstation:
1. Enable `run.googleapis.com`, `secretmanager.googleapis.com`, `firestore.googleapis.com`, `cloudbuild.googleapis.com`, and `artifactregistry.googleapis.com`.
2. Create dedicated least-privilege runtime service account `truthlens-backend-sa` with ONLY `roles/datastore.user` and `roles/secretmanager.secretAccessor` on the two required secrets (`truthlens-gemini-api-key`, `truthlens-jwt-secret`).
3. Create Cloud Firestore `(default)` database and enable a Firestore TTL policy on collection `truthlens_auth_state` field `expiresAtEpochMs`.
4. Deploy with `STATE_STORE_BACKEND=firestore`, `NODE_ENV=production`, `OIDC_CLIENT_ID=<web-oauth-client-id>`, `--cpu=1 --memory=256Mi --timeout=30s --max-instances=5`.
5. Run `node --test test/backend.test.mjs` locally prior to deploying.
