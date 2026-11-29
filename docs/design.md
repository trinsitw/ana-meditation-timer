# Ana · Design decisions

This file records the product and design decisions for Ana. Code is written only after the design is finished.

## 1. Positioning

- A meditation timer for breath-based sitting practice. It contains **no teachings, no religious terms and no guidance**.
- It only tells the user when time is up. Sounds from the outside world are not Ana's business.
- Free, with no ads, no in-app purchases, no account and no analytics.
- Built for the 95% case: one person, one Google account, a phone and maybe a tablet.

**Never in scope:** group mode, background sounds, breathing guides, post-sit self-rating, interval bells, automatic Do Not Disturb.

## 2. Language and words

- Icons, images and numbers first. Words only where unavoidable, one or two at a time.
- English (default and fallback) and Thai. Other languages are added with one `values-xx/strings.xml` file.
- Per-app language uses Android 13+ `locales_config`. The app has no language menu of its own.
- Every icon-only control has a `contentDescription` for TalkBack.

| English | Thai |
|---|---|
| min · sec · h total | นาที · วินาที · ชม. รวม |
| day streak | วันติดต่อกัน |
| Count · Don't count | นับ · ไม่นับ |
| Counted · Not counted | นับแล้ว · ไม่นับ |
| Delete | ลบ |
| History | ประวัติ |
| best streak · total · per day · 28 days | ติดต่อกันสูงสุด · รวม · ต่อวัน · 28 วัน |
| Undo | เลิกทำ |
| Alert | การแจ้งเตือน |
| Bell · Beep · Marimba · No sound | กริ่ง · บี๊พ · มาริมบา · ไม่มีเสียง |
| Vibrate | สั่น |
| Countdown | นับถอยหลัง |
| Connect · Disconnect | เชื่อมต่อ · ตัดการเชื่อมต่อ |
| Sync | ซิงค์ |
| Tap to reconnect | แตะเพื่อเชื่อมต่อใหม่ |
| Delete all history · Hold to delete · Cancel | ลบประวัติทั้งหมด · กดค้างเพื่อลบ · ยกเลิก |

## 3. Screens

1. **Splash**: the logo for at least 0.5 s (Android SplashScreen API), then the Timer.
2. **Timer**: ten large number buttons in two columns: 5 10 15 20 25 30 45 60 90 120 min. The last used value has a gold border. **One tap starts the countdown.** Top bar: day streak, alert mode (sound and vibrate), stats, settings.
3. **Countdown**: large number in a ring that pulses once a second, ✕ to cancel. Cancelling here is the guard against a wrong tap.
4. **Sitting**: dim screen, thin ring, remaining time.
5. **Complete**: minutes sat, change to streak and total, **Count** (primary) and **Don't count**.
6. **Stats** (overview, fits one screen): four tiles (day streak, hours total, average minutes per day over the last 28 days with rest days included, best streak); month calendar with date numbers, ‹ › to browse months and a summary line under the month (`days sat / days so far · total time`); each day is filled in one of four gold shades by minutes sat (1–14, 15–29, 30–44, 45+), today has a ring; a day with only Not counted sits has a thin grey ring; tapping a day with any sit opens History at that day, and days without sits do nothing; minutes per day for the last 7 days; and a **History ›** row.
7. **History** (detail): every sit grouped by date, newest first. Each row shows ● counted or ○ not counted (dimmed), start time and minutes (`14 / 20` when ended early). Swipe left on a counted sit: **Don't count**. Swipe left on a sit that is not counted: **Count** or **Delete**.
8. **Settings**: Alert card, Countdown card, Google Drive card, Delete all history.
9. **Delete all history**: bottom sheet with what will be lost (sessions, hours, streak) and a 2-second **Hold to delete** button.

Look: dark ground `#0F1115`, cards `#1A1D23`, lines `#2A2E36`, text `#E8E6E1`, muted `#9AA0A6`, one gold accent `#E0B872`. Font: IBM Plex Sans + IBM Plex Sans Thai. Switches, not checkboxes, for on/off settings.

## 4. Alerts

| Moment | Sound | Vibration (if on) |
|---|---|---|
| Countdown, each second | tick | short pulse |
| Second 0, sit begins | start | one longer pulse |
| While sitting | silent | none |
| Time is up | end, about 5 s | pattern with the sound |

- Three sound sets, each with `tick`, `start` and `end`: **Bell** (default), **Beep**, **Marimba**. All share one pitch plan (tick A5, start A5 + E6), so they feel like one family.
- Tapping a sound set selects it and plays tick → start → end at once. There is no separate preview row.
- Sounds and vibration use `AudioAttributes.USAGE_ALARM`. Ana never changes the user's Do Not Disturb or system volumes, and its alert still rings through silent mode and normal DND.
- In-app volume is relative to the device alarm volume. Default 60%.
- **No sound** forces Vibrate on and locks it.
- On a device without a vibrator, Vibrate and No sound are disabled.
- Countdown: 5 · 10 · 15 · 20 s, default 10.

Sound files and their generator: `design/sounds/`.

## 5. Sessions and stats

- Every sit is stored with: unique id, start time (UTC) with time zone, planned seconds, actual seconds, `counted` flag, last-modified time.
- Stored in real seconds. Shown in whole minutes, rounded down. Totals are summed in seconds before rounding.
- Ending early shows `14 / 20`. Sits shorter than 1 minute default to **Not counted**.
- All sits stay in history. **Count / Don't count** can be switched at any time. Stats use counted sits only.
- **Delete** is offered only for sits that are not counted, with a 5-second Undo.
- A day is a normal calendar day in the local time zone. A streak breaks when a day is missed.
- **Delete all history** clears history on all devices. Settings are kept.

## 6. Google Drive sync

- No account of our own. The user connects a Google account in Settings. Data lives in that account's Drive **app data folder** (`drive.appdata` scope), hidden from the user's files.
- Files: `logbooks/default.json` (sessions) and `settings.json` (countdown length, last used duration).
- Sync is automatic and two-way: after a sit, on app open, when the network returns, and on pull-to-refresh in Stats and History. There is no Sync now button.
- Merge is by session id. Each field resolves last-writer-wins. Deletions are kept as id-only markers.
- Delete all history creates a new logbook id. Other devices see the new id and clear their local copy.
- The first connect adds sits already on the device to the account, without asking.
- Disconnect stops syncing immediately and keeps data on both sides. To change accounts: Disconnect, then Connect with another account. Data of one account is never merged into another.
- Settings card shows the account and `✓ Sync · time`. The only other state shown is `⚠ Tap to reconnect`.
- **Alert settings (sound set, volume, vibrate) are local to each device** and never synced.

## 7. Brand

- Name: **Ana**. Store title: **Ana · Meditation Timer**. Launcher label: **Ana**.
- Logo: a gold ring (`#E0B872`), cut cleanly between 11 and 12 o'clock, with **ana** in lowercase gold, centered in the ring.
- The logo is also the app icon and the splash icon.

## 8. Release

- Google Play, free. Privacy policy page (no data collected) and Data safety form: no data collected or shared.
- Google OAuth app verification for `drive.appdata` before launch.
- Ask for a store review after a 7-day streak.

## 9. Still to decide

1. Sitting screen: hold ■ for 1 s to end, and drop ⏸.
2. Warning icon on the Timer when the device alarm volume is 0.
3. Light theme following the system, or dark only.
