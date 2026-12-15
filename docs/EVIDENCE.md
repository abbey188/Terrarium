# Evidence

Every claim in the README, mapped to the code that does it. Line ranges were checked against this
commit with a script (each pattern must be found in the file inside the range).

| Claim | File | Lines |
|---|---|---|
| Seeker Connect: connect over Mobile Wallet Adapter, solana:mainnet | [`app/src/main/java/com/tobirama/terrarium/wallet/WalletViewModel.kt`](../app/src/main/java/com/tobirama/terrarium/wallet/WalletViewModel.kt#L45-L68) | 45-68 |
| Signed check-in is a free message (signMessages), not a transaction | [`app/src/main/java/com/tobirama/terrarium/wallet/WalletViewModel.kt`](../app/src/main/java/com/tobirama/terrarium/wallet/WalletViewModel.kt#L75-L84) | 75-84 |
| Disconnect | [`app/src/main/java/com/tobirama/terrarium/wallet/WalletViewModel.kt`](../app/src/main/java/com/tobirama/terrarium/wallet/WalletViewModel.kt#L103-L103) | 103-103 |
| Check-in message and streak recorded after the wallet signs | [`app/src/main/java/com/tobirama/terrarium/ui/streak/StreakViewModel.kt`](../app/src/main/java/com/tobirama/terrarium/ui/streak/StreakViewModel.kt#L51-L61) | 51-61 |
| Helius wallet balances (proxy only) | [`proxy/lib/portfolio.ts`](../proxy/lib/portfolio.ts#L195-L195) | 195-195 |
| Helius base URL and key header, server side | [`proxy/lib/http.ts`](../proxy/lib/http.ts#L74-L74) | 74-74 |
| CoinGecko key header from env, server side | [`proxy/lib/http.ts`](../proxy/lib/http.ts#L72-L72) | 72-72 |
| CoinGecko: simple/token_price, tokens/multi, exchange_rates | [`proxy/lib/portfolio.ts`](../proxy/lib/portfolio.ts#L203-L206) | 203-206 |
| CoinGecko: token info (GT Score, risk), market_chart, ohlcv for the portfolio | [`proxy/lib/portfolio.ts`](../proxy/lib/portfolio.ts#L213-L218) | 213-218 |
| CoinGecko: history for the Performance card | [`proxy/lib/history.ts`](../proxy/lib/history.ts#L77-L94) | 77-94 |
| CoinGecko: token detail | [`proxy/lib/token.ts`](../proxy/lib/token.ts#L65-L82) | 65-82 |
| CoinGecko: Discover trending and new pools, token info | [`proxy/lib/discover.ts`](../proxy/lib/discover.ts#L73-L79) | 73-79 |
| Proxy reads keys only from environment variables | [`proxy/lib/env.ts`](../proxy/lib/env.ts#L1-L16) | 1-16 |
| Proxy routes and rate limits | [`proxy/lib/routes.ts`](../proxy/lib/routes.ts#L21-L51) | 21-51 |
| Proxy /api/health (no secrets) | [`proxy/api/health.ts`](../proxy/api/health.ts#L4-L7) | 4-7 |
| App talks only to the proxy (base URL) | [`app/build.gradle.kts`](../app/build.gradle.kts#L13-L63) | 13-63 |
| App proxy client: portfolio, token, discover, history | [`app/src/main/java/com/tobirama/terrarium/data/ProxyClient.kt`](../app/src/main/java/com/tobirama/terrarium/data/ProxyClient.kt#L36-L46) | 36-46 |
| Live, then cached; sample only in sample mode | [`app/src/main/java/com/tobirama/terrarium/data/PortfolioRepository.kt`](../app/src/main/java/com/tobirama/terrarium/data/PortfolioRepository.kt#L25-L37) | 25-37 |
| A real wallet never gets sample data in its place | [`app/src/main/java/com/tobirama/terrarium/ui/home/HomeViewModel.kt`](../app/src/main/java/com/tobirama/terrarium/ui/home/HomeViewModel.kt#L258-L262) | 258-262 |
| Discover never uses sample data (live, else last real list, else error) | [`app/src/main/java/com/tobirama/terrarium/data/Discover.kt`](../app/src/main/java/com/tobirama/terrarium/data/Discover.kt#L43-L52) | 43-52 |
| Seeds: a free per-wallet watch list (plant, remove, quotes, key) | [`app/src/main/java/com/tobirama/terrarium/data/Discover.kt`](../app/src/main/java/com/tobirama/terrarium/data/Discover.kt#L125-L139) | 125-139 |
| Seeds stored on device per wallet | [`app/src/main/java/com/tobirama/terrarium/data/Discover.kt`](../app/src/main/java/com/tobirama/terrarium/data/Discover.kt#L143-L156) | 143-156 |
| Seeds: live price and 24h change refresh | [`app/src/main/java/com/tobirama/terrarium/ui/discover/DiscoverViewModel.kt`](../app/src/main/java/com/tobirama/terrarium/ui/discover/DiscoverViewModel.kt#L85-L96) | 85-96 |
| Seeds section in Tokens (price, 24h change, Remove) | [`app/src/main/java/com/tobirama/terrarium/ui/tokens/TokensScreen.kt`](../app/src/main/java/com/tobirama/terrarium/ui/tokens/TokensScreen.kt#L350-L383) | 350-383 |
| Seed sprouts in the garden | [`app/src/main/java/com/tobirama/terrarium/ui/garden/GardenScene.kt`](../app/src/main/java/com/tobirama/terrarium/ui/garden/GardenScene.kt#L383-L391) | 383-391 |
| WorkManager refresh every 15 minutes | [`app/src/main/java/com/tobirama/terrarium/widget/RefreshWorker.kt`](../app/src/main/java/com/tobirama/terrarium/widget/RefreshWorker.kt#L20-L45) | 20-45 |
| Widgets (Glance) draw the cached snapshot, never fetch | [`app/src/main/java/com/tobirama/terrarium/widget/TerrariumWidgets.kt`](../app/src/main/java/com/tobirama/terrarium/widget/TerrariumWidgets.kt#L27-L78) | 27-78 |
| Weather from the 24h change | [`app/src/main/java/com/tobirama/terrarium/domain/Weather.kt`](../app/src/main/java/com/tobirama/terrarium/domain/Weather.kt#L7-L11) | 7-11 |
| Creature mood, health, energy from the snapshot | [`app/src/main/java/com/tobirama/terrarium/domain/CreatureState.kt`](../app/src/main/java/com/tobirama/terrarium/domain/CreatureState.kt#L95-L95) | 95-95 |
| Creature colour from the wallet address | [`app/src/main/java/com/tobirama/terrarium/ui/creature/CreaturePalette.kt`](../app/src/main/java/com/tobirama/terrarium/ui/creature/CreaturePalette.kt#L10-L27) | 10-27 |
| Streak value never shown before it loads | [`app/src/main/java/com/tobirama/terrarium/domain/Streak.kt`](../app/src/main/java/com/tobirama/terrarium/domain/Streak.kt#L94-L94) | 94-94 |
| CoinGecko attribution component | [`app/src/main/java/com/tobirama/terrarium/ui/components/Components.kt`](../app/src/main/java/com/tobirama/terrarium/ui/components/Components.kt#L146-L146) | 146-146 |
| Secrets stay out of git | [`.gitignore`](../.gitignore#L3-L20) | 3-20 |
| CI runs proxy and app tests with no secrets | [`.github/workflows/ci.yml`](../.github/workflows/ci.yml#L24-L36) | 24-36 |

Also:

- Real proxy responses: [`docs/evidence/`](evidence/).
- Tests: `app/src/test/` (seeds, Discover fallback, streak display, nav visibility, stale data, creature palette and walk, weather and creature rules) and `proxy/test/` (routes, limits, history, health).
