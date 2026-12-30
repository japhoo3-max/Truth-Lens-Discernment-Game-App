import crypto from "node:crypto";
import http from "node:http";
import { pathToFileURL } from "node:url";
import { loadConfig, CURRENT_SCHEMA_VERSION, SUPPORTED_SCHEMA_VERSIONS } from "./config.mjs";
import { createStateStore } from "./stateStore.mjs";
import { SessionAuthService } from "./auth.mjs";
import { SlidingWindowRateLimiter } from "./rateLimiter.mjs";
import { buildClaimDecompositionPrompt } from "./promptBuilder.mjs";
import { validateClaimDecompositionRequest, validateModelClaimDecompositionOutput } from "./validator.mjs";
import { GeminiRestProvider } from "./geminiProvider.mjs";

function sendJson(res, statusCode, data, extraHeaders = {}) {
  const payload = JSON.stringify(data);
  res.writeHead(statusCode, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "Pragma": "no-cache",
    "X-Content-Type-Options": "nosniff",
    "X-Frame-Options": "DENY",
    "Strict-Transport-Security": "max-age=31536000; includeSubDomains",
    ...extraHeaders
  });
  res.end(payload);
}

function readJsonBody(req, maxBytes) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let totalBytes = 0;
    let settled = false;

    req.on("data", (chunk) => {
      if (settled) return;
      totalBytes += chunk.length;
      if (totalBytes > maxBytes) {
        settled = true;
        reject({ status: 413, errorCode: "PAYLOAD_TOO_LARGE", message: `Request body exceeded ${maxBytes} bytes.` });
        req.resume();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      if (settled) return;
      settled = true;
      const raw = Buffer.concat(chunks).toString("utf8");
      if (!raw.trim()) {
        reject({ status: 400, errorCode: "EMPTY_BODY", message: "Request body cannot be empty." });
        return;
      }
      try {
        resolve(JSON.parse(raw));
      } catch {
        reject({ status: 400, errorCode: "INVALID_JSON", message: "Request body is not valid JSON." });
      }
    });
    req.on("error", () => {
      if (settled) return;
      settled = true;
      reject({ status: 400, errorCode: "READ_ERROR", message: "Error reading request stream." });
    });
  });
}

/**
 * Creates the HTTP request handler cleanly for deployment or automated testing.
 * Privacy guarantee: logger records metadata only—never claim text, bearer tokens, or API keys.
 */
