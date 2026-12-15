import type { VercelRequest, VercelResponse } from '@vercel/node';
import { ConfigError, readEnv } from './env.js';
import { makeClients, UpstreamError, type Clients } from './http.js';

/**
 * Wraps a route: GET only, env-built clients, CDN cache headers, and errors that never carry
 * upstream URLs, headers or keys (only a code and, for upstream failures, the service name).
 */
export function route(sMaxAge: number, run: (req: VercelRequest, c: Clients) => Promise<{ status: number; body: unknown }>) {
  return async (req: VercelRequest, res: VercelResponse) => {
    if (req.method !== 'GET') {
      res.setHeader('Allow', 'GET');
      return res.status(405).json({ error: 'method_not_allowed' });
    }
    try {
      const { status, body } = await run(req, makeClients(readEnv()));
      if (status === 200) res.setHeader('Cache-Control', `public, s-maxage=${sMaxAge}, stale-while-revalidate=${sMaxAge * 5}`);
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

export const param = (v: string | string[] | undefined) => (Array.isArray(v) ? v[0] : v);
