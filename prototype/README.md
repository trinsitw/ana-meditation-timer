# Ana prototype (throwaway)

A quick, working prototype to try Ana on a real phone. **Not the real app**: the code is thrown away once the
design is settled; the real app is built again from `docs/` with test cases, stage by stage.

- App name on the phone: **Ana (prototype)**, id `com.cannygrind.ana.prototype` (the real app will be `com.cannygrind.ana`).
- Install: download `Ana-prototype.apk` to the phone, open it, allow "install unknown apps" for the browser or Files app.
  Later builds install over this one (same throwaway signing key in `keystore/`).
- Uninstall when done: long-press the icon, App info, Uninstall.

## In the prototype
Timer (10 buttons, long-press to edit), countdown with ticks, sitting (dims after 10 s, tap to brighten,
drifts every minute), ⏸ / ▶, ■ hold 1 s, Complete (Save, Discard hold 2 s), leaving the app pauses,
History (bin hold 2 s), Stats (tiles, month calendar, tap a day, Last 12 weeks, Year, a simple time-of-day strip),
Settings (3 sound sets, alarm volume, countdown, reset buttons, delete all), the alarm-volume-0 and
Do Not Disturb banners, Thai or English from the phone's language.

## Not in the prototype
Google Drive, Quick Settings tile, light theme, the 24-hour dial, How long you sit, Time sat, Records,
TalkBack two-step confirm, IBM Plex fonts, tablet layout. A new sit's countdown is cancelled (not paused) when you leave the app.

## Build
```
ANDROID_HOME=/path/to/sdk ./gradlew testDebugUnitTest assembleRelease
cp app/build/outputs/apk/release/app-release.apk Ana-prototype.apk
```
