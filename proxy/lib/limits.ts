/**
 * Abuse limits, kept in memory per warm function instance (best effort: Vercel can run several
 * instances, so the Vercel Firewall rate-limit rule is the platform-level backstop).
 */

/** Sliding-window counter: at most [limit] hits per [windowMs] per key. */
export class RateLimiter {
  private hits = new Map<string, number[]>();
  constructor(
    private readonly limit: number,
    private readonly windowMs: number,
    private readonly now: () => number = Date.now,
    private readonly maxKeys = 10_000,
  ) {}

  /** Records a hit. Returns 0 if allowed, else seconds until the next slot frees up. */
  hit(key: string): number {
    const t = this.now();
    const list = (this.hits.get(key) ?? []).filter((x) => t - x < this.windowMs);
    if (list.length >= this.limit) {
      this.hits.set(key, list);
      return Math.max(1, Math.ceil((list[0] + this.windowMs - t) / 1000));
    }
    list.push(t);
    if (!this.hits.has(key) && this.hits.size >= this.maxKeys) this.hits.delete(this.hits.keys().next().value as string);
    this.hits.set(key, list);
    return 0;
  }
}

/** Caps how many distinct values (wallets) one key (IP) may ask for within a window. */
export class DistinctCap {
  private seen = new Map<string, Map<string, number>>();
  constructor(
    private readonly max: number,
    private readonly windowMs: number,
    private readonly now: () => number = Date.now,
    private readonly maxKeys = 10_000,
  ) {}

  /** True if [value] is allowed for [key] (already seen in the window, or under the cap). */
  allow(key: string, value: string): boolean {
    const t = this.now();
    const m = this.seen.get(key) ?? new Map<string, number>();
    for (const [v, at] of m) if (t - at >= this.windowMs) m.delete(v);
    if (!m.has(value) && m.size >= this.max) {
      this.seen.set(key, m);
      return false;
    }
    m.set(value, m.get(value) ?? t);
    if (!this.seen.has(key) && this.seen.size >= this.maxKeys) this.seen.delete(this.seen.keys().next().value as string);
    this.seen.set(key, m);
    return true;
  }
}

/** Limits per route (requests per minute per IP) and the wallet cap. */
export const LIMITS = {
  portfolioPerMin: 20,
  tokenPerMin: 60,
  discoverPerMin: 30,
  historyPerMin: 20,
  /** Distinct wallets one IP may look up per hour (each new wallet costs 100 Helius credits). */
  walletsPerIpPerHour: 5,
  /** Distinct wallets per instance per hour, across all IPs: a credit circuit breaker. */
  walletsPerInstancePerHour: 300,
};

/** Client IP as set by Vercel's edge (x-real-ip, then the first x-forwarded-for hop). */
export function clientIp(headers: Record<string, string | string[] | undefined>): string {
  const one = (v: string | string[] | undefined) => (Array.isArray(v) ? v[0] : v);
  const real = one(headers['x-real-ip'])?.trim();
  if (real) return real;
  const fwd = one(headers['x-forwarded-for'])?.split(',')[0]?.trim();
  return fwd || 'unknown';
}
