import { InMemoryStateStore } from "./stateStore.mjs";

/**
 * Shared sliding-window per-user and per-IP rate limiter backed by StateStore.
 */
export class SlidingWindowRateLimiter {
  constructor({ windowMs, maxPerUser, maxPerIp, stateStore = null }, nowMs = () => Date.now()) {
    this.windowMs = windowMs;
    this.maxPerUser = maxPerUser;
    this.maxPerIp = maxPerIp;
    this.stateStore = stateStore || new InMemoryStateStore(nowMs);
  }

  async checkAndConsume({ userId, ipAddress }) {
    const ipResult = await this.stateStore.incrementWindowCounter(
      `rl:ip:${ipAddress || "unknown"}`,
      this.windowMs,
      this.maxPerIp
    );
    if (!ipResult.allowed) return ipResult;

    if (userId) {
      const userResult = await this.stateStore.incrementWindowCounter(
        `rl:user:${userId}`,
        this.windowMs,
        this.maxPerUser
      );
      if (!userResult.allowed) return userResult;
      return userResult;
    }
    return ipResult;
  }
}
