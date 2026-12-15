# Terrarium

Your Solana portfolio as a pixel-art garden, alive on your home screen.

![Terrarium banner](docs/assets/Terrarium-banner-1200x600.png)

[![CI](https://github.com/abbey188/Terrarium/actions/workflows/ci.yml/badge.svg)](https://github.com/abbey188/Terrarium/actions/workflows/ci.yml)

Terrarium is a portfolio, not a wallet: it reads public balances and never holds keys. Each token is a plant, its share of the wallet sets the stem height, the weather follows the 24h change, and a small creature's mood, health and energy follow the numbers. Two home-screen widgets show the same garden.

## For judges: 60-second path

1. Install the APK from the latest release: https://github.com/abbey188/Terrarium/releases/latest
2. Open Terrarium. On the Connect screen, tap **Look at any wallet** and paste
   `86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY` for live data. (If you connect an empty wallet first, Home offers **See a live example wallet**, which opens the same address.)
3. Look around: Home (garden, value, performance, top movers, allocation, GT Score check), Tokens, Discover (plant a seed to watch a token), and the widgets in Settings. The Look at any wallet sheet also has a short "Try an example" list of public wallets.
4. Connect the Fake Wallet (or a Seeker wallet) with **Connect with Seeker**, then sign a check-in on the Streak tab. It is a free signed message, not a transaction.

## What is real and what is sample

| Data | Source |
|---|---|
| Balances of a connected or viewed wallet | Helius Wallet API, through our proxy |
| Prices, 24h change, charts, GT Score and risk signals, FX | CoinGecko API, through our proxy |
| Discover (trending and new pools) | CoinGecko API, through our proxy. Never sample data: if a fetch fails, the last real list fetched on the device is shown with its time, or "Couldn't load Discover. Retry". |
| Sample data | Only when the user picks **Try sample data**, or on first launch with nothing connected. It is always labelled "Sample data" and is never used silently in place of a real wallet. |
| Seeds, streak, creature name | Stored on the device, per wallet |

## How CoinGecko API is used

Every call goes through the proxy (`proxy/lib/*.ts`); the app never calls CoinGecko directly and holds no key.

| Feature | Endpoint | File |
|---|---|---|
| Prices and 24h change for held tokens | `GET /simple/token_price/solana?contract_addresses=…&vs_currencies=usd&include_24hr_change=true` | `proxy/lib/portfolio.ts` |
| Token names and CoinGecko coin ids | `GET /onchain/networks/solana/tokens/multi/{addresses}` | `proxy/lib/portfolio.ts`, `proxy/lib/history.ts`, `proxy/lib/token.ts` |
| USD to NGN exchange rate | `GET /exchange_rates` | `proxy/lib/portfolio.ts` |
| GT Score, honeypot, freeze and mint authority, holders (risk signals, creature health) | `GET /onchain/networks/solana/tokens/{address}/info` | `proxy/lib/portfolio.ts`, `proxy/lib/token.ts`, `proxy/lib/discover.ts` |
| Price history for charts, performance and 14-day volatility (tokens with a coin id) | `GET /coins/{id}/market_chart?vs_currency=usd&days=…` | `proxy/lib/portfolio.ts`, `proxy/lib/history.ts`, `proxy/lib/token.ts` |
| Price history for tokens without a coin id | `GET /onchain/networks/solana/tokens/{address}/ohlcv/{hour\|minute}` | `proxy/lib/portfolio.ts`, `proxy/lib/history.ts`, `proxy/lib/token.ts` |
| Discover: trending pools | `GET /onchain/networks/solana/trending_pools?duration=24h` | `proxy/lib/discover.ts` |
| Discover: new pools | `GET /onchain/networks/solana/new_pools` | `proxy/lib/discover.ts` |

Wallet balances come from Helius (`GET https://api.helius.xyz/v1/wallet/{wallet}/balances`, `proxy/lib/portfolio.ts`). Real responses are saved in [`docs/evidence/`](docs/evidence/).

## How Solana Mobile is used

- **Connect** uses Seeker Connect (`com.solanamobile:seeker-connect`) with Mobile Wallet Adapter, on `solana:mainnet` (`app/src/main/java/com/tobirama/terrarium/wallet/WalletViewModel.kt`).
- **Daily check-in** is a signed message through `signMessages`: free, and not a transaction. Nothing is sent or spent.
- **No keys in the app.** The wallet signs; Terrarium only reads the public address. View-only mode ("Look at any wallet") reads any public address and signs nothing.

## Architecture

```
Android app (Kotlin, Compose, Glance)                   Proxy (Vercel functions, TypeScript)
  wallet/   Seeker Connect + MWA (connect, sign)          api/portfolio?wallet=   -> Helius + CoinGecko
  data/     proxy client, on-device caches        --->    api/token/[mint]        -> CoinGecko
  domain/   weather, creature, what moved, streak         api/discover            -> CoinGecko
  ui/       screens, pixel garden canvas                  api/history?h=mint:qty  -> CoinGecko
  widget/   Glance widgets draw the cached snapshot       api/health
            WorkManager refresh every 15 minutes          keys only in env vars, rate limits, edge cache
```

Everything renders from one `PortfolioSnapshot`. The widget never fetches: a WorkManager job refreshes the cache every 15 minutes and redraws the widgets from it.

## Setup

Requirements: Android Studio (JDK 21), Android SDK 37, an emulator or an Android 8+ device; Node 20+ for the proxy.

**App**

```bash
# Windows: gradlew.bat; macOS/Linux: ./gradlew
./gradlew assembleDebug        # debug build, uses the deployed proxy
./gradlew testDebugUnitTest    # app unit tests
./gradlew assembleRelease      # release build
```

Release signing reads `keystore.properties` at the repo root (gitignored) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. Without it, the release build is signed with the debug key. To point the app at your own proxy, set `terrarium.proxyBaseUrl` (release) or `terrarium.proxyBaseUrl.debug` (debug) in `local.properties`.

**Proxy**

```bash
cd proxy
cp .env.example .env    # fill in your own keys; .env is gitignored
npm install
npm test                # fixture-based tests, no keys needed
npm run typecheck
npx vercel dev --listen 3000
```

`proxy/.env.example` lists the four settings: `COINGECKO_API_KEY`, `HELIUS_API_KEY`, `COINGECKO_BASE_URL` and `COINGECKO_KEY_HEADER`. In production, set them as Vercel environment variables. CI (`.github/workflows/ci.yml`) runs the proxy tests and the app unit tests with no secrets.

## Screenshots

From the release build with live data, viewing public example wallets (no private address, no keys). Token logos are CoinGecko images turned into 16x16 pixel art on the device.

| Home, night (86xC…MY) | Home, day (86xC…MY) | A riskier wallet in a dip (7xKX…sU) |
|---|---|---|
| ![Home at night](docs/screenshots/home_night.png) | ![Home by day](docs/screenshots/home_day.png) | ![Riskier wallet](docs/screenshots/home_riskier.png) |

| Tokens | Discover | Streak (Streak and Best tiles) | Widgets |
|---|---|---|---|
| ![Tokens](docs/screenshots/tokens.png) | ![Discover](docs/screenshots/discover.png) | ![Streak](docs/screenshots/streak.png) | ![Widgets on the home screen](docs/screenshots/widgets.png) |

## Built during the hackathon

Started on 14 Dec 2026 from the official Solana Mobile `kotlin-compose-minimal` template (`npx solana-mobile@latest create`), and built with Claude Code. Every claim in this README is mapped to code in [`docs/EVIDENCE.md`](docs/EVIDENCE.md).

## Security

- No API key is in the app, the repo, screenshots or the video. Keys live only in the proxy's environment.
- The app holds no private keys. The check-in is a free signed message, never a transaction.
- `.env`, `keystore.properties`, `*.jks`, `*.keystore` and `local.properties` are gitignored.

---

Data provided by [CoinGecko](https://www.coingecko.com). GT Score and risk signals are not financial advice.

MIT licensed. See [LICENSE](LICENSE).
