import fs from 'node:fs';
import path from 'node:path';
import { describe, expect, it, vi } from 'vitest';
import { ConfigError, readEnv, type Env } from '../lib/env.js';
import { makeClients, TtlCache, UpstreamError, isAddress, type Fetcher } from '../lib/http.js';
import { buildSnapshot, fetchPortfolio, heldTokens, priceAt, WSOL } from '../lib/portfolio.js';
import { fetchTokenDetail, resample } from '../lib/token.js';
import { fetchSeeds, MIN_LIQUIDITY_USD } from '../lib/discover.js';
import type { HeliusBalances } from '../lib/types.js';

const fx = (name: string) => JSON.parse(fs.readFileSync(path.join(__dirname, 'fixtures', name + '.json'), 'utf8'));

// Fake credentials: tests must prove these never leak into output or errors.
const env: Env = { cgKey: 'TEST-CG-SECRET-123', heliusKey: 'TEST-HELIUS-SECRET-456', cgBase: 'https://pro-api.example/api/v3', cgHeader: 'x-cg-pro-api-key' };
const NOW = Date.parse('2026-12-15T06:19:40Z');
const WALLET = '7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU';
const FAKE = 'FakeWeed1111111111111111111111111111111111';

/** Routes upstream URLs to fixtures and records every call (url + headers). */
function fakeFetch(overrides: Record<string, number> = {}) {
  const calls: { url: string; headers: Record<string, string> }[] = [];
  const fetcher: Fetcher = async (url, init) => {
    calls.push({ url, headers: init.headers });
    const send = (status: number, body: unknown = {}) => ({ status, json: async () => body });
    for (const [frag, status] of Object.entries(overrides)) if (url.includes(frag)) return send(status);
    if (url.includes('/v1/wallet/')) return send(200, fx('helius_balances'));
    if (url.includes('/simple/token_price/')) return send(200, fx('cg_simple'));
    if (url.includes('/tokens/multi/')) {
      const ask = url.split('/tokens/multi/')[1].split('?')[0].split(',');
      const all = fx('cg_multi');
      return send(200, { data: all.data.filter((d: { attributes: { address: string } }) => ask.includes(d.attributes.address)) });
    }
    if (url.includes(`/tokens/${FAKE}/info`)) return send(200, fx('cg_info_fake'));
    if (url.includes('/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263/info')) return send(200, fx('cg_info_bonk'));
    if (url.includes('/info')) return send(404);
    if (url.includes('/coins/wrapped-solana/market_chart') && url.includes('days=1')) return send(200, fx('cg_chart_sol_1d'));
    if (url.includes('/coins/wrapped-solana/market_chart')) return send(200, fx('cg_chart_sol_14d'));
    if (url.includes('/market_chart')) return send(404);
    if (url.includes('/ohlcv/')) return send(200, fx('cg_ohlcv_hour'));
    if (url.includes('/exchange_rates')) return send(200, fx('cg_exchange_rates'));
    if (url.includes('/trending_pools')) return send(200, fx('cg_trending_pools'));
    if (url.includes('/new_pools')) return send(200, fx('cg_new_pools'));
    return send(404);
  };
  return { fetcher, calls };
}

const clients = (f: Fetcher, now = () => NOW) => makeClients(env, f, new TtlCache(500, now));

describe('env', () => {
  it('needs both keys and defaults to the demo base and header', () => {
    expect(() => readEnv({})).toThrow(ConfigError);
    expect(() => readEnv({ COINGECKO_API_KEY: 'x' })).toThrow(ConfigError);
    const e = readEnv({ COINGECKO_API_KEY: ' a ', HELIUS_API_KEY: 'b\r' });
    expect(e).toMatchObject({ cgKey: 'a', heliusKey: 'b', cgBase: 'https://api.coingecko.com/api/v3', cgHeader: 'x-cg-demo-api-key' });
    expect(readEnv({ COINGECKO_API_KEY: 'a', HELIUS_API_KEY: 'b', COINGECKO_BASE_URL: 'https://pro-api.coingecko.com/api/v3/', COINGECKO_KEY_HEADER: 'x-cg-pro-api-key' }).cgBase)
      .toBe('https://pro-api.coingecko.com/api/v3');
  });
  it('config errors do not echo values', () => {
    try { readEnv({ COINGECKO_API_KEY: 'SECRET' }); } catch (e) { expect(String(e)).not.toContain('SECRET'); }
  });
});

