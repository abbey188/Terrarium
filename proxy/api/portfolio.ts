import { isAddress } from '../lib/http.js';
import { param, route } from '../lib/handler.js';
import { fetchPortfolio } from '../lib/portfolio.js';

/** GET /api/portfolio?wallet=<address> -> PortfolioSnapshot. Edge-cached 60 s per wallet. */
export default route(60, async (req, c) => {
  const wallet = param(req.query.wallet);
  if (!isAddress(wallet)) return { status: 400, body: { error: 'bad_wallet' } };
  return { status: 200, body: await fetchPortfolio(c, wallet) };
});
