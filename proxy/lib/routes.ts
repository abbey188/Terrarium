import type { Clients } from './http.js';
import { isAddress, MIN, HOUR } from './http.js';
import { route, param } from './handler.js';
import { DistinctCap, LIMITS, RateLimiter } from './limits.js';
import { fetchPortfolio } from './portfolio.js';
import { fetchTokenDetail } from './token.js';
import { fetchSeeds } from './discover.js';
import { fetchHistory, parseHoldings } from './history.js';

export interface Deps {
  clients?: () => Clients;
  now?: () => number;
}

/** Builds the route handlers. api/*.ts export these with default deps; tests inject fakes. */
export function makeRoutes(deps: Deps = {}) {
  const now = deps.now ?? Date.now;
  const walletsPerIp = new DistinctCap(LIMITS.walletsPerIpPerHour, HOUR, now);
  const walletsGlobal = new DistinctCap(LIMITS.walletsPerInstancePerHour, HOUR, now);

  /** GET /api/portfolio?wallet=<address> -> PortfolioSnapshot. */
  const portfolio = route(
    { sMaxAge: 60, limiter: new RateLimiter(LIMITS.portfolioPerMin, MIN, now), clients: deps.clients },
    async (req, { clients, ip }) => {
      const wallet = param(req.query.wallet);
      if (!isAddress(wallet)) return { status: 400, body: { error: 'bad_wallet' } };
      if (!walletsPerIp.allow(ip, wallet)) return { status: 429, body: { error: 'wallet_limit' }, retryAfter: 3600 };
      if (!walletsGlobal.allow('all', wallet)) return { status: 429, body: { error: 'busy' }, retryAfter: 600 };
      return { status: 200, body: await fetchPortfolio(clients, wallet, now()) };
    },
  );

  /** GET /api/token/<mint> -> TokenDetail. */
  const token = route(
    { sMaxAge: 120, limiter: new RateLimiter(LIMITS.tokenPerMin, MIN, now), clients: deps.clients },
    async (req, { clients }) => {
      const mint = param(req.query.mint);
      if (!isAddress(mint)) return { status: 400, body: { error: 'bad_mint' } };
      const detail = await fetchTokenDetail(clients, mint, now());
      return detail ? { status: 200, body: detail } : { status: 404, body: { error: 'unknown_token' } };
    },
  );

  /** GET /api/discover -> { seeds: Seed[] }. */
  const discover = route(
    { sMaxAge: 120, limiter: new RateLimiter(LIMITS.discoverPerMin, MIN, now), clients: deps.clients },
    async (_req, { clients }) => ({ status: 200, body: { seeds: await fetchSeeds(clients) } }),
  );

  /**
   * GET /api/history?h=<mint>:<qty>,... -> PortfolioHistory. The app sends today's holdings (public
   * mints and amounts, no wallet), so no Helius call is made; at most 20 holdings.
   */
  const history = route(
    { sMaxAge: 300, limiter: new RateLimiter(LIMITS.historyPerMin, MIN, now), clients: deps.clients },
    async (req, { clients }) => {
      const holdings = parseHoldings(param(req.query.h));
      if (!holdings) return { status: 400, body: { error: 'bad_holdings' } };
      return { status: 200, body: await fetchHistory(clients, holdings, now()) };
    },
  );

  return { portfolio, token, discover, history };
}

/** One set per instance, shared by the api/ entry points. */
export const routes = makeRoutes();