describe('portfolio', () => {
  it('builds the app snapshot shape from fixtures', async () => {
    const { fetcher } = fakeFetch();
    const s = await fetchPortfolio(clients(fetcher), WALLET, NOW);
    expect(Object.keys(s).sort()).toEqual(
      ['asOf', 'change24hPct', 'change24hUsd', 'change7dPct', 'events', 'fx', 'newHigh7d', 'sparkline', 'source', 'tokens', 'totalUsd', 'volatility14d', 'wallet'].sort(),
    );
    expect(s.source).toBe('live');
    expect(s.wallet).toBe(WALLET);
    // Native SOL and wSOL merge; spam (unpriced) and zero balances drop out.
    const syms = s.tokens.map((t) => t.symbol);
    expect(syms).toContain('SOL');
    expect(syms.filter((x) => x === 'SOL')).toHaveLength(1);
    expect(syms).not.toContain('$50');
    expect(syms).not.toContain('ZERO');
    expect(s.tokens.find((t) => t.symbol === 'SOL')!.mint).toBe(WSOL);
    // Shares sum to 1 and values to the total.
    expect(s.tokens.reduce((a, t) => a + t.share, 0)).toBeCloseTo(1, 6);
    expect(s.tokens.reduce((a, t) => a + t.valueUsd, 0)).toBeCloseTo(s.totalUsd, 1);
    // Sorted by value.
    const values = s.tokens.map((t) => t.valueUsd);
    expect([...values].sort((a, b) => b - a)).toEqual(values);
  });

  it('computes 24h change from same holdings (no deposits as gains)', async () => {
    const { fetcher } = fakeFetch();
    const s = await fetchPortfolio(clients(fetcher), WALLET, NOW);
    const prev = s.tokens.reduce((a, t) => a + t.valueUsd / (1 + t.change24h / 100), 0);
    expect(s.change24hUsd).toBeCloseTo(s.totalUsd - prev, 1);
    expect(s.change24hPct).toBeCloseTo((s.totalUsd / prev - 1) * 100, 1);
  });

  it('flags risk: weed by GT score, freeze authority, stable, missing info', async () => {
    const { fetcher } = fakeFetch();
    const s = await fetchPortfolio(clients(fetcher), WALLET, NOW);
    const free = s.tokens.find((t) => t.mint === FAKE)!;
    expect(free).toMatchObject({ gtScore: 22, risky: true, hasFreezeAuthority: true, stable: false });
    // Not on CoinGecko: falls back to the Helius price.
    expect(free.price).toBeCloseTo(0.0016, 6);
    const usdc = s.tokens.find((t) => t.symbol === 'USDC')!;
    expect(usdc).toMatchObject({ stable: true, gtScore: null, risky: false });
    const bonk = s.tokens.find((t) => t.symbol === 'BONK')!;
    expect(bonk.gtScore).toBe(50);
    expect(bonk.risky).toBe(false);
  });

  it('derives sparkline, 7d change, volatility and FX from history', async () => {
    const { fetcher } = fakeFetch();
    const s = await fetchPortfolio(clients(fetcher), WALLET, NOW);
    expect(s.sparkline).toHaveLength(25);
    expect(s.sparkline.at(-1)).toBeCloseTo(s.totalUsd, 2);
    expect(s.volatility14d).not.toBeNull();
    expect(s.volatility14d!).toBeGreaterThan(0);
    expect(Number.isFinite(s.change7dPct)).toBe(true);
    expect(s.fx.usdNgn).toBeGreaterThan(100);
  });

  it('sends keys only as headers, to the configured base, and never in URLs', async () => {
    const { fetcher, calls } = fakeFetch();
    await fetchPortfolio(clients(fetcher), WALLET, NOW);
    for (const c of calls) {
      expect(c.url).not.toContain(env.cgKey);
      expect(c.url).not.toContain(env.heliusKey);
      if (c.url.startsWith('https://api.helius.xyz')) expect(c.headers['X-Api-Key']).toBe(env.heliusKey);
      else {
        expect(c.url.startsWith(env.cgBase)).toBe(true);
        expect(c.headers['x-cg-pro-api-key']).toBe(env.cgKey);
      }
    }
    // Stablecoins spend no chart credits.
    expect(calls.some((c) => c.url.includes('EPjFWdd5AufLZhwuJDxSYb8bp9GvDzaY1HYvHk9cC1Rs/ohlcv'))).toBe(false);
  });

  it('calls Helius at most once a minute per wallet', async () => {
    const { fetcher, calls } = fakeFetch();
    let t = NOW;
    const c = clients(fetcher, () => t);
    await fetchPortfolio(c, WALLET, t);
    t += 30_000;
    await fetchPortfolio(c, WALLET, t);
    expect(calls.filter((x) => x.url.includes('/v1/wallet/'))).toHaveLength(1);
    t += 61_000;
    await fetchPortfolio(c, WALLET, t);
    expect(calls.filter((x) => x.url.includes('/v1/wallet/'))).toHaveLength(2);
  });

  it('upstream errors name the service only', async () => {
    const { fetcher } = fakeFetch({ '/v1/wallet/': 401 });
    const err = await fetchPortfolio(clients(fetcher), WALLET, NOW).catch((e) => e);
    expect(err).toBeInstanceOf(UpstreamError);
    expect(err.message).toBe('helius request failed (401)');
    expect(JSON.stringify({ m: err.message, s: err.stack })).not.toMatch(/SECRET|api\.helius|pro-api/);
  });

  it('price errors fail the request; metadata and FX errors do not', async () => {
    expect(await fetchPortfolio(clients(fakeFetch({ '/simple/token_price/': 500 }).fetcher), WALLET, NOW).catch((e) => e)).toBeInstanceOf(UpstreamError);
    const s = await fetchPortfolio(clients(fakeFetch({ '/tokens/multi/': 500, '/exchange_rates': 500 }).fetcher), WALLET, NOW);
    expect(s.fx.usdNgn).toBe(1540);
    expect(s.tokens.length).toBeGreaterThan(0);
  });

  it('empty wallet gives an empty snapshot', () => {
    const empty: HeliusBalances = { balances: [] };
    const s = buildSnapshot({ wallet: WALLET, helius: empty, prices: null, multi: null, infos: {}, series: {}, fx: null, now: NOW });
    expect(s).toMatchObject({ totalUsd: 0, tokens: [], sparkline: [], volatility14d: null, change24hPct: 0 });
  });

  it('caps at 20 holdings', () => {
    const balances = Array.from({ length: 30 }, (_, k) => ({ mint: `Mint${k}`.padEnd(43, '1'), balance: 1, usdValue: k + 1, pricePerToken: k + 1 }));
    expect(heldTokens({ balances })).toHaveLength(20);
  });

  it('priceAt steps and backfills', () => {
    const s: [number, number][] = [[10, 1], [20, 2], [30, 3]];
    expect([priceAt(s, 5), priceAt(s, 10), priceAt(s, 25), priceAt(s, 99)]).toEqual([1, 1, 2, 3]);
  });
});

