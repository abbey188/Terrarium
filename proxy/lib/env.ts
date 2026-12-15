/** Settings come only from environment variables (proxy/.env locally, Vercel env in production). */
export interface Env {
  cgKey: string;
  cgBase: string;
  cgHeader: string;
  heliusKey: string;
}

export class ConfigError extends Error {
  constructor() {
    super('Proxy is not configured');
    this.name = 'ConfigError';
  }
}

export function readEnv(e: Record<string, string | undefined> = process.env): Env {
  const cgKey = (e.COINGECKO_API_KEY ?? '').trim();
  const heliusKey = (e.HELIUS_API_KEY ?? '').trim();
  if (!cgKey || !heliusKey) throw new ConfigError();
  return {
    cgKey,
    heliusKey,
    cgBase: (e.COINGECKO_BASE_URL || 'https://api.coingecko.com/api/v3').trim().replace(/\/+$/, ''),
    cgHeader: (e.COINGECKO_KEY_HEADER || 'x-cg-demo-api-key').trim(),
  };
}
