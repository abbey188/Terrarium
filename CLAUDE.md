# Terrarium: build brief for Claude Code

Native Android app (Kotlin, Jetpack Compose, Glance) for the Superteam Earn **Long Tail** hackathon, Seeker Mobile Apps track (CoinGecko API + Solana Mobile).
**Hard deadline: Dec 15 2026 23:59 UTC (Dec 16 00:59 Lagos).** Aim to submit by 20:00 Lagos on Dec 15. Owner: Tobi (Lagos, UTC+1). Be fast, build the must-list first, and never leave the app in a non-building state.

## What it is
A **portfolio, not a wallet**: it holds no keys. The wallet signs; the app reads. The portfolio is drawn as a pixel-art glass-dome garden: each token is a plant, the token logo is the bloom, stem height is the token's share of the wallet. A small creature's mood and the weather follow the 24h portfolio change. A home-screen widget shows the same scene. One line: "Terrarium, your portfolio, alive on your home screen."
Design source of truth: `docs/DESIGN-SPEC.md` (tokens, components, sample data) and `docs/design/*.dc.html` (7 screen boards: Main, Moved, Widgets, Tokens, Token, Discover, Streak; open as text, they hold the exact layout, colours and pixel-art SVG). Match them.

## Repo state (verified)
- Template: `kotlin-compose-minimal` from solana-mobile (Seeker Connect). Do NOT restart from another template; the track requires an official one and a reskin-only entry is disqualified, so we add real features.
- `namespace`/`applicationId` is `com.terrarium`. **Task 0: rename to `com.tobirama.terrarium`** (namespace, applicationId, folders, manifest, tests) before any other work. The package name is permanent on the dApp Store.
- Stack pinned by the template: AGP 9.3.2, Kotlin 2.4.10, compileSdk/targetSdk 37, minSdk 26, JDK 21, Compose BOM 2026.08.00, `seeker-connect` 0.2.0. **Do not upgrade any of them.** Add libraries only as needed (kotlinx-serialization, OkHttp or Ktor, Glance, WorkManager, DataStore).
- `MainViewModel` already does connect, restore, signMessages, disconnect through `SeekerConnect`. Keep that flow. It is set to `chain = "solana:devnet"` and a placeholder `DappIdentity` URL (`https://yourdapp.com`): set the chain to mainnet for real reads and put a real URL (the GitHub repo or a simple page).
- Verified on the Pixel 8 API 35 emulator: Connect with Seeker works with the Mock MWA Wallet, and **Sign message works** (needs a screen lock plus simulated fingerprint on the emulator).
- `.claude/skills/solana-dev` and `.agents/skills/solana-dev` came with the template; use them for Solana questions.
- Builds: run from Android Studio or `gradlew.bat` on Windows. Do not run Gradle from WSL against `/mnt/c` (very slow).

## Security rules (a leaked key disqualifies the entry)
1. **No API key, token or server secret in the APK, the repo, screenshots or the video.** Keys live only in `proxy/.env` (gitignored). The app talks to our proxy, never to CoinGecko or Helius directly.
2. `.env`, `*.jks`, `*.keystore`, `local.properties` stay gitignored. Commit `proxy/.env.example` with empty values.
3. The app never holds private keys. The check-in is a **free signed message** (`signMessages`), not a transaction.
4. Never show a plain-text key anywhere in the demo.
5. Do not run `git push`; the owner pushes. Local commits at each milestone are fine. Only run git inside this folder.
6. The weed alert is a **risk signal, not financial advice**; say so in the UI where it appears.
7. "Data provided by CoinGecko" with a link to coingecko.com must be visible in the app.

## Architecture
- **PortfolioSnapshot** is the single contract (serialisable): wallet address, total USD, 24h change % and USD, `fx` (USD to NGN), per-token {mint, symbol, share, price, change24h, valueUsd, gtScore, risky}, sparkline points, `asOf`, `source` (live | cached | sample).
- Everything (screens, widget, mood and weather) renders from a snapshot. **The widget never fetches; it renders the last cached snapshot** (DataStore JSON). A WorkManager job (15 min minimum) fetches from the proxy and updates the cache, then updates the widgets.
- Packages under `com.tobirama.terrarium`: `data` (proxy client, snapshot cache, sample data), `domain` (weather, mood, what-moved, streak), `ui` (screens, theme, components, garden canvas), `widget` (Glance), `wallet` (existing Seeker Connect code).
- **Demo-safe mode is first-class:** a bundled `sample_snapshot.json` (numbers in the design spec) plus a "Demo controls" sheet (force weather state, day/night, replay) so the video and screenshots never depend on live data. Real mode reads the connected or pasted address through the proxy and falls back to cached, then to sample, if the proxy fails. Always show the `source` as a small chip.

