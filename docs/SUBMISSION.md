# Submission: what is left to do by hand

Deadline: Dec 15 2026, 23:59 UTC (Dec 16 00:59 Lagos).

Final release APK (signed with the release key, not the debug key):

- Path: `app/build/outputs/apk/release/app-release.apk` (2,680,198 bytes)
- SHA-256: `DBA788B69CBE4C074824E80EA877C79655C516BCC2995937998F084D393971BA`

Check the hash before uploading: `certutil -hashfile app\build\outputs\apk\release\app-release.apk SHA256` (Windows) or `shasum -a 256 app/build/outputs/apk/release/app-release.apk`.

## Still to do

- [ ] **GitHub release**: create a release (for example `v1.0`), attach `app-release.apk`, and put the SHA-256 above in the release notes. The README links to https://github.com/abbey188/Terrarium/releases/latest.
- [ ] **Repo description and topics**: description "Your Solana portfolio as a pixel-art garden, alive on your home screen." Topics: `solana`, `solana-mobile`, `seeker`, `android`, `kotlin`, `jetpack-compose`, `glance`, `coingecko`, `portfolio`, `pixel-art`, `widget`.
- [ ] **Real-phone test**: install the release APK on a Seeker or another Android phone. Connect a wallet, sign one check-in on the Streak tab, plant a seed in Discover, and place both widgets on the home screen.
- [ ] **Video** (3 minutes or less): splash and onboarding, connect with Seeker, Home (weather, creature, value), Tokens and a token's GT Score, Discover and planting a seed, the signed check-in, and the widgets on a real home screen. Show no keys, `.env` or `keystore.properties`.
- [ ] **Form**: submit on Superteam Earn with the repo link, the release (APK) link and the video link.
