# Gorengan Tower

One-tap stacking game with an Indonesian street-food theme. Kotlin Multiplatform + Compose Multiplatform, Android first.
Design: `docs/superpowers/specs/2026-12-23-gorengan-tower-design.md`.

## Layout
- `composeApp/`: shared code (KMP library). Android and iOS (iOS compiles, not shipped in v1).
  - `game/GameEngine.kt`: the game as plain Kotlin: `step(dt)`, `tap()`, `revive()`. No UI.
  - `game/GameTuning.kt`: **every tuning number** (speeds, perfect tolerance, growth, coins, ad pacing).
  - `economy/`: coin formula, daily reward, `InterstitialPolicy`, skin/plate catalog.
  - `AppController.kt`: navigation, run lifecycle, coins, when ads may show.
  - `platform/Services.kt`: interfaces the platform implements (ads, billing, sound, haptics, clock, storage).
  - `ui/`: Compose screens and the Canvas renderer (`GameRenderer.kt`).
  - `composeResources/values` = Indonesian (default/fallback), `values-en` = English.
- `androidApp/`: Android app: AdMob + UMP (`AndroidAds`), Play Billing (`AndroidBilling`), SoundPool, vibration.
- `store/`: privacy policy page, listing texts, Data safety and content-rating answers, graphics, publishing checklist.
- `tools/StoreGraphics.java`: regenerates `store/graphics/*.png` (`java tools/StoreGraphics.java store/graphics`).

## Build
```bash
./gradlew :composeApp:testAndroidHostTest      # unit tests (engine, economy, ad pacing, controller)
./gradlew :androidApp:assembleDebug            # debug APK, Google test ads
./gradlew :androidApp:bundleRelease            # release AAB (signed if keystore.properties exists)
```
Release configuration (AdMob IDs, privacy URL) lives in `gradle.properties`; signing in `keystore.properties`.
See `store/PUBLISHING_CHECKLIST.md`.

## iOS later
Add an Xcode project that calls `MainViewController()` (in `composeApp/src/iosMain`) and replace the stub
services there with real StoreKit / Google Mobile Ads / AVAudio implementations.