### Weather rules (24h portfolio change)
| State | Change | Caption | Sky (day) |
|---|---|---|---|
| Rainbow | >= +8% or new 7-day high | New high | #7FD0F5 to #F6E3F0 (aurora at night) |
| Sunny | +1% to +8% | Steady | #6EC6FF to #BFE9FF |
| Partly cloudy | -1% to +1% | Mixed | #8FB8D8 to #D6E6F2 |
| Drizzle | -1% to -5% | Soft dip | #7A8FA3 to #A9B7C2 |
| Storm | <= -5% | Sharp drop | #2E3550 to #55607A, lightning #FFF3A0 |
Mood chips: Thriving/Steady, Cautious, Rattled, Glowing. Time of day follows the phone clock, with a sun/moon toggle in Demo controls.

### First run and naming (UX flow)
Flow: Welcome (one line, the dome with an unhatched seed) -> Connect (Seeker Connect, with a quiet "Try sample data" option for no wallet and for demos) -> Hatch (the seed hatches in the dome, about 3 seconds, skippable) -> Name it (text field, 1 to 12 chars, trimmed, a suggested name pre-filled that the user can edit or reroll, Skip allowed and falls back to the suggestion) -> Home.
- The name is stored on device only (DataStore), keyed by wallet address (sample mode has its own key). It never goes to the proxy and never needs a signature. A different wallet means a new hatch and a new name; reconnecting the same wallet restores the name and skips onboarding.
- Rename later from Settings. Use the name everywhere: Home greeting, the "why" sheet ("Mochi is queasy: ..."), the widget one-liner, TalkBack labels.
- Also design and build these states: loading (skeleton dome), offline (cached badge, last updated time), empty wallet (a creature with no plants and one line), error (retry), connect failed or cancelled (back to Welcome with the sample option).
- Design boards for the flow (Welcome, Hatch, Name, States) are still to be added to `docs/design/`. Until they land, follow this text and the existing visual language.

### The creature (character system)
The creature is one pixel sprite built from stacked layers, so states combine instead of being a fixed list. Design source: `docs/design/Creature.dc.html` (interactive mixer) and `docs/design/CreatureSheet.dc.html` (all 18 looks, each with its trigger and data field). Match the layer parts and animation timings there.
- **Mood** (24h and 7d, holdings held constant): Ecstatic (24h >= +8% or new 7d high), Thriving (+1..+8% and 7d >= 0), Relieved (24h >= +1% but 7d < -3%, bandage), Content (|24h| < 1%), Shrug (24h -1..-5% but 7d > +3%), Worried (24h -1..-5%), Sad (24h <= -5%, tears and a personal rain cloud, ears droop).
- **Health** (risk share = % of wallet value in tokens with GT Score < 50, honeypot or freeze authority): Glowing (every holding of 1% or more of the wallet has GT >= 80, gold aura; dust under 1% is ignored for Glowing but still counts as risk), Healthy, Queasy (0 to 15%, green cheeks and germs), Sick (>= 15%: green tint, thermometer, droopy ears, wobble).
- **Energy** (14-day volatility of daily returns, value-weighted, in percent): Sleepy (night and volatility below 2.5%), Calm (otherwise), Wired (volatility above 7%: wide eyes, jitter, coffee). Fixed thresholds, because one wallet has nothing to rank against; plain SOL (about 5-6%) is Calm.
- **Moments** (one-shots, about 3 seconds, then back to the resting state): Cheer (new 7d high), Fed (deposit detected from a Helius balance change that price does not explain; the creature eats a seed), Sneeze (a GT < 50 token appears), Curious (a trending or new pool is planted as a seed).
- **Priority when layers collide:** Moment, then Sick, then Sleepy or Wired, then Mood. Accessories that do not conflict still show (Sad plus Queasy keeps the cloud and the green cheeks).
- Draw it with `drawRect` on a Compose `Canvas` from a layer table (each layer = list of rects + visibility rule), never from bitmaps. Same layer table renders the widget bitmap. Animation is stepped (chunky), 12-15 fps, tied to one frame clock; respect reduce-motion by showing the static pose.
- Signals live in `domain/CreatureState.kt`: `fun creatureOf(snapshot: PortfolioSnapshot, now: Instant): CreatureState(mood, health, energy, moment?)`. Pure function, unit tested against the thresholds above. The Demo controls sheet can override each layer.