describe('token', () => {
  it('builds detail with stats, risk fields and four charts', async () => {
    const { fetcher } = fakeFetch();
    const d = (await fetchTokenDetail(clients(fetcher), WSOL, NOW))!;
    expect(d.symbol).toBe('SOL');
    expect(d.charts['1H']).toHaveLength(13);
    expect(d.charts['1D']).toHaveLength(25);
    expect(d.charts['1W']).toHaveLength(29);
    expect(d.charts['1M']).toHaveLength(31);
    expect(d.liquidityUsd).toBeGreaterThan(0);
    expect(d.gtScore).toBeNull(); // no info fixture for SOL: 404 handled
  });

  it('maps authorities and holders', async () => {
    const { fetcher } = fakeFetch();
    const d = (await fetchTokenDetail(clients(fetcher), 'DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263', NOW))!;
    expect(d).toMatchObject({ mintRenounced: true, freezeRenounced: true, gtScore: 50, isHoneypot: false });
    expect(d.holders).toBeGreaterThan(1_000_000);
    expect(d.top10Pct).toBeCloseTo(40.34, 1);
  });

  it('unknown token is null', async () => {
    const { fetcher } = fakeFetch();
    expect(await fetchTokenDetail(clients(fetcher), 'Unknown1111111111111111111111111111111111111', NOW)).toBeNull();
  });

  it('resample picks evenly', () => {
    expect(resample([[0, 1], [10, 2], [20, 3]], 0, 20, 5)).toEqual([1, 1, 2, 2, 3]);
  });
});

