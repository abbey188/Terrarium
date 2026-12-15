import { HOUR, MIN, type Clients } from './http.js';
import { STABLE_MINTS, seriesFromMarketChart, seriesFromOhlcv, type Series, TTL } from './portfolio.js';
import type { CgInfo, CgMarketChart, CgMulti, CgOhlcv, TokenDetail } from './types.js';

const num = (s: string | number | null | undefined): number | null => {
  if (s === null || s === undefined || s === '') return null;
  const n = Number(s);
  return Number.isFinite(n) ? n : null;
};

/** CoinGecko authority flag to "renounced": "no" -> true, "yes" -> false, unknown -> null. */
const renounced = (v: string | null | undefined): boolean | null => (v === 'no' ? true : v === 'yes' ? false : null);

/** Evenly pick [n] points from the window [fromMs, toMs] of a series (step lookup, oldest first). */
export function resample(s: Series, fromMs: number, toMs: number, n: number): number[] {
  if (s.length === 0) return [];
  const out: number[] = [];
  let j = 0;
  for (let k = 0; k < n; k++) {
    const t = fromMs + ((toMs - fromMs) * k) / (n - 1);
    while (j + 1 < s.length && s[j + 1][0] <= t) j++;
    out.push(s[j][0] <= t ? s[j][1] : s[0][1]);
  }
  return out.map((v) => Number(v.toPrecision(6)));
}

export function buildTokenDetail(
  mint: string,
  multi: CgMulti | null,
  info: CgInfo | null,
  short: Series,
  long: Series,
  now: number,
): TokenDetail {
  const m = multi?.data?.find((t) => t.attributes.address === mint)?.attributes;
  const a = info?.data?.attributes;
  const gt = num(a?.gt_score ?? null);
  const stable = STABLE_MINTS.has(mint);
  const flat = (n: number) => (stable ? Array(n).fill(1) : []);
  return {
    mint,
    symbol: (m?.symbol ?? '').toUpperCase(),
    name: m?.name ?? '',
    priceUsd: num(m?.price_usd),
    gtScore: gt === null ? null : Math.round(gt),
    isHoneypot: a?.is_honeypot === 'yes',
    marketCapUsd: num(m?.market_cap_usd) ?? num(m?.fdv_usd),
    volume24hUsd: num(m?.volume_usd?.h24),
    holders: num(a?.holders?.count ?? null),
    liquidityUsd: num(m?.total_reserve_in_usd),
    top10Pct: num(a?.holders?.distribution_percentage?.top_10),
    mintRenounced: renounced(a?.mint_authority),
    freezeRenounced: renounced(a?.freeze_authority),
    charts: {
      '1H': short.length ? resample(short, now - HOUR, now, 13) : flat(13),
      '1D': short.length ? resample(short, now - 24 * HOUR, now, 25) : flat(25),
      '1W': long.length ? resample(long, now - 7 * 24 * HOUR, now, 29) : flat(29),
      '1M': long.length ? resample(long, now - 30 * 24 * HOUR, now, 31) : flat(31),
    },
  };
}

export async function fetchTokenDetail(c: Clients, mint: string, now = Date.now()): Promise<TokenDetail | null> {
  const [multi, info] = await Promise.all([
    c.cg<CgMulti>(`/onchain/networks/solana/tokens/multi/${mint}`, TTL.multi),
    c.cg<CgInfo>(`/onchain/networks/solana/tokens/${mint}/info`, TTL.info).catch(() => null),
  ]);
  if (!multi?.data?.length) return null;
  let short: Series = [], long: Series = [];
  if (!STABLE_MINTS.has(mint)) {
    const id = multi.data[0].attributes.coingecko_coin_id;
    if (id) {
      const q = (days: number) => `/coins/${encodeURIComponent(id)}/market_chart?vs_currency=usd&days=${days}`;
      [short, long] = await Promise.all([
        c.cg<CgMarketChart>(q(1), 15 * MIN).then(seriesFromMarketChart), // 5-minute points
        c.cg<CgMarketChart>(q(30), HOUR).then(seriesFromMarketChart), // hourly points
      ]);
    } else {
      const base = `/onchain/networks/solana/tokens/${mint}/ohlcv`;
      [short, long] = await Promise.all([
        c.cg<CgOhlcv>(`${base}/minute?aggregate=5&limit=288&currency=usd`, 15 * MIN).then(seriesFromOhlcv),
        c.cg<CgOhlcv>(`${base}/hour?limit=720&currency=usd`, HOUR).then(seriesFromOhlcv),
      ]);
    }
  }
  return buildTokenDetail(mint, multi, info, short, long, now);
}
