import type { VercelRequest, VercelResponse } from '@vercel/node';
import { ConfigError, readEnv } from './env.js';
import { makeClients, UpstreamError, type Clients } from './http.js';
import { clientIp, RateLimiter } from './limits.js';

export interface Ctx {
  clients: Clients;
  ip: string;
}

export interface RouteOptions {
  /** Edge cache lifetime in seconds (short: data moves, credits are finite). */
  sMaxAge: number;
  /** Per-IP request limiter for this route. */
  limiter: RateLimiter;
  /** For tests: build clients without real env or network. */
  clients?: () => Clients;
}

type Result = { status: number; body: unknown; retryAfter?: number };

/**
 * Wraps a route: GET only, per-IP rate limit, env-built clients, short CDN caching, and errors
 * that never carry upstream URLs, headers or keys (only a code and, for upstream failures, the
 * service name).
 */
export function route(opts: RouteOptions, run: (req: VercelRequest, ctx: Ctx) => Promise<Result>) {
  return async (req: VercelRequest, res: VercelResponse) => {
    if (req.method !== 'GET') {
      res.setHeader('Allow', 'GET');
      return res.status(405).json({ error: 'method_not_allowed' });
    }
    const ip = clientIp(req.headers);
    const wait = opts.limiter.hit(ip);
    if (wait > 0) return limited(res, wait, 'rate_limited');
    try {
      const clients = opts.clients ? opts.clients() : makeClients(readEnv());
      const { status, body, retryAfter } = await run(req, { clients, ip });
      if (status === 429) return limited(res, retryAfter ?? 60, (body as { error?: string })?.error ?? 'rate_limited');
      if (status === 200) res.setHeader('Cache-Control', `public, s-maxage=${opts.sMaxAge}, stale-while-revalidate=${opts.sMaxAge}`);
      else res.setHeader('Cache-Control', 'no-store');
      return res.status(status).json(body);
    } catch (e) {
      res.setHeader('Cache-Control', 'no-store');
      if (e instanceof ConfigError) {
        console.error('config: missing env');
        return res.status(500).json({ error: 'not_configured' });
      }
      if (e instanceof UpstreamError) {
        console.error(`upstream: ${e.service} ${e.status}`);
        return res.status(502).json({ error: 'upstream', service: e.service });
      }
      console.error('internal:', e instanceof Error ? e.name : 'unknown');
      return res.status(500).json({ error: 'internal' });
    }
  };
}

function limited(res: VercelResponse, seconds: number, error: string) {
  res.setHeader('Retry-After', String(seconds));
  res.setHeader('Cache-Control', 'no-store');
  return res.status(429).json({ error });
}

export const param = (v: string | string[] | undefined) => (Array.isArray(v) ? v[0] : v);
