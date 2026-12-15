/** Mirrors app/src/main/java/com/tobirama/terrarium/data/PortfolioSnapshot.kt. Keep in sync. */
export interface PortfolioSnapshot {
  wallet: string;
  totalUsd: number;
  change24hPct: number;
  change24hUsd: number;
  change7dPct: number;
  newHigh7d: boolean;
  volatility14d: number | null;
  fx: { usdNgn: number };
  tokens: TokenHolding[];
  sparkline: number[];
  events: { type: 'new_high' | 'deposit' | 'new_weed' | 'new_seed'; at: string; mint?: string }[];
  asOf: string;
  source: 'live' | 'cached' | 'sample';
}

export interface TokenHolding {
  mint: string;
  symbol: string;
  name: string;
  share: number;
  price: number;
  change24h: number;
  valueUsd: number;
  gtScore: number | null;
  risky: boolean;
  stable: boolean;
  isHoneypot: boolean;
  hasFreezeAuthority: boolean;
  logoUri: string | null;
}

/** Mirrors data/TokenDetail.kt. */
export interface TokenDetail {
  mint: string;
  symbol: string;
  name: string;
  priceUsd: number | null;
  gtScore: number | null;
  isHoneypot: boolean;
  marketCapUsd: number | null;
  volume24hUsd: number | null;
  holders: number | null;
  liquidityUsd: number | null;
  top10Pct: number | null;
  mintRenounced: boolean | null;
  freezeRenounced: boolean | null;
  charts: Record<'1H' | '1D' | '1W' | '1M', number[]>;
}

export interface Seed {
  mint: string;
  symbol: string;
  name: string;
  pool: string;
  priceUsd: number | null;
  change24h: number | null;
  liquidityUsd: number | null;
  volume24hUsd: number | null;
  poolCreatedAt: string | null;
  kind: 'trending' | 'new';
  gtScore: number | null;
  isHoneypot: boolean;
  /** Prices at -24h, -6h, -1h, -30m, -15m, -5m and now, from the pool's own price changes. */
  spark: number[];
}

// ---- upstream shapes (only the fields we read) ----

export interface HeliusBalances {
  balances: { mint: string; symbol?: string; name?: string; balance: number; decimals?: number; usdValue?: number | null; pricePerToken?: number | null; logoUri?: string | null }[];
  pagination?: { page: number; limit: number; hasMore: boolean };
}

export type SimplePrices = Record<string, { usd?: number; usd_24h_change?: number | null }>;

export interface CgToken {
  id: string;
  attributes: {
    address: string; name: string; symbol: string; image_url?: string | null; coingecko_coin_id?: string | null;
    price_usd?: string | null; fdv_usd?: string | null; market_cap_usd?: string | null; total_reserve_in_usd?: string | null;
    volume_usd?: { h24?: string | null } | null;
  };
}

export interface CgMulti { data: CgToken[] }

export interface CgInfo {
  data: {
    attributes: {
      gt_score?: number | null; is_honeypot?: string | null; mint_authority?: string | null; freeze_authority?: string | null;
      holders?: { count?: number | null; distribution_percentage?: { top_10?: string | null } | null } | null;
    };
  };
}

export interface CgMarketChart { prices: [number, number][] }
export interface CgOhlcv { data: { attributes: { ohlcv_list: [number, number, number, number, number, number][] } } }
export interface CgExchangeRates { rates: Record<string, { value: number }> }

export interface CgPool {
  id: string;
  attributes: {
    name: string; address: string; base_token_price_usd?: string | null; reserve_in_usd?: string | null; pool_created_at?: string | null;
    price_change_percentage?: { m5?: string | null; m15?: string | null; m30?: string | null; h1?: string | null; h6?: string | null; h24?: string | null } | null; volume_usd?: { h24?: string | null } | null;
  };
  relationships?: { base_token?: { data?: { id?: string } } };
}
export interface CgPools { data: CgPool[] }
