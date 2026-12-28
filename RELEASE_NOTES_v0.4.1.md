## ArrowManga v0.4.1 — new AdMob app and ad units

Maintenance release, **no gameplay change** — same 500 levels,
difficulty, coins, hearts, hints and progress as v0.4.0.

- 📺 **New AdMob app:** the old ArrowManga entry in AdMob was
  retired (its interstitial and rewarded units permanently
  archived) and a fresh **ArrowManga: Shape Puzzle** app was
  created on 28 December 2026. This build uses the new App ID
  and new interstitial/rewarded unit IDs everywhere (manifest,
  `AdConfig`, tests).
- 🎁 Rewarded ads still grant **+100 coins** only on the reward
  callback; interstitials still show only at the level-complete
  break, at most every 4 wins and at least 90 seconds apart.
  No banner or app-open ads.
- ⚠️ Ad serving stays **limited** until the AdMob account
  verification completes, the payments address is corrected,
  and the app is linked to Google Play for review.
- Update installs over v0.4.0, no uninstall, progress kept.
- 🛠 Repo repair: binary assets that were missing from git
  (levels.bin, audio, Fredoka fonts, logo, test levels.bin)
  were restored from the v0.4.0 release APK, and the adaptive
  launcher icon now points at the existing vector drawable, so
  a fresh clone builds again.
