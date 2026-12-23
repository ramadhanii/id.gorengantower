# Publishing checklist: Gorengan Tower

Owner does the account work; everything else is ready in this repo.
Build commands need JDK 17+ and the Android SDK (`local.properties` → `sdk.dir`).

## 0. Decide before the first upload (cannot change later)
- [ ] **Application ID**: currently `id.gorengantower` (`androidApp/build.gradle.kts` → `applicationId`).
  Once a build is uploaded to Play, this ID is permanent.

## 1. Signing key (once; keep it safe) — DONE 2026-12-23: gorengan-upload.jks + keystore.properties created; back them up!
```bash
keytool -genkeypair -v -keystore gorengan-upload.jks -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```
Create `keystore.properties` in the repo root (git-ignored):
```
storeFile=gorengan-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```
Back up the `.jks` and passwords somewhere safe (password manager plus an offline copy). With Play App Signing,
this is the *upload* key; Google holds the app signing key, and a lost upload key can be reset via Play support.

## 2. Host the privacy policy
- [ ] Fill `[NAMA PENGEMBANG]/[DEVELOPER NAME]` and `[EMAIL KONTAK]/[CONTACT EMAIL]` in `store/privacy-policy/index.html`.
- [ ] Host it (e.g. GitHub Pages: new public repo → add `index.html` → Settings → Pages).
- [ ] Put the URL in `gradle.properties` → `privacy.url=...`

## 3. Play Console: create the app
- [ ] Create app → name "Gorengan Tower", default language Indonesian, Game, Free.
- [ ] App content: privacy policy URL; Ads = Yes; Data safety (`store/data-safety.md`);
      Content rating (`store/content-rating.md`); Target audience 13+ (not Families); Advertising ID = Yes.
- [ ] Store listing: texts from `store/listing.md`, graphics from `store/graphics/`, plus 2–8 phone screenshots.

## 4. ⏸ HAND-OFF: internal testing + billing product (do this before final polish)
Billing can only be tested end to end once Play knows the app and the product.
1. [ ] Build: `./gradlew :androidApp:bundleRelease` → `androidApp/build/outputs/bundle/release/androidApp-release.aab`
2. [ ] Play Console → Testing → **Internal testing** → create release → upload the AAB → add yourself as a tester
       (email list) → roll out. Opt in via the tester link on your phone and install from Play.
3. [ ] Monetize → Products → **In-app products** → Create product:
       - Product ID: **`remove_ads`** (exactly)
       - Name/description: "Hapus iklan" / "Remove ads"
       - Price: Rp 15.000 (Play suggests other currencies)
       - Activate.
4. [ ] Setup → License testing → add your Google account (test purchases are free).
5. [ ] On the phone: Shop shows the price → buy → interstitials stop. Uninstall/reinstall → Settings →
       Restore purchase → ads stay removed. Refund the test order in Play Console → reopen app → ads come back.
6. [ ] Report back anything odd. Polish continues after this point.

## 5. AdMob
- [ ] AdMob → Apps → Add app (Android, link to the Play listing once it exists).
- [ ] Create two ad units: **Rewarded** and **Interstitial**.
- [ ] Privacy & messaging → create a **GDPR** consent message (and US states message if you want) for this app,
      publish it. The app already shows it via UMP.
- [ ] Put the IDs in `gradle.properties`:
```
admob.appId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
admob.rewardedId=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
admob.interstitialId=ca-app-pub-XXXXXXXXXXXXXXXX/WWWWWWWWWW
```
Debug builds always use Google's test IDs regardless; only release builds use these.
**Never tap your own live ads.** To test release builds on your phone, add it as a test device in AdMob.
- [ ] Add `app-ads.txt` to the developer website listed in Play (AdMob shows the exact line).

## 6. Release
- [ ] Bump `versionCode` (+1 every upload) and `versionName` in `androidApp/build.gradle.kts`.
- [ ] `./gradlew :composeApp:testAndroidHostTest :androidApp:lintRelease :androidApp:bundleRelease`
- [ ] Upload to **Closed testing** first if your developer account is new: Play requires
      12+ testers for 14 days before production access for new personal accounts.
- [ ] Production → create release → upload AAB → countries → roll out (staged rollout 20% is a good start).

## After launch
- Watch Play Console → Android vitals (crashes/ANRs) and AdMob → policy center.
- Tuning knobs live in `composeApp/src/commonMain/kotlin/id/gorengantower/game/GameTuning.kt`.
