import { HOUR, MIN, type Clients } from './http.js';
import type {
  CgExchangeRates, CgInfo, CgMarketChart, CgMulti, CgOhlcv, CgToken, HeliusBalances, PortfolioSnapshot, SimplePrices, TokenHolding,
} from './types.js';

export const WSOL = 'So11111111111111111111111111111111111111112';
/** Helius reports native SOL under this pseudo-mint; CoinGecko knows it as wrapped SOL. */
export const NATIVE_SOL = 'So11111111111111111111111111111111111111111';
export const MAX_TOKENS = 20;
const DUST_USD = 0.01;
const GT_WEED = 50;
const DEFAULT_USD_NGN = 1540;

export const STABLE_MINTS = new Set([
  'EPjFWdd5AufLZhwuJDxSYb8bp9GvDzaY1HYvHk9cC1Rs', // USDC
  'Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB', // USDT
  '2b1kV6DkPAnxd5ixfnxCpjxmKwqjjaYmCZfHsFu24GXo', // PYUSD
  'USDSwr9ApdHk5bvJKMjzff41FfuX8bSxdKcR81vTwcA', // USDS
]);

/** Cache lifetimes (CLAUDE.md data plan). */
export const TTL = {
  wallet: MIN, // Helius costs 100 credits a call: one per wallet per minute at most
  prices: MIN,
  multi: HOUR,
  info: 24 * HOUR,
  chart: HOUR,
  fx: 6 * HOUR,
};

const num = (s: string | number | null | undefined): number | null => {
  if (s === null || s === undefined || s === '') return null;
  const n = typeof s === 'number' ? s : Number(s);
  return Number.isFinite(n) ? n : null;
};

/** "yes" means the authority is still active. CoinGecko uses "yes" / "no" / "unknown". */
const active = (v: string | null | undefined) => v === 'yes';

/** Price series as [ms, usd], oldest first. */
export type Series = [number, number][];

export function seriesFromMarketChart(c: CgMarketChart | null): Series {
  return (c?.prices ?? []).filter(([, p]) => Number.isFinite(p)).sort((a, b) => a[0] - b[0]);
}

export function seriesFromOhlcv(o: CgOhlcv | null): Series {
  return (o?.data?.attributes?.ohlcv_list ?? []).map(([t, , , , c]) => [t * 1000, c] as [number, number]).sort((a, b) => a[0] - b[0]);
}

/** Price at time t: last point at or before t; before the first point, the first point (backfill). */
export function priceAt(s: Series, t: number): number | null {
  if (s.length === 0) return null;
  if (t < s[0][0]) return s[0][1];
  let lo = 0, hi = s.length - 1;
  while (lo < hi) {
    const mid = (lo + hi + 1) >> 1;
    if (s[mid][0] <= t) lo = mid; else hi = mid - 1;
  }
  return s[lo][1];
}

export function stdev(xs: number[]): number | null {
  if (xs.length < 3) return null;
  const m = xs.reduce((a, b) => a + b, 0) / xs.length;
  return Math.sqrt(xs.reduce((a, b) => a + (b - m) ** 2, 0) / (xs.length - 1));
}

interface Held { mint: string; balance: number; heliusUsd: number; heliusPrice: number | null; symbol?: string; name?: string; logo?: string | null }

/** Wallet balances worth something, native SOL merged into wSOL, largest first, capped. */
export function heldTokens(h: HeliusBalances): Held[] {
  const by = new Map<string, Held>();
  for (const b of h.balances ?? []) {
    if (!(b.balance > 0)) continue;
    const mint = b.mint === NATIVE_SOL ? WSOL : b.mint;
    const usd = b.usdValue ?? 0;
    const prev = by.get(mint);
    if (prev) {
      prev.balance += b.balance;
      prev.heliusUsd += usd;
    } else {
      by.set(mint, { mint, balance: b.balance, heliusUsd: usd, heliusPrice: b.pricePerToken ?? null, symbol: b.symbol, name: b.name, logo: b.logoUri });
    }
  }
  // Helius prices the tokens it knows; unpriced long-tail tokens (mostly spam airdrops) are left out.
  return [...by.values()].filter((t) => t.heliusUsd > 0).sort((a, b) => b.heliusUsd - a.heliusUsd).slice(0, MAX_TOKENS);
}

