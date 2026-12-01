# Ana · Meditation Timer

**Just a timer. It tells you when time is up.**

Ana is a quiet meditation timer for Android. Tap a number and sit.

- **One tap to start**: 5 · 10 · 15 · 20 · 25 · 30 · 45 · 60 · 90 · 120 min
- **Countdown before each sit**, with a soft tick every second
- **Three alert sounds**: bell, beep or marimba. Sound only, so you always know it will ring
- **Your phone's Do Not Disturb stays as you set it**, and Ana's alert still rings
- **Automatic stats**: day streak, total time, calendar and history
- **Optional Google Drive sync** across your devices, stored in your own Drive
- **English and Thai**, with room for more languages

No ads. No account. No tracking. Free, forever.

## Status

Design done; a throwaway prototype is on the `prototype` branch for trying Ana on a phone. The real app is built from `docs/build-plan.md`. See [`docs/design.md`](docs/design.md) for every product decision so far.

## Repository layout

| Path | What |
|---|---|
| `core/` | Pure Kotlin rules (days, streaks, stats, sync merge), tested against the golden fixture |
| `app/` | The Android app |
| `tools/make_icon.py` | Builds the logo icons from the font |
| `spikes/battery-test/` | Stage 0 test app for long sits with the screen off |
| `docs/design.md` | Product and design decisions |
| `docs/test-cases.md` | Test cases for the real app, by group, with the golden fixture |
| `docs/test_fixtures/` | Golden fixture (sits) and its expected values, made outside the app |
| `docs/build-plan.md` | Stages to build the real app |
| `docs/sync-scenarios.md` | Google Drive sync, step by step from the user's side |
| `docs/privacy.md` | Privacy policy (English and Thai), published at https://trinsitw.github.io/ana-meditation-timer/privacy.html |
| `docs/google-drive-setup.md` | Google Cloud and OAuth set-up for Drive sync |
| `docs/help/` | In-app Manual and FAQ texts (English and Thai) |
| `design/sounds/` | Alert sound sets: `generate.py` makes the WAV masters, `install.sh` puts them in the app as Ogg Vorbis |

## License

[GPL-3.0](LICENSE). Anyone may use, study, change and share Ana. Changed versions that are shared must stay open under the same license.

The alert sounds in `design/sounds/` are synthesized by `design/sounds/generate.py` and are covered by the same license.
