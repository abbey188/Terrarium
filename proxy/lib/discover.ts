import { MIN, type Clients } from './http.js';
import type { CgPool, CgPools, Seed } from './types.js';

const num = (s: string | null | undefined): number | null => {
  if (s === null || s === undefined || s === '') return null;
  const n = Number(s);
  return Number.isFinite(n) ? n : null;
};

/** Pools thinner than this are not offered as seeds. */
export const MIN_LIQUIDITY_USD = 10_000;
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
  };
}

export function buildSeeds(trending: CgPools | null, fresh: CgPools | null): Seed[] {
  const seen = new Set<string>();
  const pick = (list: CgPools | null, kind: Seed['kind']) =>
    (list?.data ?? [])
      .map((p) => seedOf(p, kind))
      .filter((s): s is Seed => s !== null && (s.liquidityUsd ?? 0) >= MIN_LIQUIDITY_USD)
      .filter((s) => (seen.has(s.mint) ? false : (seen.add(s.mint), true)))
      .slice(0, PER_LIST);
  return [...pick(trending, 'trending'), ...pick(fresh, 'new')];
}

export async function fetchSeeds(c: Clients): Promise<Seed[]> {
  const [trending, fresh] = await Promise.all([
    c.cg<CgPools>('/onchain/networks/solana/trending_pools?duration=24h', 5 * MIN),
    c.cg<CgPools>('/onchain/networks/solana/new_pools', 5 * MIN),
  ]);
  return buildSeeds(trending, fresh);
}
