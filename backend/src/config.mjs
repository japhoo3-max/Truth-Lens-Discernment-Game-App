export const BACKEND_VERSION = "14.1.2";
export const PROMPT_VERSION = "claim-decomp-v1.1.0";
export const CURRENT_SCHEMA_VERSION = "1.0.0";
export const SUPPORTED_SCHEMA_VERSIONS = Object.freeze(["1.0.0"]);
export const MAX_STATEMENT_LENGTH = 8000;

export function loadConfig(env = process.env) {
  const nodeEnv = (env.NODE_ENV || "development").trim().toLowerCase();
  const isCloudRun = Boolean((env.K_SERVICE || "").trim());
  const allowDevHmacAssertion =
    !isCloudRun && nodeEnv !== "production" && env.ALLOW_DEV_HMAC_ASSERTION === "true";

  return Object.freeze({
    nodeEnv,
    isCloudRun,
    port: Number.parseInt(env.PORT || "8080", 10),
    host: env.HOST || "0.0.0.0",
    backendVersion: env.BACKEND_VERSION || BACKEND_VERSION,
    promptVersion: PROMPT_VERSION,
    geminiApiKey: (env.GEMINI_API_KEY || "").trim(),
    geminiModel: (env.GEMINI_MODEL || "gemini-2.5-flash").trim(),
    geminiModelVersion: (env.GEMINI_MODEL_VERSION || "2.5-flash").trim(),
    geminiApiBaseUrl: (env.GEMINI_API_BASE_URL || "https://generativelanguage.googleapis.com")
      .trim()
      .replace(/\/+$/, ""),
    jwtSecret: (env.JWT_HS256_SECRET || "").trim(),
    jwtIssuer: (env.JWT_ISSUER || "truthlens-backend").trim(),
    jwtAudience: (env.JWT_AUDIENCE || "truthlens-android").trim(),
    accessTokenTtlSeconds: Number.parseInt(env.ACCESS_TOKEN_TTL_SECONDS || "900", 10),
    refreshTokenTtlSeconds: Number.parseInt(env.REFRESH_TOKEN_TTL_SECONDS || "604800", 10),
    // Production identity exchange: Google OIDC ID token (RS256 verified against public JWKS)
    oidcAudience: (env.OIDC_CLIENT_ID || "").trim(),
    oidcAuthorizedParties: [
      (env.OIDC_CLIENT_ID || "").trim(),
      ...(env.OIDC_ALLOWED_AZP_IDS || "").split(",").map((s) => s.trim())
    ].filter(Boolean),
    oidcIssuers: (env.OIDC_ISSUERS || "https://accounts.google.com,accounts.google.com")
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean),
    oidcJwksUri: (env.OIDC_JWKS_URI || "https://www.googleapis.com/oauth2/v3/certs").trim(),
    oidcRequireVerifiedEmail: env.OIDC_REQUIRE_VERIFIED_EMAIL !== "false",
    oidcRequireNonce: env.OIDC_REQUIRE_NONCE === "true",
    // Legacy HMAC client assertion is strictly disabled in production & Cloud Run
    allowDevHmacAssertion,
    clientAssertionSecret: allowDevHmacAssertion ? (env.AUTH_CLIENT_ASSERTION_SECRET || "").trim() : "",
    // Shared state configuration (memory for single-instance/test, firestore for multi-instance Cloud Run)
    stateStoreBackend: (env.STATE_STORE_BACKEND || "memory").trim().toLowerCase(),
    gcpProjectId: (env.GCP_PROJECT_ID || env.GOOGLE_CLOUD_PROJECT || "").trim(),
    firestoreDatabaseId: (env.FIRESTORE_DATABASE_ID || "(default)").trim(),
    firestoreAuthCollection: (env.FIRESTORE_AUTH_COLLECTION || "truthlens_auth_state").trim(),
    firestoreApiBaseUrl: (env.FIRESTORE_API_BASE_URL || "https://firestore.googleapis.com")
      .trim()
      .replace(/\/+$/, ""),
    // Rate limits & operational bounds
    rateLimitWindowMs: Number.parseInt(env.RATE_LIMIT_WINDOW_MS || "60000", 10),
    rateLimitMaxPerUser: Number.parseInt(env.RATE_LIMIT_MAX_REQUESTS_PER_USER || "10", 10),
    rateLimitMaxPerIp: Number.parseInt(env.RATE_LIMIT_MAX_REQUESTS_PER_IP || "20", 10),
    maxRequestBodyBytes: Number.parseInt(env.MAX_REQUEST_BODY_BYTES || "32768", 10),
    maxResponseBodyBytes: Number.parseInt(env.MAX_RESPONSE_BODY_BYTES || "262144", 10),
    modelTimeoutMs: Number.parseInt(env.MODEL_TIMEOUT_MS || "20000", 10)
  });
}
