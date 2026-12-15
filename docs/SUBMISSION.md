# Submission checklist (manual steps)

Deadline: **Dec 15 2026, 23:59 UTC** (Dec 16 00:59 Lagos). Aim: 20:00 Lagos.

Done in the repo: app (Home, Tokens, Token detail, Discover, Streak, Widgets, onboarding, states, TalkBack), widgets (4x2 and 2x2, WorkManager refresh), proxy with tests, README, adaptive icon, release signing config, store icon and banner in `docs/assets/`, 4 screenshots in `docs/screenshots/`.

Still manual:

- [ ] **Release keystore**: generate it locally (never commit), add `keystore.properties` at the repo root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), run `gradlew assembleRelease`. Check the build log has **no** "signed with the DEBUG key" warning, and run `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`, which must not show `CN=Android Debug`.
- [ ] **Back up the keystore** somewhere safe; the dApp Store needs the same key for every update.
- [ ] **Push** the repo (owner only) and make it **public**. Keep the official template history (first commit: "Baseline: official template plus build brief").
- [ ] **GitHub release** with the signed APK; put its link in the README ("APK" line).
- [ ] **Wallet icon**: `DappIdentity` points at `favicon.ico` under the GitHub URL, which does not exist, so wallets show a blank icon. Once the repo is public, set the icon to a real image (e.g. the raw URL of `docs/assets/Terrarium-icon-512.png`) in `wallet/WalletViewModel.kt`.
- [ ] **Proxy**: confirm production has all four env vars (`COINGECKO_API_KEY`, `HELIUS_API_KEY`, `COINGECKO_BASE_URL`, `COINGECKO_KEY_HEADER`) and that `/api/discover` returns seeds with `gtScore` and `spark`. Optional: add a Vercel Firewall rate-limit rule as the platform-wide backstop.
- [ ] **Physical device**: install the signed APK on a Seeker or another Android phone; connect, check in once (free signed message), place both widgets on the real home screen and tap through the strip.
- [ ] **Demo video** (3 minutes max): first run (hatch and name), connect with Seeker, Home weather and creature, a token's risk signals, Discover and planting a seed, the check-in signature, and the widget on a real home screen. Use sample data or Demo controls (long-press the wordmark) for weather states. Show no keys, `.env` or `keystore.properties`.
- [ ] **dApp Store listing**: 512x512 icon and 1200x600 banner (`docs/assets/`), 4 to 8 phone screenshots (4 are in `docs/screenshots/`; capture more at full resolution if the store wants them), a short and a long description, and the privacy line: "Reads public balances only; holds no keys; no analytics."
- [ ] **Name check**: confirm "Terrarium" does not clash with an existing dApp Store listing.
- [ ] **Optional**: SKR / Genesis Token bonus reads.
- [ ] **Submit** on Superteam Earn with the repo link, APK link and video link.
