# Play Console → App content → Data safety

Answers for Gorengan Tower v1 (AdMob + UMP + Play Billing, no own servers, no analytics SDK).
Re-check if you add Firebase/Crashlytics or any other SDK.

## Data collection and security
- **Does your app collect or share any of the required user data types?** Yes (the AdMob SDK does).
- **Is all of the user data collected by your app encrypted in transit?** Yes.
- **Do you provide a way for users to request that their data is deleted?** No. The app keeps no account and no server-side data. Game progress lives only on the device and is removed on uninstall. (Google's own data: users manage it via Google's controls.)

## Data types (declare each as **Collected** and **Shared**, *not* processed ephemerally, *optional: No*)

| Data type | Collected | Shared | Purposes |
|---|---|---|---|
| Device or other IDs (advertising ID) | Yes | Yes | Advertising or marketing; Analytics; Fraud prevention, security, and compliance |
| Location → Approximate location (derived from IP) | Yes | Yes | Advertising or marketing; Analytics; Fraud prevention, security, and compliance |
| App activity → App interactions | Yes | Yes | Advertising or marketing; Analytics |
| App info and performance → Crash logs | Yes | No | Analytics |
| App info and performance → Diagnostics | Yes | No | Analytics |

For each type, **Is this data collection required or optional?** → **Required** (ads are served in every region; consent in the EEA/UK changes personalization, not whether the SDK runs).

Not collected: personal info (name, email, etc.), financial info (Play processes payments; the app never sees payment data), messages, photos, audio, files, contacts, calendar, health, web history, precise location.

Reference: Google's own guidance for the Mobile Ads SDK data disclosure:
https://developers.google.com/admob/android/privacy/play-data-disclosure

## Other App content forms
- **Ads:** Yes, the app contains ads.
- **Target audience and content:** Age group **13–15, 16–17, 18 and over**. Not designed for children. Do not opt into Families.
- **Appeal to children:** No.
- **Government app / financial features / health:** No.
- **Advertising ID:** Yes, the app uses advertising ID, purpose: Advertising or marketing, Analytics (declaration required for targetSdk 33+). The Mobile Ads SDK adds the `AD_ID` permission automatically.
- **News app:** No.
