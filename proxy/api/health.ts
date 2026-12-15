import type { VercelRequest, VercelResponse } from '@vercel/node';
import { health } from '../lib/health.js';

/** GET /api/health -> { status, version, time }. Never touches keys or upstream APIs. */
export default function handler(_req: VercelRequest, res: VercelResponse) {
  res.setHeader('Cache-Control', 'no-store');
  res.status(200).json(health());
}
