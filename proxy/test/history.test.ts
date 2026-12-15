import { describe, expect, it } from 'vitest';
import { buildHistory, combine, MAX_HOLDINGS, parseHoldings, PERIODS, type HoldingHistory } from '../lib/history.js';
import { makeRoutes } from '../lib/routes.js';
import type { Clients } from '../lib/http.js';

const NOW = Date.parse('2026-12-15T12:00:00Z');
const H = 3_600_000;
const SOL = 'So11111111111111111111111111111111111111112';
const USDC = 'EPjFWdd5AufLZhwuJDxSYb8bp9GvDzaY1HYvHk9cC1Rs';
const JUP = 'JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN';

/** Hourly series from `hoursBack` ago to now, price = f(hours ago). */
const hourly = (hoursBack: number, f: (h: number) => number): [number, number][] =>
  Array.from({ length: hoursBack + 1 }, (_, i) => [NOW - (hoursBack - i) * H, f(hoursBack - i)] as [number, number]);

describe('history maths', () => {
  it('weights each price series by the amount held today and adds stables at $1', () => {
    const sol: HoldingHistory = { mint: SOL, qty: 2, stable: false, short: hourly(24, (h) => 100 + h), long: hourly(720, (h) => 100 + h) };
    const usdc: HoldingHistory = { mint: USDC, qty: 50, stable: true, short: [], long: [] };
    const d = combine([sol, usdc], '1D', NOW)!;
    expect(d.points).toHaveLength(PERIODS['1D'].points);
    expect(d.points[0]).toBe(2 * 124 + 50); // 24 h ago SOL was 124
    expect(d.points.at(-1)).toBe(2 * 100 + 50); // now: 100
    expect(d.coverage).toBe(1);
    expect(d.toMs - d.fromMs).toBe(24 * H);
    const m = combine([sol, usdc], '1M', NOW)!;
    expect(m.points[0]).toBe(2 * 820 + 50);
  });

  it('never backfills: a token without history over the period drops coverage and hides the period', () => {
    const sol: HoldingHistory = { mint: SOL, qty: 1, stable: false, short: hourly(24, () => 100), long: hourly(720, () => 100) };
    const young: HoldingHistory = { mint: JUP, qty: 100, stable: false, short: hourly(24, () => 1), long: hourly(48, () => 1) };
    // JUP is 50% of value and has only 2 days of history: 1W and 1M are hidden, 1D is fine.
    const h = buildHistory([sol, young], NOW);
    expect(h.periods['1D']).not.toBeNull();
    expect(h.periods['1W']).toBeNull();
    expect(h.periods['1M']).toBeNull();
    expect(h.basis).toBe('current_holdings');
  });

  it('a tiny holding without history is left out but the period still shows (coverage >= 95%)', () => {
    const sol: HoldingHistory = { mint: SOL, qty: 1, stable: false, short: hourly(24, () => 100), long: hourly(720, () => 100) };
    const dust: HoldingHistory = { mint: JUP, qty: 2, stable: false, short: [], long: [] };
    const d = combine([sol, dust], '1W', NOW)!;
    expect(d.coverage).toBe(1); // dust has no price now either, so it adds no value
    const small: HoldingHistory = { mint: JUP, qty: 4, stable: false, short: hourly(24, () => 1), long: hourly(24, () => 1) };
    const w = combine([sol, small], '1W', NOW)!;
    expect(w.coverage).toBeCloseTo(100 / 104, 3);
    expect(w.points.every((p) => p === 100)).toBe(true);
  });

  it('only stables or nothing held: no chart', () => {
    expect(combine([{ mint: USDC, qty: 10, stable: true, short: [], long: [] }], '1D', NOW)).toBeNull();
    expect(combine([], '1D', NOW)).toBeNull();
  });
});

describe('history input', () => {
  it('parses mint:qty pairs and rejects anything else', () => {
    expect(parseHoldings(`${SOL}:1.5,${USDC}:20`)).toEqual([{ mint: SOL, qty: 1.5 }, { mint: USDC, qty: 20 }]);
    for (const bad of [undefined, '', `${SOL}`, `${SOL}:0`, `${SOL}:-1`, `${SOL}:abc`, `nope:1`, `${SOL}:1:2`, `${SOL}:1,${SOL}:2`]) {
      expect(parseHoldings(bad)).toBeNull();
    }
    const many = Array.from({ length: MAX_HOLDINGS + 1 }, (_, i) => `${SOL.slice(0, -2)}${String(10 + i)}:1`).join(',');
    expect(parseHoldings(many)).toBeNull();
  });

  it('route: 400 on bad input, rate limited, cached at the edge', async () => {
    const clients = (): Clients => ({ cg: async () => null, helius: async () => { throw new Error('no helius here'); } });
    const r = makeRoutes({ clients, now: () => NOW });
    const res = () => {
      const o: { code?: number; body?: unknown; headers: Record<string, string> } = { headers: {} };
      const api = {
        setHeader: (k: string, v: string) => { o.headers[k.toLowerCase()] = v; return api; },
        status: (c: number) => { o.code = c; return api; },
        json: (b: unknown) => { o.body = b; return api; },
      };
      return { o, api };
    };
    const call = async (h?: string) => {
      const { o, api } = res();
      // eslint-disable-next-line @typescript-eslint/no-explicit-any
      await r.history({ method: 'GET', query: h ? { h } : {}, headers: { 'x-real-ip': '9.9.9.9' } } as any, api as any);
      return o;
    };
    expect((await call()).code).toBe(400);
    const ok = await call(`${USDC}:5`);
    expect(ok.code).toBe(200);
    expect(ok.headers['cache-control']).toContain('s-maxage=300');
    for (let i = 0; i < 25; i++) await call(`${USDC}:5`);
    expect((await call(`${USDC}:5`)).code).toBe(429);
  });
});
