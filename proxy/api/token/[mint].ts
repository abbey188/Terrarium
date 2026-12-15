import { isAddress } from '../../lib/http.js';
import { param, route } from '../../lib/handler.js';
import { fetchTokenDetail } from '../../lib/token.js';

/** GET /api/token/<mint> -> TokenDetail (stats, risk fields, 1H/1D/1W/1M closes). */
export default route(300, async (req, c) => {
  const mint = param(req.query.mint);
  if (!isAddress(mint)) return { status: 400, body: { error: 'bad_mint' } };
  const detail = await fetchTokenDetail(c, mint);
  return detail ? { status: 200, body: detail } : { status: 404, body: { error: 'unknown_token' } };
});
