import crypto from "node:crypto";
import { InMemoryStateStore } from "./stateStore.mjs";

function base64UrlEncode(bufOrStr) {
  return Buffer.from(bufOrStr)
    .toString("base64")
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/g, "");
}

function base64UrlDecode(str) {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((str.length + 3) % 4);
  return Buffer.from(padded, "base64");
}

function sha256Hex(value) {
  return crypto.createHash("sha256").update(value, "utf8").digest("hex");
}

/**
 * Verifies asymmetric RS256 OIDC ID tokens (e.g. Google Sign-In via Android Credential Manager)
 * using remote JWKS public keys. Eliminates any shared secret in the mobile APK.
 */
export class OidcIdTokenVerifier {
  constructor(
    {
      audience,
      authorizedParties = [],
      issuers = ["https://accounts.google.com", "accounts.google.com"],
      jwksUri = "https://www.googleapis.com/oauth2/v3/certs",
      requireVerifiedEmail = true,
      requireNonce = false
    },
    { fetchImpl = globalThis.fetch, nowMs = () => Date.now() } = {}
  ) {
    this.audience = audience;
    this.authorizedParties = Array.from(new Set([audience, ...authorizedParties].filter(Boolean)));
    this.issuers = issuers;
    this.jwksUri = jwksUri;
    this.requireVerifiedEmail = requireVerifiedEmail;
    this.requireNonce = requireNonce;
    this.fetchImpl = fetchImpl;
    this.nowMs = nowMs;
    this.cachedKeys = new Map(); // kid -> KeyObject
    this.cacheExpiresAtMs = 0;
  }

  isConfigured() {
    return Boolean(this.audience && this.jwksUri && this.issuers.length > 0);
  }

  async #getPublicKey(kid, forceRefresh = false) {
    const now = this.nowMs();
    if (!forceRefresh && now < this.cacheExpiresAtMs && this.cachedKeys.has(kid)) {
      return this.cachedKeys.get(kid);
    }