export interface PortfolioInputs {
  wallet: string;
  helius: HeliusBalances;
  prices: SimplePrices | null;
  multi: CgMulti | null;
  infos: Record<string, CgInfo | null>;
  series: Record<string, Series>;
  fx: CgExchangeRates | null;
  now: number;
}

/** Pure: everything fetched in, the app's PortfolioSnapshot out. */
export function buildSnapshot(i: PortfolioInputs): PortfolioSnapshot {
  const held = heldTokens(i.helius);
  const meta = new Map<string, CgToken>((i.multi?.data ?? []).map((t) => [t.attributes.address, t]));

  const rows = held.map((h) => {
    const p = i.prices?.[h.mint];
    const m = meta.get(h.mint)?.attributes;
    const price = num(p?.usd) ?? num(m?.price_usd) ?? h.heliusPrice ?? (h.balance > 0 ? h.heliusUsd / h.balance : 0);
    const value = h.balance * price;
    const info = i.infos[h.mint]?.data?.attributes;
    const gt = num(info?.gt_score);
    const honeypot = info?.is_honeypot === 'yes';
    return {
      h, price, value,
      change: num(p?.usd_24h_change) ?? 0,
      gt: gt === null ? null : Math.round(gt),
      honeypot,
      freeze: active(info?.freeze_authority),
      symbol: (m?.symbol || h.symbol || h.mint.slice(0, 4)).toUpperCase(),
      name: h.mint === WSOL ? 'Solana' : m?.name || h.name || h.symbol || 'Unknown',
      logo: m?.image_url || h.logo || null,
      liquidity: num(m?.total_reserve_in_usd),
    };
  })
    .filter((r) => r.value >= DUST_USD)
    // A holding worth more than all of its token's pool liquidity cannot be real (manipulated or
    // scam pricing, e.g. a wallet "worth" $216M in a token with a few thousand dollars of pools).
    .filter((r) => r.liquidity === null || r.value <= r.liquidity);

  const total = rows.reduce((a, r) => a + r.value, 0);
  // Value 24h ago with the same holdings: deposits never count as gains.
  const prev = rows.reduce((a, r) => a + r.value / (1 + r.change / 100), 0);
  const change24hUsd = total - prev;
  const change24hPct = prev > 0 ? (total / prev - 1) * 100 : 0;

  const tokens: TokenHolding[] = rows.map((r) => ({
    mint: r.h.mint,
    symbol: r.symbol,
    name: r.name,
    share: total > 0 ? r.value / total : 0,
    price: r.price,
    change24h: r.change,
    valueUsd: r.value,
    gtScore: r.gt,
    risky: (r.gt !== null && r.gt < GT_WEED) || r.honeypot,
    stable: STABLE_MINTS.has(r.h.mint),
    isHoneypot: r.honeypot,
    hasFreezeAuthority: r.freeze,
    logoUri: r.logo,
  }));

  // Portfolio value on an hourly grid over 14 days, holdings constant.
  const nowHour = Math.floor(i.now / HOUR) * HOUR;
  const hours = Array.from({ length: 14 * 24 + 1 }, (_, k) => nowHour - (14 * 24 - k) * HOUR);
  const hasHistory = rows.some((r) => (i.series[r.h.mint]?.length ?? 0) > 1);
  const valueAt = (t: number) => rows.reduce((a, r) => {
    const s = i.series[r.h.mint];
    const p = s && s.length ? priceAt(s, t) ?? r.price : r.price;
    return a + r.h.balance * p;
  }, 0);
  const grid = hours.map(valueAt);
  grid[grid.length - 1] = total;

  const daily = grid.filter((_, k) => (grid.length - 1 - k) % 24 === 0); // 15 closes, oldest first
  const weekAgo = grid[grid.length - 1 - 7 * 24];
  const change7dPct = hasHistory && weekAgo > 0 ? (total / weekAgo - 1) * 100 : 0;
  const prior7 = daily.slice(-8, -1);
  const newHigh7d = hasHistory && total > 0 && prior7.length > 0 && total > Math.max(...prior7);
  const returns = daily.slice(1).map((v, k) => (daily[k] > 0 ? v / daily[k] - 1 : 0));
  const vol = hasHistory ? stdev(returns) : null;

  const r2 = (x: number) => Math.round(x * 100) / 100;
  const usd = i.fx?.rates?.usd?.value, ngn = i.fx?.rates?.ngn?.value;

  return {
    wallet: i.wallet,
    totalUsd: r2(total),
    change24hPct: Math.round(change24hPct * 100) / 100,
    change24hUsd: r2(change24hUsd),
    change7dPct: Math.round(change7dPct * 100) / 100,
    newHigh7d,
    volatility14d: vol === null ? null : Math.round(vol * 10000) / 100,
    fx: { usdNgn: usd && ngn ? Math.round((ngn / usd) * 100) / 100 : DEFAULT_USD_NGN },
    tokens,
    sparkline: hasHistory ? grid.slice(-25).map(r2) : [],
    events: [],
    asOf: new Date(i.now).toISOString(),
    source: 'live',
  };
}

