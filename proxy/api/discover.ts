import { route } from '../lib/handler.js';
import { fetchSeeds } from '../lib/discover.js';

/** GET /api/discover -> { seeds: Seed[] } from trending and new Solana pools. */
export default route(300, async (_req, c) => ({ status: 200, body: { seeds: await fetchSeeds(c) } }));