    const res = await this.fetchImpl(this.jwksUri, {
      method: "GET",
      headers: { Accept: "application/json" },
      signal: AbortSignal.timeout(5000)
    });
    if (!res.ok) {
      throw new Error(`JWKS fetch failed with HTTP ${res.status}`);
    }
    const jwks = await res.json();
    const keys = Array.isArray(jwks?.keys) ? jwks.keys : [];
    const nextMap = new Map();
    for (const jwk of keys) {
      if (jwk?.kty === "RSA" && jwk?.kid && jwk?.n && jwk?.e) {
        nextMap.set(jwk.kid, crypto.createPublicKey({ key: jwk, format: "jwk" }));
      }
    }
    this.cachedKeys = nextMap;
    this.cacheExpiresAtMs = now + 5 * 60 * 1000;
    return this.cachedKeys.get(kid) || null;
  }

  async verifyIdToken(idToken, { expectedNonce = null } = {}) {
    if (!this.isConfigured()) {
      return { ok: false, status: 503, errorCode: "OIDC_NOT_CONFIGURED", message: "OIDC identity provider is not configured." };
    }
    if (!idToken || typeof idToken !== "string") {
      return { ok: false, status: 400, errorCode: "ID_TOKEN_MISSING", message: "OIDC idToken is required." };
    }
    const parts = idToken.trim().split(".");
    if (parts.length !== 3) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "Malformed OIDC ID token." };
    }

    const [headerB64, payloadB64, sigB64] = parts;
    let header;
    let payload;
    try {
      header = JSON.parse(base64UrlDecode(headerB64).toString("utf8"));
      payload = JSON.parse(base64UrlDecode(payloadB64).toString("utf8"));
    } catch {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "Unreadable OIDC ID token." };
    }

    if (header?.alg !== "RS256" || !header?.kid) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC ID token must use RS256 with key id." };
    }

    let publicKey;
    try {
      publicKey = await this.#getPublicKey(header.kid, false);
      if (!publicKey) {
        publicKey = await this.#getPublicKey(header.kid, true);
      }
    } catch {
      return { ok: false, status: 503, errorCode: "JWKS_UNAVAILABLE", message: "Unable to verify identity signature keys." };
    }

    if (!publicKey) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "Unknown OIDC signing key id." };
    }

    const verifier = crypto.createVerify("RSA-SHA256");
    verifier.update(`${headerB64}.${payloadB64}`);
    verifier.end();
    const signatureValid = verifier.verify(publicKey, base64UrlDecode(sigB64));
    if (!signatureValid) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC ID token signature verification failed." };
    }

    if (!this.issuers.includes(payload?.iss)) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "Untrusted OIDC token issuer." };
    }

    const audIsArray = Array.isArray(payload?.aud);
    const audMatches = audIsArray
      ? payload.aud.includes(this.audience)
      : payload?.aud === this.audience;
    if (!audMatches) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC token audience mismatch." };
    }
    if (audIsArray && (!payload.azp || !this.authorizedParties.includes(payload.azp))) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC multi-audience token missing authorized azp." };
    }
    if (payload?.azp && !this.authorizedParties.includes(payload.azp)) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC authorized party (azp) mismatch." };
    }

    const nowSec = Math.floor(this.nowMs() / 1000);
    if (typeof payload.exp !== "number" || nowSec >= payload.exp) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_EXPIRED", message: "OIDC ID token has expired." };
    }
    if (typeof payload.nbf === "number" && nowSec + 60 < payload.nbf) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC ID token not yet valid." };
    }
    if (typeof payload.iat !== "number" || payload.iat > nowSec + 60) {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC ID token issued-at (iat) claim invalid." };
    }
    if (!payload.sub || typeof payload.sub !== "string") {
      return { ok: false, status: 401, errorCode: "ID_TOKEN_INVALID", message: "OIDC token missing subject." };
    }
    if (this.requireVerifiedEmail && payload.email_verified !== true) {
      return { ok: false, status: 401, errorCode: "EMAIL_NOT_VERIFIED", message: "Explicitly verified email account required." };
    }

    if (this.requireNonce || (typeof expectedNonce === "string" && expectedNonce.trim())) {
      const cleanRawNonce = typeof expectedNonce === "string" ? expectedNonce.trim() : "";
      const tokenNonce = typeof payload.nonce === "string" ? payload.nonce.trim() : "";
      if (!cleanRawNonce || !tokenNonce) {
        return { ok: false, status: 401, errorCode: "NONCE_INVALID", message: "OIDC nonce verification failed." };
      }
      const hashedExpected = sha256Hex(cleanRawNonce);
      const tokenBuf = Buffer.from(tokenNonce, "utf8");
      const rawBuf = Buffer.from(cleanRawNonce, "utf8");
      const hashBuf = Buffer.from(hashedExpected, "utf8");
      const matchesRaw = tokenBuf.length === rawBuf.length && crypto.timingSafeEqual(tokenBuf, rawBuf);
      const matchesHash = tokenBuf.length === hashBuf.length && crypto.timingSafeEqual(tokenBuf, hashBuf);
      if (!matchesRaw && !matchesHash) {
        return { ok: false, status: 401, errorCode: "NONCE_INVALID", message: "OIDC nonce mismatch." };
      }
    }

    // Pseudonymize external OIDC subject so PII never enters backend JWT claims or logs
    const pseudonymousSub = `oidc:${sha256Hex(`${payload.iss}|${payload.sub}`).slice(0, 32)}`;
    return {
      ok: true,
      subjectId: pseudonymousSub,
      expEpochMs: payload.exp * 1000,
      replayId: payload.jti ? `${payload.iss}:${payload.jti}` : sha256Hex(idToken.trim())
    };
  }
}

/**
 * Signed short-lived HS256 JWT + opaque rotating refresh tokens + explicit revocation store.
 * Backed by an async StateStore (InMemoryStateStore or FirestoreRestStateStore).
 * Never logs or persists raw bearer tokens, client secrets, or claim text.
 */
export class SessionAuthService {
  constructor(
    config,
    nowMs = () => Date.now(),
    stateStore = null,
    oidcVerifier = null
  ) {
    this.config = config;
    this.nowMs = nowMs;
    this.stateStore = stateStore || new InMemoryStateStore(nowMs);
    this.oidcVerifier =
      oidcVerifier ||
      new OidcIdTokenVerifier(
        {
          audience: config.oidcAudience,
          authorizedParties: config.oidcAuthorizedParties,
          issuers: config.oidcIssuers,
          jwksUri: config.oidcJwksUri,
          requireVerifiedEmail: config.oidcRequireVerifiedEmail,
          requireNonce: config.oidcRequireNonce
        },
        { nowMs }
      );
  }