describe('discover', () => {
  it('returns trending and new seeds, liquid and de-duplicated', async () => {
    const { fetcher } = fakeFetch();
    const seeds = await fetchSeeds(clients(fetcher));
    expect(seeds.length).toBeGreaterThan(0);
    expect(new Set(seeds.map((s) => s.mint)).size).toBe(seeds.length);
    for (const s of seeds) {
      expect(isAddress(s.mint)).toBe(true);
      expect(s.liquidityUsd!).toBeGreaterThanOrEqual(MIN_LIQUIDITY_USD[s.kind]);
      expect(['trending', 'new']).toContain(s.kind);
      // Spark ends at the current price and starts 24h back.
      if (s.spark.length) {
        expect(s.spark).toHaveLength(7);
        expect(s.spark.at(-1)).toBeCloseTo(s.priceUsd!, 6);
      }
    }
    expect(seeds.some((s) => s.spark.length === 7)).toBe(true);
  });

  it('adds GT Score from token info; missing info stays null', async () => {
    const { withInfo } = await import('../lib/discover.js');
    const seed = { mint: FAKE, symbol: 'X', name: 'X', pool: 'p', priceUsd: 1, change24h: 0, liquidityUsd: 1e5, volume24hUsd: 1, poolCreatedAt: null, kind: 'new' as const, gtScore: null, isHoneypot: false, spark: [] };
    const [a, b] = withInfo([seed, { ...seed, mint: WALLET }], { [FAKE]: fx('cg_info_fake') });
    expect(a.gtScore).toBe(22);
    expect(b.gtScore).toBeNull();
  });
});

describe('validation', () => {
  it('accepts base58 addresses only', () => {
    expect(isAddress(WALLET)).toBe(true);
    for (const bad of ['', '0xabc', 'short', 'O'.repeat(40), '../../etc', WALLET + '?x=1', undefined]) expect(isAddress(bad)).toBe(false);
  });
});

vi.setConfig({ testTimeout: 10_000 });

describe('contract', () => {
  // Writes the proxy's fixture output where the app's unit tests read it (PortfolioSnapshot / TokenDetail decode).
  it('emits app contract fixtures', async () => {
    const { fetcher } = fakeFetch();
    const c = clients(fetcher);
    const out = path.join(__dirname, '..', '..', 'app', 'src', 'test', 'resources');
    fs.mkdirSync(out, { recursive: true });
    fs.writeFileSync(path.join(out, 'proxy_portfolio.json'), JSON.stringify(await fetchPortfolio(c, WALLET, NOW), null, 1));
    fs.writeFileSync(path.join(out, 'proxy_discover.json'), JSON.stringify({ seeds: await fetchSeeds(c) }, null, 1));
    fs.writeFileSync(path.join(out, 'proxy_token.json'), JSON.stringify(await fetchTokenDetail(c, 'DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263', NOW), null, 1));
  });
});

describe('fake valuations', () => {
  it('drops a holding worth more than its token\'s total pool liquidity', () => {
    const s = buildSnapshot({
      wallet: WALLET,
      helius: fx('helius_fake_valuation'),
      prices: null,
      multi: fx('cg_multi_fake_valuation'),
      infos: {}, series: {}, fx: null, now: NOW,
    });
    expect(s.tokens.map((t) => t.symbol)).toEqual(['SOL']);
    expect(s.totalUsd).toBeCloseTo(550, 0); // not $216M
    expect(s.tokens[0].share).toBeCloseTo(1, 6);
  });

  it('keeps holdings when liquidity is unknown or large enough', () => {
    const multi = fx('cg_multi_fake_valuation');
    multi.data[1].attributes.total_reserve_in_usd = null; // unknown: keep
    const s = buildSnapshot({ wallet: WALLET, helius: fx('helius_fake_valuation'), prices: null, multi, infos: {}, series: {}, fx: null, now: NOW });
    expect(s.tokens.map((t) => t.symbol).sort()).toEqual(['OMNI', 'SOL']);
  });
});
