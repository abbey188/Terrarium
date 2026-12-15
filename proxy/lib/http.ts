import type { Env } from './env.js';

/** Minimal fetch shape so tests can inject fixtures. */
export type Fetcher = (url: string, init: { headers: Record<string, string> }) => Promise<{ status: number; json(): Promise<unknown> }>;

/** Upstream failure. The message names the service and status only: never a URL, header or key. */
export class UpstreamError extends Error {
  constructor(public readonly service: 'coingecko' | 'helius', public readonly status: number) {
    super(`${service} request failed (${status})`);
    this.name = 'UpstreamError';
  }
}

/** Small in-memory TTL cache; lives as long as a warm function instance. */
export class TtlCache {
  private map = new Map<string, { at: number; ttl: number; value: unknown }>();
  constructor(private readonly max = 500, private readonly now: () => number = Date.now) {}

  get<T>(key: string): T | undefined {
    const hit = this.map.get(key);
    if (!hit) return undefined;
    if (this.now() - hit.at > hit.ttl) {
      this.map.delete(key);
      return undefined;
    }
    return hit.value as T;
  }

  set(key: string, value: unknown, ttlMs: number) {
    if (this.map.size >= this.max) this.map.delete(this.map.keys().next().value as string);
    this.map.set(key, { at: this.now(), ttl: ttlMs, value });
  }

  clear() {
    this.map.clear();
  }
}

export const MIN = 60_000;
export const HOUR = 60 * MIN;

export interface Clients {
  /** CoinGecko GET. Returns null on 404 (e.g. no onchain info for a token). */
  cg<T>(path: string, ttlMs: number): Promise<T | null>;
  /** Helius GET (Wallet API). */
  helius<T>(path: string, ttlMs: number): Promise<T>;
}

const sharedCache = new TtlCache();

export function makeClients(env: Env, fetcher: Fetcher = fetch as unknown as Fetcher, cache: TtlCache = sharedCache): Clients {
  async function get<T>(service: 'coingecko' | 'helius', url: string, headers: Record<string, string>, ttl: number, key: string): Promise<T | null> {
    const cached = cache.get<T | null>(key);
    if (cached !== undefined) return cached;
    let res;
    try {
      res = await fetcher(url, { headers: { accept: 'application/json', ...headers } });
    } catch {
      throw new UpstreamError(service, 0);
    }
    if (res.status === 404) {
      cache.set(key, null, ttl);
      return null;
    }
    if (res.status < 200 || res.status >= 300) throw new UpstreamError(service, res.status);
    const body = (await res.json()) as T;
    cache.set(key, body, ttl);
    return body;
  }

  return {
    cg: (path, ttl) => get('coingecko', env.cgBase + path, { [env.cgHeader]: env.cgKey }, ttl, 'cg:' + path),
    helius: async (path, ttl) => {
      const body = await get<never>('helius', 'https://api.helius.xyz' + path, { 'X-Api-Key': env.heliusKey }, ttl, 'helius:' + path);
      if (body === null) throw new UpstreamError('helius', 404);
      return body;
    },
  };
}

/** Solana address check (base58, 32-44 chars) before any upstream call. */
export const isAddress = (s: unknown): s is string => typeof s === 'string' && /^[1-9A-HJ-NP-Za-km-z]{32,44}$/.test(s);
