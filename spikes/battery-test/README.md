# Ana battery test (Stage 0 spike)

Answers open item O-1 of `docs/test-cases.md`: does a foreground-service timer survive a long sit with the screen off?

It runs a timer like Ana's (foreground service, CPU wake lock), writes a heartbeat every minute, and has an
independent exact alarm 5 s after the end as a backup. At the end it rings at alarm volume, wakes the screen and
shows a report: minutes the timer was alive, the longest gap, whether Android restarted the app, which of the two
ended the run (the timer, or the backup alarm because the timer had stopped) and how late the bell was.

How to run (each phone, both with battery saver off and on):
1. Install `Ana-battery-test.apk`. Tap "1 นาที" once to check it rings.
2. Tap 120 นาที, press the power button, leave the phone on battery (not charging), do not open other heavy apps.
3. When the bell rings, tap "คัดลอกผล" and paste the report to Claude.

Build: `ANDROID_HOME=/path/to/sdk ./gradlew testDebugUnitTest assembleRelease`.
