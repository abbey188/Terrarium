# Proxy evidence

Three real responses from the deployed proxy, fetched on 2026-12-15 at 19:10:45 UTC. Each file
wraps the response with the time it was fetched (`fetchedAt`), the request, and a note on trimming.
No key or secret appears in them: the proxy keeps its keys server side and never returns them.

| File | Request | Trimmed |
|---|---|---|
| `discover.json` | `GET /api/discover` | first 2 seeds kept |
| `portfolio_example_wallet.json` | `GET /api/portfolio?wallet=86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY` | no |
| `history_sol.json` | `GET /api/history?h=So11111111111111111111111111111111111111112:1` | no |

Reproduce (no key needed; the proxy holds the keys):

```sh
curl -s https://proxy-two-delta-99.vercel.app/api/discover
curl -s "https://proxy-two-delta-99.vercel.app/api/portfolio?wallet=86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY"
curl -s "https://proxy-two-delta-99.vercel.app/api/history?h=So11111111111111111111111111111111111111112:1"
curl -s https://proxy-two-delta-99.vercel.app/api/health   # after the next proxy deploy
```

Prices move, so a new fetch returns different numbers with the same shape.