  isConfigured() {
    return this.config.jwtSecret.length >= 32;
  }

  isOidcConfigured() {
    return this.isConfigured() && this.oidcVerifier.isConfigured();
  }

  isDevHmacConfigured() {
    return (
      this.isConfigured() &&
      this.config.allowDevHmacAssertion === true &&
      !this.config.isCloudRun &&
      this.config.nodeEnv !== "production" &&
      this.config.clientAssertionSecret.length >= 32
    );
  }

  /**
   * Backward-compatible indicator: true only when at least one session issuance mode is active.
   */
  isSessionIssuanceConfigured() {
    return this.isOidcConfigured() || this.isDevHmacConfigured();
  }

  /**
   * Production identity exchange: verifies a signed Google OIDC ID token obtained by Android
   * Credential Manager without embedding any shared secret in the mobile client.
   */
  async issueSessionFromOidcToken({ idToken, nonce = null }) {
    if (!this.isOidcConfigured()) {
      return {
        ok: false,
        status: 503,
        errorCode: "OIDC_NOT_CONFIGURED",
        message: "Production OIDC identity verification is not configured on this server."
      };
    }
    const verified = await this.oidcVerifier.verifyIdToken(idToken, { expectedNonce: nonce });
    if (!verified.ok) {
      return verified;
    }

    // Atomic single-use replay protection across Cloud Run instances
    const replayTtlMs = Math.max(60_000, verified.expEpochMs - this.nowMs());
    const replayCas = await this.stateStore.compareAndSet(
      `oidc_used:${sha256Hex(verified.replayId)}`,
      null,
      { usedAtEpochMs: this.nowMs() },
      replayTtlMs
    );
    if (!replayCas.ok) {
      return {
        ok: false,
        status: 401,
        errorCode: "ID_TOKEN_REPLAYED",
        message: "OIDC ID token has already been redeemed."
      };
    }

    const familyId = crypto.randomUUID();
    const session = await this.#mintTokenPair(verified.subjectId, familyId);
    return {
      ok: true,
      status: 200,
      session
    };
  }

  /**
   * Non-production local development & loopback test assertion path ONLY.
   * Explicitly blocked in production and Cloud Run environments because symmetric HMAC secrets
   * cannot be kept confidential inside distributed mobile APKs.
   */
  async issueSessionFromAssertion({ subjectId, clientAssertion, timestampMs }) {
    if (this.config.nodeEnv === "production" || this.config.isCloudRun || !this.config.allowDevHmacAssertion) {
      return {
        ok: false,
        status: 403,
        errorCode: "LEGACY_ASSERTION_DISABLED",
        message:
          "Symmetric client assertion auth is disabled in production because APK-embedded secrets are extractable. Use POST /v1/auth/oidc with a verified OIDC ID token."
      };
    }
    if (!this.isDevHmacConfigured()) {
      return {
        ok: false,
        status: 503,
        errorCode: "AUTH_NOT_CONFIGURED",
        message: "Development authentication service is not configured."
      };
    }
    const cleanSub = typeof subjectId === "string" ? subjectId.trim() : "";
    if (!cleanSub || cleanSub.length > 128) {
      return { ok: false, status: 400, errorCode: "INVALID_SUBJECT", message: "Valid subjectId is required." };
    }
    if (typeof clientAssertion !== "string" || typeof timestampMs !== "number") {
      return { ok: false, status: 401, errorCode: "INVALID_ASSERTION", message: "Client assertion and timestampMs are required." };
    }
    const now = this.nowMs();
    if (Math.abs(now - timestampMs) > 5 * 60 * 1000) {
      return { ok: false, status: 401, errorCode: "ASSERTION_EXPIRED", message: "Client assertion timestamp outside 5-minute window." };
    }
    const expectedHmac = crypto
      .createHmac("sha256", this.config.clientAssertionSecret)
      .update(`${cleanSub}:${timestampMs}`)
      .digest("hex");

    const providedBuf = Buffer.from(clientAssertion.trim(), "utf8");
    const expectedBuf = Buffer.from(expectedHmac, "utf8");
    if (providedBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(providedBuf, expectedBuf)) {
      return { ok: false, status: 401, errorCode: "INVALID_ASSERTION", message: "Client assertion verification failed." };
    }

    const familyId = crypto.randomUUID();
    return {
      ok: true,
      status: 200,
      session: await this.#mintTokenPair(cleanSub, familyId)
    };
  }