/** Fetch everything for a wallet (cached per the data plan) and build the snapshot. */
export async function fetchPortfolio(c: Clients, wallet: string, now = Date.now()): Promise<PortfolioSnapshot> {
  const helius = await c.helius<HeliusBalances>(`/v1/wallet/${wallet}/balances`, TTL.wallet);
  const held = heldTokens(helius);
  const mints = held.map((h) => h.mint);
  if (mints.length === 0) {
    return buildSnapshot({ wallet, helius, prices: null, multi: null, infos: {}, series: {}, fx: await c.cg<CgExchangeRates>('/exchange_rates', TTL.fx).catch(() => null), now });
  }
  const list = mints.join(',');
  const [prices, multi, fx] = await Promise.all([
    c.cg<SimplePrices>(`/simple/token_price/solana?contract_addresses=${list}&vs_currencies=usd&include_24hr_change=true`, TTL.prices),
    // Names, logos and coin ids are nice to have; prices and 24h change are not optional.
    c.cg<CgMulti>(`/onchain/networks/solana/tokens/multi/${list}`, TTL.multi).catch(() => null),
    c.cg<CgExchangeRates>('/exchange_rates', TTL.fx).catch(() => null),
  ]);
  const coinId = new Map((multi?.data ?? []).map((t) => [t.attributes.address, t.attributes.coingecko_coin_id ?? null]));

  const infos: Record<string, CgInfo | null> = {};
  const series: Record<string, Series> = {};
  await Promise.all(mints.map(async (mint) => {
    infos[mint] = await c.cg<CgInfo>(`/onchain/networks/solana/tokens/${mint}/info`, TTL.info).catch(() => null);
    if (STABLE_MINTS.has(mint)) return; // flat at $1: no chart credits spent
    const id = coinId.get(mint);
    series[mint] = id
      ? seriesFromMarketChart(await c.cg<CgMarketChart>(`/coins/${encodeURIComponent(id)}/market_chart?vs_currency=usd&days=14`, TTL.chart).catch(() => null))
      : seriesFromOhlcv(await c.cg<CgOhlcv>(`/onchain/networks/solana/tokens/${mint}/ohlcv/hour?limit=336&currency=usd`, TTL.chart).catch(() => null));
  }));
  return buildSnapshot({ wallet, helius, prices, multi, infos, series, fx, now });
}