### What moved
Contribution per token = valueNow x c / (1 + c), where c is its move over the period (e.g. $471.39 x 7.5 / 107.5 = +$32.89, 2.73 pts of yesterday's total), so the rows add up exactly to the wallet's change. Separate market moves from deposits and withdrawals so a deposit is never shown as a gain. The creature speaks the top mover in one line.

## Data plan (verify each endpoint before relying on it)
- Proxy: small hosted service (Vercel function or Cloudflare Worker), caches 60s. Routes: `GET /portfolio?wallet=`, `GET /token/{mint}`, `GET /discover`. Provide `proxy/.env.example` with `COINGECKO_API_KEY=` and `HELIUS_API_KEY=`.
- **CoinGecko base URL and header depend on the key type, so check which one he has:** paid keys use `https://pro-api.coingecko.com/api/v3` with header `x-cg-pro-api-key`; a free Demo key uses `https://api.coingecko.com/api/v3` with `x-cg-demo-api-key`. The proxy reads `COINGECKO_BASE_URL` and `COINGECKO_KEY_HEADER` from `.env` so it works with either. Demo is 10,000 credits per month and 100 calls per minute (about 1 credit per call), so cache hard and keep the demo on sample data.
- Verified in the docs (Dec 2026): `GET /onchain/networks/{network}/tokens/{address}/info` returns `gt_score`, `gt_score_details` (pool, transaction, creation, info, holders), `gt_verified`, `holders` (count, `distribution_percentage` top_10 and so on), `mint_authority`, `freeze_authority`, `is_honeypot`, `developer_holding_percentage`. `GET /onchain/networks/{network}/pools/{pool}/ohlcv/{day|hour|minute}` takes `aggregate`, `limit` (max 1000), `before_timestamp`, `currency`, and returns `[timestamp, open, high, low, close, volume]`. `GET /onchain/networks/{network}/trending_pools` takes `duration` (5m, 1h, 6h, 24h) and returns `price_change_percentage` by h1/h6/h24. Network id for Solana is `solana`.
- **Not yet verified, test first:** the multi-token endpoint (expected `/onchain/networks/solana/tokens/multi/{addresses}`, up to 30 addresses) and `new_pools`. If multi is missing, use `/simple/token_price/solana?contract_addresses=...&include_24hr_change=true`. Pool address for each token comes from the token's top pool.
- Helius balances (verified): `GET https://api.helius.xyz/v1/wallet/{wallet}/balances`, auth header `X-Api-Key`, returns `balances[]` with `mint`, `symbol`, `balance`, `decimals`, `pricePerToken`, `usdValue`, `logoUri`, plus `pagination`. **Each call costs 100 credits**, so cache a wallet for at least 60 seconds and never call it from a widget refresh more than every 15 minutes. It gives prices but no 24h change, so CoinGecko supplies the change and risk data. Proxy only.
- **Chain:** the template is on `solana:devnet`. Switch Seeker Connect to mainnet for real wallets. Devnet accounts hold no real tokens and CoinGecko has no devnet data, so the Fake Wallet (a random keypair) always shows an empty portfolio. That is why sample mode exists. Message signing is chain-independent, so the check-in works either way.
- **Credits per refresh** (N held tokens): 1 prices call, plus N daily-candle calls (cache 6h), plus N token-info calls (cache 24h), plus 1 Helius call. Cap at the 20 largest holdings.
- GT Score under 50 is a "weed"; 80+ is healthy. FX: USD to NGN from the proxy (sample 1,540).

## Build order (cut from the bottom, never from the top)
**Must (target 8h):** Task 0 rename; theme, fonts (Pixelify Sans, Doto, Inter in `res/font`) and tokens; PortfolioSnapshot plus sample data; **Home** (dome with token-bloom plants, weather, mood, hero value, USD/NGN, allocation bar); **widget** (hero 4x2 with tap-to-cycle strip Value, Streak, 24h chart, New seed, plus 2x2); **Tokens list and Token detail** (chart, GT Score verdict, risk signals); proxy with live data; wallet connect with sample-wallet fallback.
**If time:** What moved (with What-if slider), Discover with Seeds, Streak with the signed check-in and the collection grid.
**Stretch:** Replay scrub, tap-the-creature, widget tap-burst animation, share card, read-only "paste an address".
Animation: one `withFrameNanos` loop at 12-15 fps, 30-60 particles, stops when the app is not resumed, respects reduce-motion. Widgets are static images: draw the scene into an `android.graphics.Bitmap` with `Canvas.drawRect`, pre-scaled by an integer factor and sized to the widget in dp (RemoteViews memory cap is about 6 x screen w x h bytes), bake day/night into the bitmap, and cycle panels by writing an index to Glance state on tap. Auto-flip is unverified, so use tap-to-cycle.

## Submission checklist (do last, but reserve the final 4 hours)
- Public repo, official template history kept, `.env.example`, README with: setup steps, "How CoinGecko API is used", "How Solana Mobile is used", 2-4 screenshots or GIFs, and the APK link.
- Release-signed APK (generate a keystore locally, never commit it), 512x512 icon, 1200x600 banner, 4-8 screenshots for the dApp Store.
- Demo video at most 3 minutes showing the wallet flow, with the widget on a real home screen.
- Check on a physical device if one is available; the widget must be tested on real hardware or at least the emulator launcher.
- Open items: confirm the key tier, check "Terrarium" for a dApp Store name clash, SKR / Genesis Token bonus reads if time allows.

## How to work
Read this file and `docs/DESIGN-SPEC.md` first. Do Task 0, confirm the app still builds and connects, then follow the build order. After each screen, build and run on the emulator and compare against its board in `docs/design`. Keep commits small. Report anything blocked in one line instead of working around the security rules.