export function createApp({
  config = loadConfig(),
  stateStore = createStateStore(config),
  authService = new SessionAuthService(config, () => Date.now(), stateStore),
  rateLimiter = new SlidingWindowRateLimiter(
    {
      windowMs: config.rateLimitWindowMs,
      maxPerUser: config.rateLimitMaxPerUser,
      maxPerIp: config.rateLimitMaxPerIp,
      stateStore
    }
  ),
  modelProvider = new GeminiRestProvider(config),
  auditLog = (event) => process.stdout.write(`${JSON.stringify(event)}\n`),
  nowMs = () => Date.now()
} = {}) {
  function emitAudit(event) {
    const safeEvent = {
      timestampEpochMs: nowMs(),
      route: event.route,
      method: event.method,
      status: event.status,
      requestId: event.requestId || null,
      schemaVersion: event.schemaVersion || CURRENT_SCHEMA_VERSION,
      errorCode: event.errorCode || null,
      latencyMs: event.latencyMs
    };
    auditLog(safeEvent);
  }

  const server = http.createServer(async (req, res) => {
    const startMs = nowMs();
    const urlPath = (req.url || "/").split("?")[0];
    const correlationId = (typeof req.headers["x-request-id"] === "string" && req.headers["x-request-id"].trim())
      ? req.headers["x-request-id"].trim().slice(0, 64)
      : crypto.randomUUID();
    const baseHeaders = { "X-Request-Id": correlationId };
    const ipAddress = (req.headers["x-forwarded-for"] || req.socket?.remoteAddress || "unknown")
      .toString()
      .split(",")[0]
      .trim();

    try {
      // Reject browser CORS preflight / cross-origin requests; this API serves native mobile clients
      if (req.method === "OPTIONS" || req.headers.origin) {
        emitAudit({
          route: urlPath,
          method: req.method,
          status: 403,
          requestId: correlationId,
          errorCode: "CORS_FORBIDDEN",
          latencyMs: nowMs() - startMs
        });
        return sendJson(
          res,
          403,
          { errorCode: "CORS_FORBIDDEN", message: "Cross-origin browser requests are not permitted." },
          baseHeaders
        );
      }

      if (req.method === "GET" && urlPath === "/healthz") {
        return sendJson(
          res,
          200,
          {
            ok: true,
            backendVersion: config.backendVersion,
            promptVersion: config.promptVersion,
            supportedSchemaVersions: SUPPORTED_SCHEMA_VERSIONS,
            authConfigured: authService.isConfigured(),
            oidcConfigured: authService.isOidcConfigured(),
            devHmacEnabled: authService.isDevHmacConfigured(),
            sessionIssuanceConfigured: authService.isSessionIssuanceConfigured(),
            sharedStateBackend: stateStore.describe(),
            sharedAcrossInstances: stateStore.isSharedAcrossInstances(),
            modelProviderConfigured: modelProvider.isConfigured()
          },
          baseHeaders
        );
      }

      if (req.method !== "POST") {
        emitAudit({
          route: urlPath,
          method: req.method,
          status: 405,
          requestId: correlationId,
          errorCode: "METHOD_NOT_ALLOWED",
          latencyMs: nowMs() - startMs
        });
        return sendJson(
          res,
          405,
          { errorCode: "METHOD_NOT_ALLOWED", message: "Only POST supported for API endpoints." },
          baseHeaders
        );
      }

      let body;
      try {
        body = await readJsonBody(req, config.maxRequestBodyBytes);
      } catch (err) {
        const status = err?.status || 400;
        emitAudit({
          route: urlPath,
          method: req.method,
          status,
          requestId: correlationId,
          errorCode: err?.errorCode || "BAD_REQUEST",
          latencyMs: nowMs() - startMs
        });
        return sendJson(
          res,
          status,
          { errorCode: err?.errorCode || "BAD_REQUEST", message: err?.message || "Invalid request." },
          baseHeaders
        );
      }

      if (urlPath === "/v1/auth/oidc") {
        const rl = await rateLimiter.checkAndConsume({ ipAddress });
        if (!rl.allowed) {
          emitAudit({ route: urlPath, method: req.method, status: 429, requestId: correlationId, errorCode: "RATE_LIMITED", latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            429,
            { errorCode: "RATE_LIMITED", message: "Too many authentication attempts." },
            { ...baseHeaders, "Retry-After": String(rl.retryAfterSeconds) }
          );
        }
        const result = await authService.issueSessionFromOidcToken({
          idToken: body?.idToken,
          nonce: body?.nonce
        });
        emitAudit({ route: urlPath, method: req.method, status: result.status, requestId: correlationId, errorCode: result.errorCode || null, latencyMs: nowMs() - startMs });
        if (!result.ok) {
          return sendJson(res, result.status, { errorCode: result.errorCode, message: result.message }, baseHeaders);
        }
        return sendJson(res, 200, result.session, baseHeaders);
      }

      if (urlPath === "/v1/auth/session") {
        const rl = await rateLimiter.checkAndConsume({ ipAddress });
        if (!rl.allowed) {
          emitAudit({ route: urlPath, method: req.method, status: 429, requestId: correlationId, errorCode: "RATE_LIMITED", latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            429,
            { errorCode: "RATE_LIMITED", message: "Too many authentication attempts." },
            { ...baseHeaders, "Retry-After": String(rl.retryAfterSeconds) }
          );
        }
        const result = await authService.issueSessionFromAssertion(body || {});
        emitAudit({ route: urlPath, method: req.method, status: result.status, requestId: correlationId, errorCode: result.errorCode || null, latencyMs: nowMs() - startMs });
        if (!result.ok) {
          return sendJson(res, result.status, { errorCode: result.errorCode, message: result.message }, baseHeaders);
        }
        return sendJson(res, 200, result.session, baseHeaders);
      }

      if (urlPath === "/v1/auth/refresh") {
        const rl = await rateLimiter.checkAndConsume({ ipAddress });
        if (!rl.allowed) {
          emitAudit({ route: urlPath, method: req.method, status: 429, requestId: correlationId, errorCode: "RATE_LIMITED", latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            429,
            { errorCode: "RATE_LIMITED", message: "Too many refresh attempts." },
            { ...baseHeaders, "Retry-After": String(rl.retryAfterSeconds) }
          );
        }
        const result = await authService.refreshSession(body?.refreshToken);
        emitAudit({ route: urlPath, method: req.method, status: result.status, requestId: correlationId, errorCode: result.errorCode || null, latencyMs: nowMs() - startMs });
        if (!result.ok) {
          return sendJson(res, result.status, { errorCode: result.errorCode, message: result.message }, baseHeaders);
        }
        return sendJson(res, 200, result.session, baseHeaders);
      }

      if (urlPath === "/v1/auth/revoke") {
        const result = await authService.revokeSession({
          authorizationHeader: req.headers.authorization,
          refreshToken: body?.refreshToken
        });
        emitAudit({ route: urlPath, method: req.method, status: 200, requestId: correlationId, latencyMs: nowMs() - startMs });
        return sendJson(res, 200, result, baseHeaders);
      }

      if (urlPath === "/v1/investigations/claim-decomposition") {
        const requestId = typeof body?.requestId === "string" && body.requestId.trim() ? body.requestId.trim() : correlationId;
        const authCheck = await authService.verifyBearerHeader(req.headers.authorization);
        if (!authCheck.ok) {
          emitAudit({ route: urlPath, method: req.method, status: authCheck.status, requestId, errorCode: authCheck.errorCode, latencyMs: nowMs() - startMs });
          return sendJson(res, authCheck.status, { errorCode: authCheck.errorCode, message: authCheck.message }, baseHeaders);
        }

        const rl = await rateLimiter.checkAndConsume({ userId: authCheck.claims.sub, ipAddress });
        if (!rl.allowed) {
          emitAudit({ route: urlPath, method: req.method, status: 429, requestId, errorCode: "RATE_LIMITED", latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            429,
            { errorCode: "RATE_LIMITED", message: "Rate limit exceeded." },
            { ...baseHeaders, "Retry-After": String(rl.retryAfterSeconds) }
          );
        }

        const reqValidation = validateClaimDecompositionRequest(body);
        if (!reqValidation.valid) {
          emitAudit({ route: urlPath, method: req.method, status: 400, requestId, errorCode: "INVALID_REQUEST", latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            400,
            {
              errorCode: "INVALID_REQUEST",
              message: "Request failed schema or privacy validation.",
              issues: reqValidation.issues
            },
            baseHeaders
          );
        }

        const promptPayload = buildClaimDecompositionPrompt(reqValidation.value);
        const modelResult = await modelProvider.decomposeClaim(promptPayload);
        if (!modelResult.ok) {
          emitAudit({ route: urlPath, method: req.method, status: modelResult.status, requestId, errorCode: modelResult.errorCode, latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            modelResult.status,
            { errorCode: modelResult.errorCode, message: modelResult.message },
            baseHeaders
          );
        }

        let parsedCandidate;
        try {
          parsedCandidate = JSON.parse(modelResult.rawText);
        } catch {
          emitAudit({ route: urlPath, method: req.method, status: 502, requestId, errorCode: "MODEL_INVALID_JSON", latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            502,
            {
              errorCode: "MODEL_INVALID_JSON",
              message: "Model output was not valid JSON; rejected without fallback fabrication."
            },
            baseHeaders
          );
        }

        const stampedResponse = {
          ...parsedCandidate,
          proposalId: parsedCandidate?.proposalId || crypto.randomUUID(),
          schemaVersion: CURRENT_SCHEMA_VERSION,
          requestSchemaVersion: reqValidation.value.schemaVersion,
          responseSchemaVersion: CURRENT_SCHEMA_VERSION,
          capability: "CLAIM_DECOMPOSITION",
          generatedAtEpochMs: nowMs(),
          modelProvider: modelResult.modelProvider || "google-gemini",
          providerModelIdentifier: modelResult.providerModelIdentifier || config.geminiModel,
          modelVersion: modelResult.modelVersion || config.geminiModelVersion || null,
          backendVersion: config.backendVersion,
          promptVersion: config.promptVersion
        };

        const outValidation = validateModelClaimDecompositionOutput(
          stampedResponse,
          reqValidation.value.submittedStatement,
          config.maxResponseBodyBytes
        );
        if (!outValidation.valid) {
          emitAudit({ route: urlPath, method: req.method, status: 422, requestId, errorCode: "MODEL_VALIDATION_FAILED", latencyMs: nowMs() - startMs });
          return sendJson(
            res,
            422,
            {
              errorCode: "MODEL_VALIDATION_FAILED",
              message: "Model output violated epistemic integrity or schema rules and was rejected.",
              issues: outValidation.issues
            },
            baseHeaders
          );
        }

        emitAudit({
          route: urlPath,
          method: req.method,
          status: 200,
          requestId,
          schemaVersion: CURRENT_SCHEMA_VERSION,
          latencyMs: nowMs() - startMs
        });
        return sendJson(res, 200, outValidation.value, baseHeaders);
      }

      emitAudit({ route: urlPath, method: req.method, status: 404, requestId: correlationId, errorCode: "NOT_FOUND", latencyMs: nowMs() - startMs });
      return sendJson(res, 404, { errorCode: "NOT_FOUND", message: "Endpoint not found." }, baseHeaders);
    } catch {
      // Fail closed without exposing stack traces or internal infrastructure errors
      emitAudit({
        route: urlPath,
        method: req.method,
        status: 503,
        requestId: correlationId,
        errorCode: "SERVICE_UNAVAILABLE",
        latencyMs: nowMs() - startMs
      });
      if (!res.headersSent) {
        return sendJson(
          res,
          503,
          { errorCode: "SERVICE_UNAVAILABLE", message: "Authentication or backend state temporarily unavailable." },
          baseHeaders
        );
      }
      res.end();
    }
  });

  server.requestTimeout = Math.max(25_000, config.modelTimeoutMs + 10_000);
  server.headersTimeout = 10_000;
  return server;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const cfg = loadConfig();
  if (cfg.isCloudRun && cfg.stateStoreBackend !== "firestore") {
    console.warn(
      JSON.stringify({
        event: "startup_warning",
        message: "Cloud Run detected with in-memory stateStoreBackend; use max-instances=1 or configure STATE_STORE_BACKEND=firestore."
      })
    );
  }
  const server = createApp({ config: cfg });
  server.listen(cfg.port, cfg.host, () => {
    console.log(
      JSON.stringify({
        event: "server_started",
        host: cfg.host,
        port: cfg.port,
        backendVersion: cfg.backendVersion,
        stateStoreBackend: cfg.stateStoreBackend
      })
    );
  });

  const shutdown = () => {
    server.close(() => process.exit(0));
    setTimeout(() => process.exit(1), 10_000).unref();
  };
  process.on("SIGTERM", shutdown);
  process.on("SIGINT", shutdown);
}
