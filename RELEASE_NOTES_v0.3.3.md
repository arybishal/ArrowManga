## ArrowManga v0.3.3 — coin economy, streak & smooth slide

- Board coins now pay: each coin an arrow touches collects +1 coin
  (floating "+1", HUD balance rises live, collect sound kept).
  Coins bank when you complete the level; restart/lose/quit loses
  unbanked coins from that attempt.
- Level complete pays a flat +10 coins. Win dialog shows the
  breakdown: Coins collected +N, Level complete +10, Total.
- Coins bank only on first completion of a level — replays show
  "Replay — coins already earned" (no farming easy levels).
- Rewarded ad now pays +100 coins (was +50) — one ad = one hint.
  Hint still costs 100 coins; 5 free hints unchanged.
- 🔥 Winning streak on the home screen: +1 for every first-time
  level win in a row, reset when you get Game Over. Best streak
  is kept and shown too.
- Winner celebration jingle on level complete and a sad tone on
  Game Over (music ducks briefly; SFX toggle/volume respected).
- Arrow slide-out is now smooth and flowing: rounded bends,
  constant flowing speed around corners, soft start — no more
  angular/triangular jerky motion. Board arrows get softer bends.
- Settings cleaned up: Credits and Your Progress sections removed,
  music section shows only the toggle + volume (credits live in
  the GitHub README).
- Same 500 levels, ads, fullscreen, zoom/tap fixes and volume
  sliders. Update installs over v0.3.2, no uninstall, progress kept.
