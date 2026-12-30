import crypto from "node:crypto";

function toFirestoreDocId(key) {
  return crypto.createHash("sha256").update(key, "utf8").digest("hex");
}

/**
 * In-memory TTL key-value state store.
 * Suitable for local development, automated tests, or a single Cloud Run instance (max-instances=1).
 * NEVER stores claim text, userNotes, or AI responses—only token hashes, JTI revocations, and counters.
 */
export class InMemoryStateStore {
  constructor(nowMs = () => Date.now()) {
    this.nowMs = nowMs;
    this.entries = new Map(); // key -> { value, expiresAtEpochMs, version }
  }

  isSharedAcrossInstances() {
    return false;
  }

  describe() {
    return "in-memory-single-instance";
  }

  #prune(key) {
    const rec = this.entries.get(key);
    if (!rec) return null;
    if (rec.expiresAtEpochMs != null && this.nowMs() >= rec.expiresAtEpochMs) {
      this.entries.delete(key);
      return null;
    }
    return rec;
  }

  async get(key) {
    const rec = this.#prune(key);
    if (!rec) return null;
    return { value: rec.value, versionToken: String(rec.version) };
  }

  async set(key, value, ttlMs) {
    const now = this.nowMs();
    const prev = this.#prune(key);
    const nextVersion = prev ? prev.version + 1 : 1;
    this.entries.set(key, {
      value,
      expiresAtEpochMs: ttlMs > 0 ? now + ttlMs : null,
      version: nextVersion
    });
  }

  async compareAndSet(key, expectedVersionToken, nextValue, ttlMs) {
    const now = this.nowMs();
    const current = this.#prune(key);
    const currentToken = current ? String(current.version) : null;
    if (currentToken !== expectedVersionToken) {
      return { ok: false, conflict: true };
    }
    const nextVersion = current ? current.version + 1 : 1;
    this.entries.set(key, {
      value: nextValue,
      expiresAtEpochMs: ttlMs > 0 ? now + ttlMs : null,
      version: nextVersion
    });
    return { ok: true, versionToken: String(nextVersion) };
  }

  async incrementWindowCounter(key, windowMs, limit) {
    const now = this.nowMs();
    const cutoff = now - windowMs;
    const rec = this.#prune(key);
    const prevTimestamps = Array.isArray(rec?.value?.timestamps) ? rec.value.timestamps : [];
    const active = prevTimestamps.filter((ts) => ts > cutoff);
    if (active.length >= limit) {
      const oldest = active[0];
      const retryAfterSeconds = Math.max(1, Math.ceil((oldest + windowMs - now) / 1000));
      await this.set(key, { timestamps: active }, windowMs);
      return {
        allowed: false,
        retryAfterSeconds,
        remaining: 0
      };
    }
    active.push(now);
    await this.set(key, { timestamps: active }, windowMs);
    return {
      allowed: true,
      retryAfterSeconds: 0,
      remaining: Math.max(0, limit - active.length)
    };
  }
}

/**
 * Shared Cloud Run state store backed by Google Cloud Firestore REST API.
 * Uses Cloud Run GCE metadata tokens (or an injectable tokenProvider) and Firestore `currentDocument.updateTime`
 * preconditions to make refresh-token rotation atomic across multiple Cloud Run instances.
 *
 * Privacy invariant: stores ONLY SHA-256 token hashes, family IDs, revoked JTIs, and numeric window timestamps.
 */
export class FirestoreRestStateStore {
  constructor({
    projectId,
    databaseId = "(default)",
    collectionName = "truthlens_auth_state",
    firestoreBaseUrl = "https://firestore.googleapis.com",
    tokenProvider = null,
    fetchImpl = globalThis.fetch,
    nowMs = () => Date.now()
  }) {
    if (!projectId) {
      throw new Error("FirestoreRestStateStore requires gcpProjectId.");
    }
    this.projectId = projectId;
    this.databaseId = databaseId;
    this.collectionName = collectionName;
    this.firestoreBaseUrl = firestoreBaseUrl.replace(/\/+$/, "");
    this.fetchImpl = fetchImpl;
    this.nowMs = nowMs;
    this.cachedMetadataToken = null;
    this.tokenProvider = tokenProvider || (() => this.#fetchMetadataServerToken());
  }

  isSharedAcrossInstances() {
    return true;
  }

  describe() {
    return "firestore-shared";
  }

  async #fetchMetadataServerToken() {
    const now = this.nowMs();
    if (this.cachedMetadataToken && now + 60_000 < this.cachedMetadataToken.expiresAtEpochMs) {
      return this.cachedMetadataToken.accessToken;
    }
    const res = await this.fetchImpl(
      "http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/token",
      { headers: { "Metadata-Flavor": "Google" } }
    );
    if (!res.ok) {
      throw new Error(`Metadata server token fetch failed with HTTP ${res.status}`);
    }
    const data = await res.json();
    this.cachedMetadataToken = {
      accessToken: data.access_token,
      expiresAtEpochMs: now + (Number(data.expires_in || 300) * 1000)
    };
    return this.cachedMetadataToken.accessToken;
  }

