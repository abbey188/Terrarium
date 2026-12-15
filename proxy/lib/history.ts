import { HOUR, MIN, isAddress, type Clients } from './http.js';
import { priceAt, seriesFromMarketChart, seriesFromOhlcv, STABLE_MINTS, TTL, type Series } from './portfolio.js';
import type { CgMarketChart, CgMulti, CgOhlcv } from './types.js';

/** At most this many holdings per request (same cap as the portfolio). */
export const MAX_HOLDINGS = 20;
/** A period is shown only if holdings with full price history make up this share of value. */
export const MIN_COVERAGE = 0.95;
const DAY = 24 * HOUR;

export type Period = '1D' | '1W' | '1M';
export const PERIODS: Record<Period, { ms: number; points: number; src: 'short' | 'long' }> = {
  '1D': { ms: DAY, points: 25, src: 'short' },
  '1W': { ms: 7 * DAY, points: 29, src: 'long' },
  '1M': { ms: 30 * DAY, points: 31, src: 'long' },
};

/** One holding: amount held now, plus its price history (short = 1 day, long = 30 days). */
export interface HoldingHistory { mint: string; qty: number; stable: boolean; short: Series; long: Series }

/** Portfolio value over a period at today's holdings; null when history is too thin to be honest. */
export interface PeriodSeries { fromMs: number; toMs: number; points: number[]; coverage: number }
export interface PortfolioHistory { asOf: string; basis: 'current_holdings'; periods: Record<Period, PeriodSeries | null> }

/** Parses `h=mint:qty,mint:qty`. Null if malformed, empty, too long, or a qty is not a positive number. */
export function parseHoldings(raw: string | undefined): { mint: string; qty: number }[] | null {
  if (!raw) return null;
  const parts = raw.split(',').filter(Boolean);
  if (parts.length === 0 || parts.length > MAX_HOLDINGS) return null;
  const out: { mint: string; qty: number }[] = [];
  const seen = new Set<string>();
  for (const p of parts) {
    const [mint, q, extra] = p.split(':');
    const qty = Number(q);
    if (extra !== undefined || !isAddress(mint) || !Number.isFinite(qty) || qty <= 0 || seen.has(mint)) return null;
    seen.add(mint);
    out.push({ mint, qty });
  }
  return out;
}

/**
 * Value of today's holdings at each point of the period: sum of qty x price(t). A holding counts
 * only if its history reaches back to the period start (within one step), so nothing is backfilled;
 * stablecoins are $1. If counted holdings are under MIN_COVERAGE of current value, the period is null.
 */
export function combine(holdings: HoldingHistory[], period: Period, now: number): PeriodSeries | null {
  const { ms, points, src } = PERIODS[period];
  const from = now - ms;
  const step = ms / (points - 1);
  const valueNow = (h: HoldingHistory) => h.qty * (h.stable ? 1 : (priceAt(h[src], now) ?? 0));
  const total = holdings.reduce((a, h) => a + valueNow(h), 0);
  if (!(total > 0)) return null;
  const counted = holdings.filter((h) => h.stable || (h[src].length > 1 && h[src][0][0] <= from + step));
  const coverage = counted.reduce((a, h) => a + valueNow(h), 0) / total;
  if (coverage < MIN_COVERAGE || counted.every((h) => h.stable)) return null;
  const out: number[] = [];
  for (let k = 0; k < points; k++) {
    const t = from + step * k;
    out.push(counted.reduce((a, h) => a + h.qty * (h.stable ? 1 : (priceAt(h[src], t) ?? 0)), 0));
  }
  return { fromMs: from, toMs: now, points: out.map((v) => Math.round(v * 100) / 100), coverage: Math.round(coverage * 1000) / 1000 };
}

export function buildHistory(holdings: HoldingHistory[], now: number): PortfolioHistory {
  return {
    asOf: new Date(now).toISOString(),
    basis: 'current_holdings',
    periods: { '1D': combine(holdings, '1D', now), '1W': combine(holdings, '1W', now), '1M': combine(holdings, '1M', now) },
  };
}

/** Price history per holding from CoinGecko (market_chart by coin id, else the onchain OHLCV). */
export async function fetchHistory(c: Clients, asked: { mint: string; qty: number }[], now = Date.now()): Promise<PortfolioHistory> {
  const live = asked.filter((h) => !STABLE_MINTS.has(h.mint));
  const multi = live.length
    ? await c.cg<CgMulti>(`/onchain/networks/solana/tokens/multi/${live.map((h) => h.mint).join(',')}`, TTL.multi).catch(() => null)
    : null;
  const coinId = new Map((multi?.data ?? []).map((t) => [t.attributes.address, t.attributes.coingecko_coin_id ?? null]));
  const holdings = await Promise.all(asked.map(async ({ mint, qty }): Promise<HoldingHistory> => {
    if (STABLE_MINTS.has(mint)) return { mint, qty, stable: true, short: [], long: [] };
    const id = coinId.get(mint);
    if (id) {
      const q = (days: number) => `/coins/${encodeURIComponent(id)}/market_chart?vs_currency=usd&days=${days}`;
      const [short, long] = await Promise.all([
        c.cg<CgMarketChart>(q(1), 15 * MIN).then(seriesFromMarketChart).catch(() => [] as Series),
        c.cg<CgMarketChart>(q(30), HOUR).then(seriesFromMarketChart).catch(() => [] as Series),
      ]);
      return { mint, qty, stable: false, short, long };
    }
    const base = `/onchain/networks/solana/tokens/${mint}/ohlcv`;
    const [short, long] = await Promise.all([
      c.cg<CgOhlcv>(`${base}/minute?aggregate=5&limit=288&currency=usd`, 15 * MIN).then(seriesFromOhlcv).catch(() => [] as Series),
      c.cg<CgOhlcv>(`${base}/hour?limit=720&currency=usd`, HOUR).then(seriesFromOhlcv).catch(() => [] as Series),
    ]);
    return { mint, qty, stable: false, short, long };
  }));
  return buildHistory(holdings, now);
}
