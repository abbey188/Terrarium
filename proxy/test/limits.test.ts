import { describe, expect, it } from 'vitest';
import type { VercelRequest, VercelResponse } from '@vercel/node';
import { clientIp, DistinctCap, LIMITS, RateLimiter } from '../lib/limits.js';
import { makeRoutes } from '../lib/routes.js';
import { UpstreamError, type Clients } from '../lib/http.js';

/** Minimal req/res doubles for the Vercel handler signature. */
function call(handler: (req: VercelRequest, res: VercelResponse) => unknown, q: Record<string, string>, ip = '1.2.3.4', method = 'GET') {
  const out = { status: 0, headers: {} as Record<string, string>, body: undefined as unknown };
  const res = {
    setHeader(k: string, v: string) { out.headers[k.toLowerCase()] = v; return res; },
    status(s: number) { out.status = s; return res; },
    json(b: unknown) { out.body = b; return res; },
  } as unknown as VercelResponse;
  const req = { method, query: q, headers: { 'x-real-ip': ip } } as unknown as VercelRequest;
  return Promise.resolve(handler(req, res)).then(() => out);
}

/** Clients that answer instantly with an empty wallet / no seeds / unknown token; counts Helius calls. */
function fakeClients(counter = { helius: 0 }, fail = false): () => Clients {
  return () => ({
    async helius<T>() {
      counter.helius++;
      if (fail) throw new UpstreamError('helius', 401);
      return { balances: [] } as T;
    },
    async cg<T>(path: string) {
      if (path.includes('/tokens/multi/')) return { data: [] } as T;
      if (path.includes('pools')) return { data: [] } as T;
      return null as T;
    },
  });
}

const W = (k: number) => `Wa11et${String(k).replace(/0/g, 'z')}`.padEnd(44, '1');

describe('RateLimiter', () => {
  it('allows the limit per window, then reports seconds to wait', () => {
    let t = 0;
    const r = new RateLimiter(3, 60_000, () => t);
    expect([r.hit('a'), r.hit('a'), r.hit('a')]).toEqual([0, 0, 0]);
    expect(r.hit('a')).toBe(60);
    expect(r.hit('b')).toBe(0); // other IPs unaffected
    t = 30_000;
    expect(r.hit('a')).toBe(30);
    t = 60_001;
    expect(r.hit('a')).toBe(0);
  });
  it('bounds memory by evicting the oldest key', () => {
    const r = new RateLimiter(1, 60_000, () => 0, 2);
    r.hit('a'); r.hit('b'); r.hit('c');
    expect(r.hit('a')).toBe(0); // 'a' was evicted, so it starts fresh
  });
});

describe('DistinctCap', () => {
  it('caps distinct values per key per window, repeats stay allowed', () => {
    let t = 0;
    const c = new DistinctCap(2, 3_600_000, () => t);
    expect(c.allow('ip', 'w1')).toBe(true);
    expect(c.allow('ip', 'w2')).toBe(true);
    expect(c.allow('ip', 'w3')).toBe(false);
    expect(c.allow('ip', 'w1')).toBe(true);
    expect(c.allow('other', 'w3')).toBe(true);
    t = 3_600_000;
    expect(c.allow('ip', 'w3')).toBe(true);
  });
});

describe('clientIp', () => {
  it('prefers x-real-ip, then the first forwarded hop', () => {
    expect(clientIp({ 'x-real-ip': '9.9.9.9', 'x-forwarded-for': '1.1.1.1' })).toBe('9.9.9.9');
    expect(clientIp({ 'x-forwarded-for': '1.1.1.1, 10.0.0.1' })).toBe('1.1.1.1');
    expect(clientIp({})).toBe('unknown');
  });
});

describe('routes', () => {
  it('portfolio: rate limited per IP with Retry-After', async () => {
    const { portfolio } = makeRoutes({ clients: fakeClients(), now: () => 0 });
    for (let k = 0; k < LIMITS.portfolioPerMin; k++) expect((await call(portfolio, { wallet: W(1) })).status).toBe(200);
    const r = await call(portfolio, { wallet: W(1) });
    expect(r.status).toBe(429);
    expect(r.body).toEqual({ error: 'rate_limited' });
    expect(Number(r.headers['retry-after'])).toBeGreaterThan(0);
    expect(r.headers['cache-control']).toBe('no-store');
    expect((await call(portfolio, { wallet: W(1) }, '5.6.7.8')).status).toBe(200);
  });

  it('portfolio: caps distinct wallets per IP before any Helius call', async () => {
    const counter = { helius: 0 };
    const { portfolio } = makeRoutes({ clients: fakeClients(counter), now: () => 0 });
    for (let k = 0; k < LIMITS.walletsPerIpPerHour; k++) expect((await call(portfolio, { wallet: W(k) })).status).toBe(200);
    const before = counter.helius;
    const r = await call(portfolio, { wallet: W(99) });
    expect(r.status).toBe(429);
    expect(r.body).toEqual({ error: 'wallet_limit' });
    expect(counter.helius).toBe(before);
    expect((await call(portfolio, { wallet: W(0) })).status).toBe(200); // a wallet already seen still works
  });

  it('short edge caching on success for all three routes', async () => {
    const { portfolio, token, discover } = makeRoutes({ clients: fakeClients(), now: () => 0 });
    expect((await call(portfolio, { wallet: W(1) })).headers['cache-control']).toBe('public, s-maxage=60, stale-while-revalidate=60');
    expect((await call(discover, {})).headers['cache-control']).toBe('public, s-maxage=120, stale-while-revalidate=120');
    const miss = await call(token, { mint: W(2) });
    expect(miss.status).toBe(404);
    expect(miss.headers['cache-control']).toBe('no-store');
  });

  it('token and discover are rate limited too', async () => {
    const { token, discover } = makeRoutes({ clients: fakeClients(), now: () => 0 });
    for (let k = 0; k < LIMITS.discoverPerMin; k++) await call(discover, {});
    expect((await call(discover, {})).status).toBe(429);
    for (let k = 0; k < LIMITS.tokenPerMin; k++) await call(token, { mint: W(3) });
    expect((await call(token, { mint: W(3) })).status).toBe(429);
  });

  it('validation, method and upstream errors leak nothing', async () => {
    const { portfolio } = makeRoutes({ clients: fakeClients({ helius: 0 }, true), now: () => 0 });
    expect((await call(portfolio, { wallet: 'bad' })).status).toBe(400);
    expect((await call(portfolio, { wallet: W(1) }, '1.2.3.4', 'POST')).status).toBe(405);
    const r = await call(portfolio, { wallet: W(1) });
    expect(r.status).toBe(502);
    expect(r.body).toEqual({ error: 'upstream', service: 'helius' });
  });
});
