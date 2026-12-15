import { MIN, type Clients } from './http.js';
import type { CgInfo, CgPool, CgPools, Seed } from './types.js';
import { TTL } from './portfolio.js';

const num = (s: string | null | undefined): number | null => {
  if (s === null || s === undefined || s === '') return null;
  const n = Number(s);
  return Number.isFinite(n) ? n : null;
};

/** Pools thinner than this are not offered as seeds (new pools start small; the app shows liquidity). */
export const MIN_LIQUIDITY_USD: Record<Seed['kind'], number> = { trending: 10_000, new: 2_000 };
export const PER_LIST = 10;

export function seedOf(p: CgPool, kind: Seed['kind']): Seed | null {
  const baseId = p.relationships?.base_token?.data?.id ?? '';
  const mint = baseId.startsWith('solana_') ? baseId.slice('solana_'.length) : '';
  if (!mint) return null;
  const symbol = (p.attributes.name.split(' / ')[0] ?? '').trim();
  return {
    mint,
    symbol: symbol.toUpperCase(),
    name: symbol,
    pool: p.attributes.address,
    priceUsd: num(p.attributes.base_token_price_usd),
    change24h: num(p.attributes.price_change_percentage?.h24),
    liquidityUsd: num(p.attributes.reserve_in_usd),
    volume24hUsd: num(p.attributes.volume_usd?.h24),
    poolCreatedAt: p.attributes.pool_created_at ?? null,
    kind,
    gtScore: null,
    isHoneypot: false,
    spark: sparkOf(p),
  };
}

/** Price path from the pool's % changes: price / (1 + change) at each horizon, oldest first. */
export function sparkOf(p: CgPool): number[] {
  const now = num(p.attributes.base_token_price_usd);
  if (now === null || now <= 0) return [];
  const c = p.attributes.price_change_percentage ?? {};
  const back = (pct: string | null | undefined) => {
    const v = num(pct);
    return v === null || v <= -100 ? null : now / (1 + v / 100);
  };
  const pts = [c.h24, c.h6, c.h1, c.m30, c.m15, c.m5].map(back);
  if (pts.some((x) => x === null)) return [];
  return [...(pts as number[]), now].map((v) => Number(v.toPrecision(6)));
}

export function buildSeeds(trending: CgPools | null, fresh: CgPools | null): Seed[] {
  const seen = new Set<string>();
  const pick = (list: CgPools | null, kind: Seed['kind']) =>
    (list?.data ?? [])
      .map((p) => seedOf(p, kind))
      .filter((s): s is Seed => s !== null && (s.liquidityUsd ?? 0) >= MIN_LIQUIDITY_USD[kind])
      .filter((s) => (seen.has(s.mint) ? false : (seen.add(s.mint), true)))
      .slice(0, PER_LIST);
  return [...pick(trending, 'trending'), ...pick(fresh, 'new')];
}

/** Adds GT Score and honeypot flags from token info (cached a day, so only new seeds cost a call). */
export function withInfo(seeds: Seed[], infos: Record<string, CgInfo | null>): Seed[] {
  return seeds.map((s) => {
    const a = infos[s.mint]?.data?.attributes;
    const gt = a?.gt_score;
    return { ...s, gtScore: typeof gt === 'number' ? Math.round(gt) : null, isHoneypot: a?.is_honeypot === 'yes' };
  });
}

export async function fetchSeeds(c: Clients): Promise<Seed[]> {
  const [trending, fresh] = await Promise.all([
    c.cg<CgPools>('/onchain/networks/solana/trending_pools?duration=24h', 5 * MIN),
    c.cg<CgPools>('/onchain/networks/solana/new_pools', 5 * MIN),
  ]);
  const seeds = buildSeeds(trending, fresh);
  const infos: Record<string, CgInfo | null> = {};
  await Promise.all(seeds.map(async (s) => {
    infos[s.mint] = await c.cg<CgInfo>(`/onchain/networks/solana/tokens/${s.mint}/info`, TTL.info).catch(() => null);
  }));
  return withInfo(seeds, infos);
}
