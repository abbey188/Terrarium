# Terrarium

**Your portfolio, alive on your home screen.**

Terrarium is a native Android app for Solana Seeker that draws your wallet as a pixel-art garden in a glass dome. Each token is a plant whose bloom is the token's logo and whose stem height is its share of the wallet. A small creature and the weather react to how your portfolio moved, and a home-screen widget shows the same garden.

It is a **portfolio, not a wallet**: Terrarium never holds keys. Your Seeker wallet signs; Terrarium only reads.

Built for the Superteam Earn **Long Tail** hackathon, Seeker Mobile Apps track (CoinGecko API + Solana Mobile).

| Home | Token detail | Seeds | Widgets |
|---|---|---|---|
| ![Home](docs/screenshots/home.png) | ![Token](docs/screenshots/token.png) | ![Seeds](docs/screenshots/seeds.png) | ![Widgets](docs/screenshots/widgets.png) |

*Screenshots use the bundled sample data.*

**APK:** see the latest GitHub release of this repo (link added at submission).

## What it does

- **Home**: the dome garden, the creature, the hero value in USD or NGN, an allocation bar, "what moved" (each token's contribution = valueNow x c / (1 + c) for its move c, so the rows add up exactly to the 24h change) and a risky-token ("weed") card.
- **Widgets**: a 4x2 garden with a strip you tap to cycle through Value, Streak, 24h chart and New seed, plus a 2x2 garden. Widgets never fetch; they draw the last cached snapshot.
- **Tokens**: a list with filters and sparklines; token detail with a 1H/1D/1W/1M chart, market stats, a GT Score verdict and expandable risk signals.
- **Discover**: trending and new Solana pools as seeds, each with liquidity and its GT Score. Plant a seed to track it from the price you planted at.
- **Streak**: an optional daily check-in that is a **free signed message** (Mobile Wallet Adapter `signMessages`), never a transaction. You get streak freezes and a collection of rewards.
- **First run**: Welcome, Connect (or try sample data), Hatch, then name your creature. Names are stored on device per wallet.
- **Demo-safe**: bundled sample data, plus Demo controls (long-press the wordmark) to force weather, day or night, and each creature layer.

## How CoinGecko data drives the garden

All market data comes from the CoinGecko API through our proxy.

| What you see | Data | CoinGecko source |
|---|---|---|
| **Weather** | 24h portfolio change: Rainbow >= +8% or new 7-day high, Sunny +1..+8%, Partly cloudy -1..+1%, Drizzle -1..-5%, Storm <= -5% | `simple/token_price` (`include_24hr_change`) weighted by holdings |
| **Creature mood** | 24h and 7-day change: Ecstatic, Thriving, Relieved, Content, Shrug, Worried, Sad | 24h change as above; 7-day change from `coins/{id}/market_chart` (hourly) or onchain token OHLCV |
| **Creature health** | Share of the wallet in tokens with GT Score < 50, a honeypot flag or an active freeze authority: Glowing, Healthy, Queasy, Sick | `onchain/networks/solana/tokens/{address}/info` (`gt_score`, `is_honeypot`, `freeze_authority`, `mint_authority`, holders) |
| **Creature energy** | 14-day volatility of daily returns: Wired above 7%, Sleepy below 2.5% at night, otherwise Calm | the same hourly series, sampled daily |
| **Weeds** | GT Score < 50 or honeypot: a grey weed in the dome and a "risk signal, not advice" card | token info |
| **Plants and blooms** | Share of wallet, price, market cap, volume, liquidity | `onchain/.../tokens/multi/{addresses}` |
| **Seeds** | Trending and new pools, each seed's GT Score and price path | `onchain/networks/solana/trending_pools`, `.../new_pools`, token info |
| **Fed moment** | A balance rise that price movement does not explain (a deposit) | holdings from Helius, valued with CoinGecko prices |
| **Performance card** | Portfolio value over 1D / 1W / 1M at today's holdings ("Based on current holdings"); hidden when history covers under 95% of the wallet's value | `coins/{id}/market_chart` (1 day at 5-minute points, 30 days hourly) or onchain OHLCV, via `api/history` |
| **NGN** | USD to NGN | `exchange_rates` |

Holdings come from the Helius Wallet API (`/v1/wallet/{address}/balances`). Deposits never count as gains: the 24h change is computed on the same holdings.

Data provided by [CoinGecko](https://www.coingecko.com). GT Score verdicts are a **risk signal, not financial advice**.

## How Solana Mobile is used

- **Seeker Connect / Mobile Wallet Adapter** (from the official `kotlin-compose-minimal` template): connect, restore, disconnect, and `signMessages` for the daily check-in. The chain is `solana:mainnet`.
- The app reads only public balances for the connected address. It never sees or stores a private key, and no transaction is ever created.

## Architecture

```
Seeker wallet (MWA)            Android app (Kotlin, Compose, Glance)              Proxy (Vercel functions, TypeScript)
  sign messages  <-----------  wallet/   Seeker Connect                            api/portfolio?wallet=
                               data/     PortfolioSnapshot, proxy client,  ---->    api/token/[mint]        ---> Helius Wallet API
                                         cache (live -> cached -> sample)           api/discover            ---> CoinGecko API
                                                                                    api/history?h=mint:qty
                               domain/   weather, creature, what moved,             keys only in env vars
                                         streak, risk signals, deposits (pure)      rate limits + edge cache
                               ui/       screens, theme, pixel garden canvas
                               widget/   Glance widgets drawn from the cache,
                                         WorkManager refresh every 15 min
```

- **One contract**: everything renders from a `PortfolioSnapshot` (wallet, total, 24h and 7d change, volatility, FX, per-token holdings with GT Score and risk flags, sparkline, events, `asOf`, `source`). The proxy returns it, the app caches it, and the widget draws the cached copy.
- **Fallbacks**: live from the proxy, then the last cached snapshot for that wallet ("Cached HH:mm"), then bundled sample data. The source is always shown as a chip.
- **Pixel art**: the creature and garden are layer tables of rectangles drawn through one `PixelSink`. The same tables draw the Compose canvas, the widget bitmaps and the launcher icon. Animation runs at 12 fps on one frame clock, pauses when the app is not resumed, and shows a static pose when the system's reduce-motion setting is on.
- **Accessibility**: TalkBack reads the creature's name, mood and health with the reason for each. Each plant, the pond and the weed can be focused and activated.

## Run it

### Requirements
Android Studio (JDK 21 bundled), Android SDK 37, an emulator or a Seeker / Android 8+ device. For the proxy: Node 20+ and the Vercel CLI.

### App
```bash
# Windows: gradlew.bat; macOS/Linux: ./gradlew
./gradlew assembleDebug            # debug build, talks to the deployed proxy
./gradlew testDebugUnitTest        # unit tests (domain rules, contracts)
```
Without a wallet the app runs on sample data, so you need no keys to try it.

All builds use the deployed proxy (`https://proxy-two-delta-99.vercel.app`) by default. To use your own, put either override in `local.properties` (gitignored):
```properties
terrarium.proxyBaseUrl=https://your-proxy.vercel.app      # optional, release builds
terrarium.proxyBaseUrl.debug=http://10.0.2.2:3000          # optional, debug builds against `vercel dev`
```

**Release signing**: create `keystore.properties` at the repo root (gitignored, never commit it) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew assembleRelease`. The APK is at `app/build/outputs/apk/release/app-release.apk`. Without that file the release build is signed with the debug key and Gradle prints a warning.

### Proxy
```bash
cd proxy
cp .env.example .env              # fill in your own keys; .env is gitignored
npm install
npm test                          # fixture-based tests
vercel dev --listen 3000          # local proxy
```
`.env` takes `COINGECKO_API_KEY`, `HELIUS_API_KEY`, `COINGECKO_BASE_URL` and `COINGECKO_KEY_HEADER`. A Pro key uses `https://pro-api.coingecko.com/api/v3` with `x-cg-pro-api-key`; a Demo key uses `https://api.coingecko.com/api/v3` with `x-cg-demo-api-key`. In production, set the same four as Vercel environment variables.

## Security

- **No API key is in the app, the repo, screenshots or the video.** The app talks only to our proxy. The proxy reads keys from environment variables, sends them only as request headers, and returns errors that name the failing service but never a URL or a key.
- The proxy rate-limits per IP, caps how many different wallets one IP can look up, and caches responses at the edge, which makes it hard to burn through API credits. These limits apply per running instance; a Vercel Firewall rule adds a platform-wide backstop.
- The app holds no private keys. The check-in is a free signed message, never a transaction.
- `.env`, `keystore.properties`, `*.jks`, `*.keystore` and `local.properties` are gitignored.

---

Data provided by [CoinGecko](https://www.coingecko.com).
