# Answers for Google Play's forms

Each is true of the Play version as built. If the app changes, check them again (`PlayVersionTest` guards the permissions).

| Form | Answer |
|---|---|
| App access | All of it is open to everyone; no login |
| Ads | No |
| Content rating (IARC) | Category: reference, news or educational. No violence, fear, sex, bad language, drugs or gambling. Users cannot talk to each other or share content. No location. No purchases. The "bandit" lessons show a slot machine to explain probability: no bets, no money, nothing to win |
| Target audience | 13-15, 16-17, 18 and over. Not made to appeal to children under 13: the pictures are icons and one simple character, the subject is programming |
| Data safety | Collects no data. Shares no data. No accounts, so no account deletion |
| Government app, finance, health | None |
| News app | No |
| Permissions | POST_NOTIFICATIONS and RECEIVE_BOOT_COMPLETED, for a daily reminder the learner turns on. No exact alarms |
| Running code | Python written by the learner runs in a WebView (WebAssembly) with no network and no access to Android. The interpreter is inside the app; nothing is downloaded |
| Privacy policy | https://github.com/aftabalam999/ML-app/blob/main/PRIVACY.md (NavGurukul may prefer its own site) |
| Contact | An email address that NavGurukul chooses. It is shown to everyone |
| Countries | India first |

## Order of work in Play Console
1. Create the app: "ML Lab", English (India), app, free.
2. Accept Play App Signing: Google keeps the key that phones check, we keep only an upload key, which can be replaced if lost.
3. Fill in the forms above, the listing (`listing.md`) and the pictures (`graphics/`).
4. Upload `app-play-release.aab` to internal testing, and try it from Play on two or three real phones.
5. Send to production in India.

## Learners who have the version from GitHub
Google signs the Play version with another key, so Android will not install it over theirs. They tap "File mein save karo", remove
the old app, install from Play, and tap "File se wapas laao". Tell them to save first: removing the app deletes their work.
