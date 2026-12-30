# Score Keeper

Clean dark-mode Android score keeper (`dev.qnc.scorekeeper`) with explicit rounds, multi-edit tracking per round, a scrollable scoresheet, durable local saving, and Firebase App Distribution.

## Features
- **Explicit rounds**: enter or adjust scores for any player as many times as needed within a round (displayed live on each card as `+10 +50 −15`), then tap **New Round →** when ready.
- **Instant tactile numpad**: tapping a player's score or `+` defaults to **+ Add** with a built-in numeric keypad, quick chips (`1`, `5`, `10`, `25`, `50`), live preview, and mode switcher (`+ Add`, `− Sub`, `= Set`).
- **Scrollable scoresheet**: horizontally scrollable round columns (`R1`, `R2`, `R3`...) with pinned **Player** and **Total** columns, showing net delta and multi-edit breakdown per round.
- **1st / 2nd / 3rd place badges**: Gold, Silver, and Bronze rank pills updating automatically for Highest or Lowest wins.
- **Atomic local saving**: saves synchronously to internal storage (`fsync` + atomic rename) with `SharedPreferences` backup so games survive app closes and reboots.

## Distribution (Firebase App Distribution)
- **Hub project**: `qnc-android-hub` (`599959178942`)
- **Firebase App ID**: `1:599959178942:android:b766857bb73df6f59658ef`
- **Default tester group**: `score-keeper`
- **CI**: Mac mini self-hosted GitHub Actions runner (`jpillion-org/score-keeper`, `.github/workflows/distribute.yml`), triggered on `v*` tags or manual `workflow_dispatch`.