  async #mintTokenPair(sub, familyId) {
    const nowSec = Math.floor(this.nowMs() / 1000);
    const expSec = nowSec + this.config.accessTokenTtlSeconds;
    const jti = crypto.randomUUID();

    const headerB64 = base64UrlEncode(JSON.stringify({ alg: "HS256", typ: "JWT" }));
    const payloadB64 = base64UrlEncode(
      JSON.stringify({
        iss: this.config.jwtIssuer,
        aud: this.config.jwtAudience,
        sub,
        jti,
        fid: familyId,
        iat: nowSec,
        exp: expSec
      })
    );
    const sigB64 = base64UrlEncode(
      crypto.createHmac("sha256", this.config.jwtSecret).update(`${headerB64}.${payloadB64}`).digest()
    );
    const accessToken = `${headerB64}.${payloadB64}.${sigB64}`;

    const refreshToken = base64UrlEncode(crypto.randomBytes(32));
    const refreshTtlMs = this.config.refreshTokenTtlSeconds * 1000;
    const refreshExpiresAtEpochMs = this.nowMs() + refreshTtlMs;
    await this.stateStore.set(
      `refresh:${sha256Hex(refreshToken)}`,
      {
        sub,
        familyId,
        expiresAtEpochMs: refreshExpiresAtEpochMs,
        rotated: false
      },
      refreshTtlMs
    );