  #docRelativePath(key) {
    return `projects/${encodeURIComponent(this.projectId)}/databases/${encodeURIComponent(this.databaseId)}/documents/${encodeURIComponent(this.collectionName)}/${toFirestoreDocId(key)}`;
  }

  #docUrl(key) {
    return `${this.firestoreBaseUrl}/v1/${this.#docRelativePath(key)}`;
  }

  #commitUrl() {
    return `${this.firestoreBaseUrl}/v1/projects/${encodeURIComponent(this.projectId)}/databases/${encodeURIComponent(this.databaseId)}/documents:commit`;
  }

  async #getRaw(key) {
    const accessToken = await this.tokenProvider();
    const res = await this.fetchImpl(this.#docUrl(key), {
      method: "GET",
      headers: { Authorization: `Bearer ${accessToken}` }
    });
    if (res.status === 404) return null;
    if (!res.ok) {
      throw new Error(`Firestore get failed with HTTP ${res.status}`);
    }
    const doc = await res.json();
    const fields = doc?.fields || {};
    const expiresAtEpochMs = Number(fields.expiresAtEpochMs?.integerValue || 0);
    const expired = expiresAtEpochMs > 0 && this.nowMs() >= expiresAtEpochMs;
    const valueJson = fields.valueJson?.stringValue;
    return {
      expired,
      value: valueJson && !expired ? JSON.parse(valueJson) : null,
      versionToken: doc.updateTime || null
    };
  }

  async get(key) {
    const raw = await this.#getRaw(key);
    if (!raw || raw.expired || raw.value == null) return null;
    return { value: raw.value, versionToken: raw.versionToken };
  }

  async set(key, value, ttlMs) {
    const accessToken = await this.tokenProvider();
    const now = this.nowMs();
    const expiresAtEpochMs = ttlMs > 0 ? now + ttlMs : 0;
    const body = {
      fields: {
        valueJson: { stringValue: JSON.stringify(value) },
        expiresAtEpochMs: { integerValue: String(expiresAtEpochMs) },
        updatedAtEpochMs: { integerValue: String(now) }
      }
    };
    const res = await this.fetchImpl(this.#docUrl(key), {
      method: "PATCH",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${accessToken}`
      },
      body: JSON.stringify(body)
    });
    if (!res.ok) {
      throw new Error(`Firestore patch failed with HTTP ${res.status}`);
    }
  }

  async compareAndSet(key, expectedVersionToken, nextValue, ttlMs) {
    const accessToken = await this.tokenProvider();
    const now = this.nowMs();
    const expiresAtEpochMs = ttlMs > 0 ? now + ttlMs : 0;
    const currentDocument =
      expectedVersionToken == null ? { exists: false } : { updateTime: expectedVersionToken };

    const commitBody = {
      writes: [
        {
          update: {
            name: this.#docRelativePath(key),
            fields: {
              valueJson: { stringValue: JSON.stringify(nextValue) },
              expiresAtEpochMs: { integerValue: String(expiresAtEpochMs) },
              updatedAtEpochMs: { integerValue: String(now) }
            }
          },
          currentDocument
        }
      ]
    };

    const res = await this.fetchImpl(this.#commitUrl(), {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${accessToken}`
      },
      body: JSON.stringify(commitBody)
    });
    if (res.status === 409 || res.status === 400 || res.status === 412) {
      return { ok: false, conflict: true };
    }
    if (!res.ok) {
      throw new Error(`Firestore commit failed with HTTP ${res.status}`);
    }
    const payload = await res.json();
    const updateTime = payload?.writeResults?.[0]?.updateTime || null;
    return { ok: true, versionToken: updateTime };
  }

  async incrementWindowCounter(key, windowMs, limit) {
    const now = this.nowMs();
    const cutoff = now - windowMs;
    for (let attempt = 0; attempt < 3; attempt++) {
      const existing = await this.#getRaw(key);
      const prevTimestamps = !existing?.expired && Array.isArray(existing?.value?.timestamps)
        ? existing.value.timestamps
        : [];
      const active = prevTimestamps.filter((ts) => ts > cutoff);
      if (active.length >= limit) {
        const oldest = active[0];
        const retryAfterSeconds = Math.max(1, Math.ceil((oldest + windowMs - now) / 1000));
        return {
          allowed: false,
          retryAfterSeconds,
          remaining: 0
        };
      }
      active.push(now);
      const cas = await this.compareAndSet(key, existing?.versionToken ?? null, { timestamps: active }, windowMs);
      if (cas.ok) {
        return {
          allowed: true,
          retryAfterSeconds: 0,
          remaining: Math.max(0, limit - active.length)
        };
      }
    }
    return { allowed: false, retryAfterSeconds: 1, remaining: 0 };
  }
}

export function createStateStore(config, nowMs = () => Date.now()) {
  if (config.stateStoreBackend === "firestore") {
    return new FirestoreRestStateStore({
      projectId: config.gcpProjectId,
      databaseId: config.firestoreDatabaseId,
      collectionName: config.firestoreAuthCollection,
      firestoreBaseUrl: config.firestoreApiBaseUrl,
      nowMs
    });
  }
  return new InMemoryStateStore(nowMs);
}
