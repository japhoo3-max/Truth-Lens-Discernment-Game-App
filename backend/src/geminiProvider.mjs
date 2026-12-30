/**
 * Provider-independent Gemini REST adapter.
 * Owns GEMINI_API_KEY strictly server-side; never exposes secrets to callers or logs.
 */
export class GeminiRestProvider {
  constructor(config, fetchImpl = globalThis.fetch) {
    this.config = config;
    this.fetchImpl = fetchImpl;
  }

  isConfigured() {
    return Boolean(this.config.geminiApiKey);
  }

  async decomposeClaim({ systemInstruction, userPrompt, responseSchema }) {
    if (!this.isConfigured()) {
      return {
        ok: false,
        status: 503,
        errorCode: "PROVIDER_NOT_CONFIGURED",
        message: "GEMINI_API_KEY is not configured on the backend."
      };
    }

    const endpoint = `${this.config.geminiApiBaseUrl}/v1beta/models/${encodeURIComponent(this.config.geminiModel)}:generateContent`;
    const body = {
      systemInstruction: {
        parts: [{ text: systemInstruction }]
      },
      contents: [
        {
          role: "user",
          parts: [{ text: userPrompt }]
        }
      ],
      generationConfig: {
        temperature: 0.2,
        responseMimeType: "application/json",
        responseSchema
      }
    };

    let response;
    try {
      response = await this.fetchImpl(endpoint, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "x-goog-api-key": this.config.geminiApiKey
        },
        body: JSON.stringify(body),
        signal: AbortSignal.timeout(this.config.modelTimeoutMs)
      });
    } catch (err) {
      if (err && (err.name === "TimeoutError" || err.name === "AbortError")) {
        return {
          ok: false,
          status: 504,
          errorCode: "MODEL_TIMEOUT",
          message: "Model provider request timed out."
        };
      }
      return {
        ok: false,
        status: 502,
        errorCode: "PROVIDER_NETWORK_ERROR",
        message: "Failed to connect to model provider."
      };
    }

    if (response.status === 429) {
      return {
        ok: false,
        status: 429,
        errorCode: "PROVIDER_RATE_LIMITED",
        message: "Upstream model provider rate limit reached."
      };
    }

    if (!response.ok) {
      return {
        ok: false,
        status: 502,
        errorCode: "PROVIDER_ERROR",
        message: `Model provider returned HTTP ${response.status}.`
      };
    }

    let payload;
    try {
      payload = await response.json();
    } catch {
      return {
        ok: false,
        status: 502,
        errorCode: "PROVIDER_MALFORMED_JSON",
        message: "Upstream model provider returned non-JSON envelope."
      };
    }

    const rawText = payload?.candidates?.[0]?.content?.parts?.[0]?.text || "";
    if (!rawText.trim()) {
      return {
        ok: false,
        status: 502,
        errorCode: "EMPTY_MODEL_OUTPUT",
        message: "Model provider returned an empty response."
      };
    }

    return {
      ok: true,
      rawText,
      modelProvider: "google-gemini",
      providerModelIdentifier: this.config.geminiModel,
      modelVersion: payload?.modelVersion || this.config.geminiModelVersion || null
    };
  }
}
