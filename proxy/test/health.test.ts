import { describe, expect, it } from 'vitest';
import { health, VERSION } from '../lib/health.js';
import handler from '../api/health.js';

describe('/api/health', () => {
  it('reports status, version and time only', () => {
    const h = health(Date.parse('2026-12-15T20:00:00Z'));
    expect(h).toEqual({ status: 'ok', version: VERSION, time: '2026-12-15T20:00:00.000Z' });
    expect(Object.keys(h).sort()).toEqual(['status', 'time', 'version']);
  });

  it('never leaks environment values', () => {
    const before = { ...process.env };
    process.env.COINGECKO_API_KEY = 'test-only-not-a-key-123';
    process.env.HELIUS_API_KEY = 'test-only-not-a-key-456';
    let sent: unknown;
    const headers: Record<string, string> = {};
    const res = {
      setHeader: (k: string, v: string) => { headers[k] = v; },
      status: (code: number) => { expect(code).toBe(200); return res; },
      json: (body: unknown) => { sent = body; return res; },
    };
    handler({} as never, res as never);
    const text = JSON.stringify(sent);
    expect(text).not.toContain('test-only-not-a-key');
    expect(headers['Cache-Control']).toBe('no-store');
    process.env = before;
  });
});