    return {
      accessToken,
      refreshToken,
      tokenType: "Bearer",
      expiresInSeconds: this.config.accessTokenTtlSeconds,
      expiresAtEpochMs: expSec * 1000
    };
  }

  async verifyBearerHeader(authorizationHeader) {
    if (!this.isConfigured()) {
      return { ok: false, status: 503, errorCode: "AUTH_NOT_CONFIGURED", message: "Authentication secret not configured." };
    }
    if (!authorizationHeader || typeof authorizationHeader !== "string" || !authorizationHeader.startsWith("Bearer ")) {
      return { ok: false, status: 401, errorCode: "TOKEN_MISSING", message: "Authorization: Bearer token is required." };
    }
    const token = authorizationHeader.slice("Bearer ".length).trim();
    return this.verifyAccessToken(token);
  }

  async verifyAccessToken(token) {
    if (!this.isConfigured()) {
      return { ok: false, status: 503, errorCode: "AUTH_NOT_CONFIGURED", message: "Authentication secret not configured." };
    }
    const parts = token.split(".");
    if (parts.length !== 3) {
      return { ok: false, status: 401, errorCode: "TOKEN_INVALID", message: "Malformed bearer token." };
    }
    const [headerB64, payloadB64, sigB64] = parts;
    let header;
    let payload;
    try {
      header = JSON.parse(base64UrlDecode(headerB64).toString("utf8"));
      payload = JSON.parse(base64UrlDecode(payloadB64).toString("utf8"));
    } catch {
      return { ok: false, status: 401, errorCode: "TOKEN_INVALID", message: "Unreadable bearer token payload." };
    }

    if (header?.alg !== "HS256" || header?.typ !== "JWT") {
      return { ok: false, status: 401, errorCode: "TOKEN_INVALID", message: "Unsupported JWT algorithm." };
    }

    const expectedSigB64 = base64UrlEncode(
      crypto.createHmac("sha256", this.config.jwtSecret).update(`${headerB64}.${payloadB64}`).digest()
    );
    const sigBuf = Buffer.from(sigB64, "utf8");
    const expectedBuf = Buffer.from(expectedSigB64, "utf8");
    if (sigBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(sigBuf, expectedBuf)) {
      return { ok: false, status: 401, errorCode: "TOKEN_INVALID", message: "Bearer token signature mismatch." };
    }

    if (payload.iss !== this.config.jwtIssuer || payload.aud !== this.config.jwtAudience || !payload.sub || !payload.jti) {
      return { ok: false, status: 401, errorCode: "TOKEN_INVALID", message: "Bearer token claims invalid." };
    }

    const nowSec = Math.floor(this.nowMs() / 1000);
    if (typeof payload.exp !== "number" || nowSec >= payload.exp) {
      return { ok: false, status: 401, errorCode: "TOKEN_EXPIRED", message: "Bearer token has expired." };
    }
    if (typeof payload.iat === "number" && payload.iat > nowSec + 60) {
      return { ok: false, status: 401, errorCode: "TOKEN_INVALID", message: "Bearer token issued-at (iat) invalid." };
    }

    const revokedJti = await this.stateStore.get(`revoked_jti:${payload.jti}`);
    const revokedFamily = payload.fid ? await this.stateStore.get(`revoked_family:${payload.fid}`) : null;
    if (revokedJti || revokedFamily) {
      return { ok: false, status: 401, errorCode: "TOKEN_REVOKED", message: "Bearer token has been revoked." };
    }

    return { ok: true, claims: payload };
  }

  async refreshSession(refreshToken) {
    if (!this.isConfigured()) {
      return { ok: false, status: 503, errorCode: "AUTH_NOT_CONFIGURED", message: "Authentication secret not configured." };
    }
    if (!refreshToken || typeof refreshToken !== "string") {
      return { ok: false, status: 401, errorCode: "REFRESH_INVALID", message: "Refresh token required." };
    }
    const key = `refresh:${sha256Hex(refreshToken.trim())}`;
    const existing = await this.stateStore.get(key);
    if (!existing) {
      return { ok: false, status: 401, errorCode: "REFRESH_INVALID", message: "Unknown refresh token." };
    }
    const record = existing.value;
    const familyRevoked = await this.stateStore.get(`revoked_family:${record.familyId}`);
    if (familyRevoked) {
      return { ok: false, status: 401, errorCode: "TOKEN_REVOKED", message: "Session family revoked." };
    }
    const familyTtlMs = Math.max(60_000, this.config.refreshTokenTtlSeconds * 1000);
    if (record.rotated) {
      await this.stateStore.set(`revoked_family:${record.familyId}`, { revoked: true }, familyTtlMs);
      return { ok: false, status: 401, errorCode: "REFRESH_REUSED_REVOKED", message: "Refresh token reuse detected; session revoked." };
    }
    if (this.nowMs() >= record.expiresAtEpochMs) {
      return { ok: false, status: 401, errorCode: "REFRESH_EXPIRED", message: "Refresh token has expired." };
    }

    const remainingTtlMs = Math.max(1000, record.expiresAtEpochMs - this.nowMs());
    const cas = await this.stateStore.compareAndSet(
      key,
      existing.versionToken,
      { ...record, rotated: true },
      remainingTtlMs
    );
    if (!cas.ok) {
      // Concurrent replay detected across instances: revoke entire family immediately
      await this.stateStore.set(`revoked_family:${record.familyId}`, { revoked: true }, familyTtlMs);
      return { ok: false, status: 401, errorCode: "REFRESH_REUSED_REVOKED", message: "Concurrent refresh replay detected; session revoked." };
    }

    return {
      ok: true,
      status: 200,
      session: await this.#mintTokenPair(record.sub, record.familyId)
    };
  }

  async revokeSession({ authorizationHeader, refreshToken }) {
    let revokedAny = false;
    const familyTtlMs = Math.max(60_000, this.config.refreshTokenTtlSeconds * 1000);
    if (authorizationHeader) {
      const check = await this.verifyBearerHeader(authorizationHeader);
      if (check.ok) {
        const jtiTtlMs = Math.max(1000, check.claims.exp * 1000 - this.nowMs());
        await this.stateStore.set(`revoked_jti:${check.claims.jti}`, { revoked: true }, jtiTtlMs);
        if (check.claims.fid) {
          await this.stateStore.set(`revoked_family:${check.claims.fid}`, { revoked: true }, familyTtlMs);
        }
        revokedAny = true;
      }
    }
    if (typeof refreshToken === "string" && refreshToken.trim()) {
      const recordEntry = await this.stateStore.get(`refresh:${sha256Hex(refreshToken.trim())}`);
      if (recordEntry?.value?.familyId) {
        await this.stateStore.set(`revoked_family:${recordEntry.value.familyId}`, { revoked: true }, familyTtlMs);
        revokedAny = true;
      }
    }
    return { ok: true, revoked: revokedAny };
  }
}
