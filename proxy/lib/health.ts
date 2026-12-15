/** Proxy version, reported by /api/health (bump with releases). */
export const VERSION = '1.0.0';

export interface Health {
  status: 'ok';
  version: string;
  time: string;
}

/** Liveness only: no upstream calls, no environment values, nothing secret. */
export function health(now = Date.now()): Health {
  return { status: 'ok', version: VERSION, time: new Date(now).toISOString() };
}
