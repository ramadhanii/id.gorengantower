# Gorengan Tower — Design

Date: 2026-12-23
Status: awaiting owner approval

## Intent and why

A simple, original, one-tap casual game for Android that earns money through ads and a
"remove ads" purchase. The owner is an Android developer (working on Bayar Online) who wants
a small product that can be monetized, built with Kotlin Multiplatform so iOS can follow later
without a rewrite.

Success for v1: a polished, stable game published on Google Play, with rewarded ads,
interstitial ads and a remove-ads purchase all working.

## The game

**Theme:** Indonesian street food (gorengan). Original art and name; it must not imitate any
existing game's name, characters, art or look.

**Core loop (one tap):**
- A plate sits at the bottom. A gorengan piece (a flat rounded rectangle, e.g. tempe, bakwan,
  tahu) slides horizontally back and forth above the top of the stack.
- Tap anywhere to drop it. The part that overlaps the piece below stays; the overhang is
  cut off and falls away (simple falling animation).
- If the piece misses completely, the run ends.
- **Perfect drop:** if the offset is within a small tolerance (builder's call, start around
  4% of the piece width), the piece snaps to align exactly, a "Perfect!" effect plays and
  the combo counter goes up. Every 3 perfects in a row restores a little width
  (builder's call on amount, capped at the original width).
- Score = number of pieces stacked. Slide speed increases gradually with height, capped at a
  maximum. The camera scrolls up as the stack grows.
- Pieces alternate sliding from left and right.

**Screens:**
1. **Home:** title, best score, coin count, "Tap to start", buttons for Shop, Settings, and
   a daily reward when one is available.
2. **Game:** stack, current score, combo indicator. Pause button.
3. **Game over:** score, best score, coins earned this run, "Continue (watch ad)" (only once
   per run, only if a rewarded ad is loaded), "Retry", "Home".
4. **Shop:** unlockable gorengan skins (about 6) and plates/backgrounds (about 4), bought
   with coins. The "Remove ads" purchase also lives here.
5. **Settings:** sound on/off, vibration on/off, "Restore purchase", privacy policy link, ad privacy options (consent form).

**Economy:**
- Coins earned per run: based on score plus a bonus for perfects (builder's call on the
  formula; aim for a new unlock every 3–5 decent runs early on).
- Daily reward: coins once per calendar day (device local time).
- Optional: "Watch an ad to double coins" on the game-over screen.
- No pay-to-win. Coins are cosmetic only. Coins cannot be bought with real money in v1.

**Feel:** a short sound for each drop, a different one for a perfect, one for game over,
plus a short vibration on perfect / game over (both can be turned off). Visuals are flat
shapes drawn in code with a warm, appetizing palette, so no artist is needed for v1.
The app icon can be a simple drawn stack.

**Language (my call):** follows the phone's language. English phones get English; every
other language falls back to Indonesian. No in-app language switch in v1. All text comes
from string resources.

## Audience

Players aged **13 and over** (proposed, pending owner confirmation). The game is not
designed for children and does not opt into Google Play's Families program. Content rating
targets "Everyone"/"PEGI 3"-style content but the target age group in Play Console is 13+.
Ads are not marked child-directed.

## Scope of delivery

The owner chose **"release-ready app + store setup prepared"**:
- The builder delivers a signed release app bundle (AAB) and everything needed for the listing:
  a privacy policy page (static HTML, ready to host, e.g. on GitHub Pages), store title and
  descriptions in Indonesian and English, Data Safety form answers, content rating
  questionnaire answers, and a step-by-step publishing checklist.
- The owner does the account work: Play Console, AdMob (app + ad units), creating the
  "remove_ads" in-app product, uploading builds, hosting the privacy policy, and keeping the
  signing/upload key.
- **Hand-off point mid-build:** once billing is coded, the owner uploads a build to Play's
  internal testing track and creates the in-app product, so the purchase can be tested end
  to end. The plan should order the work so this happens before final polish.
- The real AdMob app ID and ad unit IDs are added at the end through build config; until
  then everything uses Google's test IDs.

## Monetization rules

- **Rewarded ad:** "Continue" (one revive per run: removes the missed piece and resumes) and
  the optional "double coins".
- **Interstitial ad:** only shown on the game-over → retry/home transition, at most once every
  3 game overs, never in the first 2 runs of a session, and at least 60 seconds apart.
- **Never** show an ad during play or interrupt a run.
- **Remove ads** (one-time Google Play in-app purchase, around Rp 15.000): turns off
  interstitials and banners. Rewarded ads stay available because players choose them.
- **Consent:** use Google's User Messaging Platform (UMP) for the ad consent form before
  loading ads, as AdMob requires.
- Debug builds use Google's test ad unit IDs. Real IDs come from build config, not code.

## How it gets built (decided)

- **Kotlin Multiplatform + Compose Multiplatform**, one shared module (`composeApp`) with
  `commonMain`, `androidMain`, and an `iosMain` that compiles but is not shipped in v1.
- **No game engine.** The game is drawn on a Compose `Canvas`, driven by a frame loop using
  `withFrameNanos`.
- **Game logic is plain Kotlin in `commonMain`,** separate from drawing: a game state plus a
  `step(dt)` / `tap()` model that can be unit tested without UI.
- **Platform services behind interfaces in `commonMain`,** with Android implementations:
  `AdsService` (Google Mobile Ads + UMP), `BillingService` (Google Play Billing),
  `SoundPlayer`, `Haptics`, and storage for best score, coins, unlocks, settings and the
  daily-reward date.
- This is a new standalone project at `/Users/dhani/Documents/work/gorengan-tower`, separate
  from the Bayar Online code.

## Goals

- Smooth 60 fps on mid-range Android phones.
- Fast start: from opening the app to playing in one tap.
- Works fully offline (ads simply don't show without a connection).
- The code is structured so an iOS build is a matter of adding iOS implementations of the
  platform interfaces.

## Non-goals (v1)

- Shipping on iOS.
- Online leaderboards, accounts, cloud save, multiplayer.
- Buying coins with real money.
- Hand-drawn or animated sprite art.
- Analytics beyond what Play Console provides (crash reporting is optional, builder's call).

## Anti-goals (failure even if it technically works)

- Ads that interrupt play or feel spammy (would kill retention and reviews).
- Anything that looks like a copy of an existing stacking game's art, name or branding.
- Paying gives a gameplay advantage.
- Janky input: the tap must feel instant.

## Approaches considered

1. **Compose Multiplatform + Canvas (chosen).** Menus are normal Compose UI; the game is a
   simple custom-drawn Canvas. Stays in standard KMP and carries over to app work. Trade-off:
   no built-in physics, sprites or particles, which this game doesn't need.
2. **KorGE.** A real Kotlin multiplatform game engine with scenes, sprites, tweens and audio.
   Trade-off: smaller community, its own build plugin and UI style, more awkward AdMob/billing
   integration and menus.
3. **libGDX.** Rejected: not actually KMP; iOS support relies on an aging toolchain.

The owner asked for KMP and left the choice to me; option 1 was picked because the game is
mostly menus plus one simple screen.

## Left to the builder

- Exact tuning numbers (speeds, tolerance, width restore, coin formula) — make them constants
  in one place so they're easy to tweak.
- Library versions, storage library choice, project/package name (placeholder
  `id.gorengantower`, to be confirmed before publishing).
- Exact colors, shapes and sound effects (free-licensed or generated).
- Whether to add a banner ad on the home screen (default: no).
- Crash reporting.
