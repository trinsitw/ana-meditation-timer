# Ana · Test cases (v1)

Companion to `docs/design.md` (the specification), `docs/sync-scenarios.md` and `docs/build-plan.md`. These cases say what
correct looks like, so the app is checked against the owner's rules, not against a reading of them. Where this file and
`design.md` disagree, stop and tell the owner; never pick one silently.

## 0. How to use this file

1. **Tests first, per stage.** Before building a stage of `build-plan.md`, turn that stage's groups into automated tests,
   watch them fail, then build until they pass. Cases marked **[Device]** go to the manual checklist (section 15) and
   are run on real phones at the end of the stage.
2. **Never change an expected value to make a test pass.** Fix the code. If a value looks wrong, ask the owner.
3. **Regression gate.** After every stage and every later change the whole automated suite runs; a stage is not finished
   while any earlier test fails.
4. **Pure logic stays pure.** Day of a sit, streaks, totals, averages, calendar levels, weeks, year, hours, records,
   sync merge and `resetAt`: plain Kotlin in the `core` module, taking sits, settings and **today / now** as inputs.
   Inject the clock and the time zone; never read "now" inside the logic.
5. **Case ids** (`D-04`) appear in test names, so a failure points back here.
6. Tags: **[Spec]** follows `design.md`; **[Device]** needs a real phone; **[Open]** not decided yet: write the test only
   after the owner answers (section 16).

## 1. Conventions

- **Today: Friday 2026-11-27**, zone **Asia/Bangkok**, unless a case says otherwise. Countdown 10 s, sound set Bell.
- Durations are stored in seconds and shown in whole minutes, rounded down; totals are summed in seconds first.
- Thai dates use the Buddhist year (2026 → 2569).
- **Golden fixture:** `docs/test_fixtures/golden_sits.csv` (133 sits, 2026-08-11 to 2026-11-26). Expected values are in
  `golden_expected.json`, made by `make_golden.py` outside the app. Regenerate only with the owner's agreement.

## 2. Golden fixture (group G) [Spec]

| Id | Quantity | Expected |
|---|---|---|
| G-01 | Sits loaded | 133 |
| G-02 | Total time | 171,127 s; the total hours tile shows **47** |
| G-03 | Day streak today, before sitting today | **23** (4 Nov to 26 Nov) |
| G-04 | Day streak after saving a sit today | **24** |
| G-05 | Day streak tomorrow (28 Nov) with no sit on 27 Nov | **0** |
| G-06 | Best streak | **31** |
| G-07 | Per day, 28 days (31 Oct to 27 Nov, rest days counted) | **24** min |
| G-08 | November summary | `25 of 27 days · 11 h` / `25 จาก 27 วัน · 11 ชม.` (never a zero part; an empty month `0 min`) |
| G-09 | October summary (past month) | `28 of 31 days · 15 h 24 min` |
| G-10 | October day levels | as `oct_levels` in the json, relative to the usual day (`usual_day_minutes`, 25): 0 none, 1 under half of it, 2 under it, 3 under 1.5 times it, 4 more; a steady 10-minute sitter's usual day is 3 |
| G-11 | `edge-midnight` (countdown 23:59:55 on 20 Oct) | belongs to **20 Oct** |
| G-12 | `edge-across` (23:50 to 00:20) | belongs to **21 Oct** |
| G-13 | `edge-seconds` (20 min 59 s) | shown as **20** min |
| G-14 | `edge-early` (9 min 40 s of 20) | shown as **9 / 20** |
| G-15 | `edge-tokyo` (09:00 in Tokyo) | counted at hour **9** on the dial (local time where it happened) |
| G-16 | Time sat by day, week or month | for each span, `periods` in the json: every period from the first sit's to today's (days from 11 Aug: 109, 11 of them empty; weeks from Monday 10 Aug: 16; months from Aug: 4), the last three values, the total equal to all time sat, and the fixed axis (days 0–150 min by 30; weeks 0–6 h by 2; months 0–20 h by 5) |
| G-16a | Time sat, axis | the axis never changes while scrolling (one axis per span, from the whole history); a short history of tiny sits still gets a step (5 min / 1 h); no sits: no chart |
| G-16b | Time sat, chart | opens at today on the right; Week first, then the last choice; tap a bar: the line above names it and its time, tap again: back to the latest; TalkBack: one item naming the span, the dates on screen and their total, with earlier / later actions |
| G-17 | Year 2026 | `98 of 331 days · 47 h` |
| G-18 | When you sit | the 24 counts in `sits_by_hour` |
| G-19 | How long you sit | eleven fixed bars by minutes sat: `minutes_sat_bars` in the json (5: 0, 10: 24, 15: 41, 20: 34, 25: 2, 30: 15, 45: 16, 60: 0, 90: 0, 120: 1, 240: 0); a 20-min timer ended at 5 min counts in 5 |
| G-20 | Records | longest sit 120 min (`edge-longest`, 22 Oct); best day 22 Oct, 140 min; best week from Mon 19 Oct, 358 min; best month October, 924 min; longest streak 31 days |
| G-21 | First sit | 11 Aug 2026: ‹ on the month calendar and Year stops there |

## 3. Timer screen and buttons (group T) [Spec]

| Id | Case | Expected |
|---|---|---|
| T-01 | Fresh install | Buttons 5 10 15 20 25 30 45 60 90 120; 20 has the gold border; streak 0 in grey |
| T-02 | Tap 30 | The countdown for 30 min starts; 30 becomes the last used value |
| T-03 | Long-press 45, + three times, Save | Buttons re-sort: … 30 48 60 …; no countdown starts |
| T-04 | − at 1, + at 240 | Stays at 1, stays at 240 |
| T-05 | Hold + | Repeats while held |
| T-06 | Edit two buttons to the same value | Allowed; both shown |
| T-07 | Settings → Reset timer buttons | Back to the ten defaults on one tap |
| T-08 | The ten values | Synced through Drive (Y group); the sound set and volume are not |

## 4. Countdown, Sitting, Paused (group S) [Spec]

| Id | Case | Expected |
|---|---|---|
| S-01 | Countdown 10 s | Ten ticks, one each second, then the start sound at second 0; the sit begins |
| S-02 | ✕ during a new sit's countdown | Back to Timer; nothing saved, nothing pending |
| S-03 | ✕ during the countdown after ▶ | Back to Paused; time left unchanged |
| S-04 | Ring | Full at the start of the sit, shrinks with the time left, empty when the bell rings; the countdown ring the same way |
| S-05 | Dimming | Normal brightness during the countdown; dims 10 s after the sit begins; a tap brightens for 10 s |
| S-06 | Screen on | Stays on through countdown and sit; Paused does not keep it on |
| S-07 | OLED drift | Ring and time move a few px each minute |
| S-08 | ⏸ | Paused: time frozen and fading 100 → 30 → 100 % over 2 s (still with reduced motion) |
| S-09 | ▶ | Full countdown with ticks, start sound, sit goes on from where it stopped |
| S-10 | Short tap on ■ | Only flashes its ring; nothing ends |
| S-11 | ■ held 1 s at 9 min 40 s of 20 | No end sound; Complete shows 9 / 20 |
| S-12 | Time up | End sound once, ringing out to silence (Bell about 13 s, Marimba 9 s, Beep 4 s); Complete |
| S-13 | Paused time | Never counted in the minutes sat |
| S-14 | A 20-min sit with two pauses of 5 min | Actual 1,200 s; the stored start is the first countdown's start |

## 5. Leaving the app, restarts (group L) [Spec]

| Id | Case | Expected |
|---|---|---|
| L-01 | Screen off (power) during countdown or sit | Keeps running; sounds still play |
| L-02 | Notification shade pulled down | Keeps running |
| L-03 | Home / another app / answer a call during the sit | Pauses; Paused on return |
| L-04 | Same during a new sit's countdown | Cancelled: Timer on return, nothing saved or pending. During the countdown after ▶: back to Paused, time left unchanged |
| L-05 | Swipe Ana away during the sit | Discarded: not saved, not in History |
| L-06 | Swipe Ana away while Complete is pending | Still pending at the next open |
| L-07 | Android stops Ana in the background (test builds: *Simulate Android closing Ana* during a 3-min sit) | Sitting: the bell rings at the planned end; Complete with the full minutes waits until Ana is opened (Android does not let Ana open its screen after closing it). New countdown: Timer at the next open **[Device]** |
| L-08 | Phone restarts during the sit | Paused at the next open, time left as when it went off; Ana does not open by itself |
| L-09 | Phone restarts while Complete is pending | Complete at the next open |
| L-10 | Time up with the screen off | **[Device]** screen wakes, Complete over the lock screen, end sound plays |
| L-11 | Save or Discard on the lock screen | Phone returns to its lock screen |
| L-12 | Complete left on the lock screen | Follows the normal screen timeout; still pending afterwards |
| L-13 | 120-min sit, screen off, phone on battery | **[Device]** the bell rings on time on every phone in section 15 |

## 6. Complete and pending (group E) [Spec]

| Id | Case | Expected |
|---|---|---|
| E-01 | Sit under 60 s (■ at 0:40) | No Complete; nothing saved |
| E-02 | Exactly 60 s | Complete shows 1 min |
| E-03 | Save | Stored; Timer; stats updated |
| E-04 | Short tap on Discard | Flashes the ring; nothing happens |
| E-05 | Discard held 2 s | Not stored anywhere; Timer |
| E-06 | Back on Complete | Does nothing |
| E-07 | Open Ana while pending | Complete, from the icon and from the tile |
| E-08 | Tiles (golden fixture, 20-min sit today) | Day streak `24 (+1)`; total hours `47 (+20 min)` |
| E-09 | 1-min sit; 9 of 20 min | Total hours `47 (+1 min)`; `(+9 min)`, the minutes sat |
| E-10 | First sit of a new streak day | Streak `(+1)`; second sit the same day: nothing in brackets |
| E-11 | Saved two days later | Counts on the day the countdown started; streak recomputed |
| E-12 | Pending sit | Not in stats, not synced |

## 7. Alerts, sounds, banners (group A) [Spec]

| Id | Case | Expected |
|---|---|---|
| A-01 | Sound channel | `USAGE_ALARM`; plays in silent mode and in DND that allows alarms |
| A-02 | Tap a sound set | Selects it; plays tick → start → end |
| A-03 | Tap another set during a preview | First preview stops at once; no overlap |
| A-04 | Leave Settings or start a sit during a preview | Preview stops |
| A-05 | Other audio playing | Ana plays on top; no audio focus taken |
| A-06 | Alarm volume 0 | Orange banner `Alarm volume is 0 · You will not hear the bell.` + Volume up |
| A-07 | Volume up | Alarm volume about 50 %, system slider shown, start sound plays, banner gone |
| A-08 | DND blocks alarms | Only the DND banner (`Do Not Disturb blocks alarms`), not the volume one, + Open settings |
| A-09 | DND allows alarms | No banner; the bell rings |
| A-10 | DND blocking alarms starts during the sit | No bell; Complete shows `Do Not Disturb silenced the end bell` |
| A-11 | Banners | Cannot be dismissed; never block starting a sit |
| A-12 | No vibration | No vibration anywhere, including taps and holds |
| A-13 | Settings → Alarm volume row | Shows the alarm % and opens the system slider |
| A-14 | Alarm volume above 0, however low | No banner (O-2) |

## 8. Days and streaks, pure logic (group D) [Spec]

| Id | Case | Expected |
|---|---|---|
| D-01 | Sits 24, 25, 26 Nov; today 27 Nov, none today | Streak 3 |
| D-02 | Plus a sit today | 4 |
| D-03 | Today 28 Nov, no sit on 27 | 0 |
| D-04 | Countdown tapped 23:59:55, 10 s countdown | The sit belongs to that day |
| D-05 | Sit 23:50–00:20 | First day |
| D-06 | A pause, then ▶ after midnight | Still the first day |
| D-07 | Travel: sit in Tokyo | Day and hour in Tokyo time |
| D-08 | Changing the phone's time zone later | A saved sit's day never changes |
| D-09 | Minutes | 20 min 59 s → 20; totals summed in seconds |

## 9. Stats screens (group ST) [Spec]

| Id | Case | Expected |
|---|---|---|
| ST-01 | Order | Tiles, month calendar, History row, Time sat (day · week · month), Year, Time sat, When you sit, How long you sit, Records |
| ST-02 | Tap a day with a sit | One-day view: title History, the date header, that day's rows with bins, no calendar button |
| ST-03 | Tap a day without a sit | Nothing |
| ST-04 | › on the current month; ‹ on the first month | Faded, do nothing |
| ST-05 | Year card | Dots, today ringed, future faint, nothing tappable |
| ST-06 | Time sat drag | Marker moves day by day; let go returns to today |
| ST-07 | Time sat labels | Months up to about 14 months of history, then years at 1 January |
| ST-08 | When you sit | Even hours 0–22; 0 6 12 18 brighter; clouds and stars random each open, never on the sun or moon |
| ST-09 | Empty (fresh install) | StatsEmpty board: zeros, `0 of 27 days`, first sit message |
| ST-10 | Thai | `พฤศจิกายน 2569`, `25 จาก 27 วัน` |

## 10. History (group H) [Spec]

| Id | Case | Expected |
|---|---|---|
| H-01 | Order | Dates newest first; sits within a date earliest first |
| H-02 | Row | Start time and minutes; `9 / 20` when ended early |
| H-03 | Bin held 2 s | Deleted everywhere (a `deleted` marker for sync); short tap only flashes |
| H-04 | Go to a date | Calendar sheet, only days with sits tappable; History scrolls there; header glows once |
| H-05 | Empty | `No sits yet` |
| H-07 | Day total | Each header ends with that day's time sat in gold (`44 min`, `1 h`, `1 h 15 min`, never a zero part; minutes actually sat), in History and the one-day view; TalkBack: `Thursday 26 Nov 2026, 44 min in all` |
| H-06 | Date headers | The full day name first: `Wednesday 2 Dec 2026` / `พุธ 2 ธ.ค. 2569`, in History and the one-day view |

## 11. Settings, help, delete all (group SE) [Spec]

| Id | Case | Expected |
|---|---|---|
| SE-01 | Countdown 5 / 10 / 15 / 20 | Next countdown uses it; synced |
| SE-02 | Manual, FAQ | Open in the phone's language, word for word from `docs/help/` |
| SE-03 | Delete all history (not connected) | Sheet shows 📱 this phone; hold 2 s deletes; settings kept |
| SE-04 | Delete all history (connected) | Shows ☁ and the account too; deletes on every device (Y group) |
| SE-05 | Page titles | Stats, History, Settings, About each show ‹ and the title |
| SE-06 | About | Version, four facts, three links, Made by Canny Grind Studio; no library names on the screen |

## 12. Google Drive sync (group Y) [Spec]

Pure merge logic in `core`, tested against a fake Drive; the real Drive is in section 15.

| Id | Case | Expected |
|---|---|---|
| Y-01 | Connect with sits in the app, empty Drive | Uploaded; `ana.json` created; `✓ Synced · time` |
| Y-02 | Connect with an empty app, history in Drive | Downloaded |
| Y-03 | Connect with both | Union by id |
| Y-04 | Two devices each save a sit | Both see both after sync |
| Y-05 | Delete one sit on device A | Marker in `deleted`; gone on B after sync |
| Y-06 | Delete all on A while B is offline, B saved a sit after the delete | B's later sit kept; older sits removed everywhere |
| Y-07 | `deleted` markers older than `resetAt` | Dropped at the reset |
| Y-08 | Disconnect online | Syncs, then the app is empty; note shown before |
| Y-09 | Disconnect offline with unsynced sits | Not offered: `Offline · 2 sits not synced`, no Disconnect, no note |
| Y-10 | Access revoked or expired | `Signed out · 2 sits not synced`, gold Reconnect, no Disconnect |
| Y-11 | Reconnect fails for good | Disconnect comes back with the warning that unsynced sits will be lost [Spec, not drawn] |
| Y-12 | Drive answers 401 for a cached token | Token cleared, Google asked once more; only then an error |
| Y-13 | Google returns an error | Message with Google's status code; a cancel is silent |
| Y-14 | Pending sit | Not synced; blocks Disconnect |
| Y-15 | Only one file | `ana.json` rewritten in place; never a second file |
| Y-16 | A sit that never belonged to the current logbook | Uploaded whole, not removed by `resetAt` |
| Y-17 | Sound set and volume | Never synced |

## 13. Large text, TalkBack, tablets (group X) [Spec]

| Id | Case | Expected |
|---|---|---|
| X-01 | Font 100–130 % | Normal layouts |
| X-02 | Font 200 % | Matches the 200 % boards; no cut text, no `…`, no overlap; Countdown, Sitting, Paused, Complete fit one screen |
| X-03 | 200 % + largest display size | **[Device]** nothing breaks |
| X-04 | TalkBack on a hold button | First activation: half ring + `Double tap again to …`; second within 5 s acts; else `Cancelled` |
| X-05 | Touch with TalkBack off | Hold rules unchanged |
| X-06 | TalkBack reading | The phrases in design 3c (Countdown once, Sitting silent, Paused, Complete, chart summaries) |
| X-07 | Long-press timer button with TalkBack | Custom action `Edit` |
| X-08 | Tablet, both orientations | Phone layout in a centred column, at most about 480 dp |
| X-09 | Phone rotation | Locked to portrait |
| X-10 | Light theme | Tokens from design 3; Countdown, Sitting, Paused follow the theme too |

## 14. Quick Settings tile (group Q) [Spec]

| Id | Case | Expected |
|---|---|---|
| Q-01 | Five states | Ready, Countdown, Sitting, Paused, Waiting for Save, as in design 3.11 |
| Q-02 | Tap Ready | Countdown for the last used duration |
| Q-03 | Tap while pending | Complete, not a new sit |
| Q-04 | Locked phone | Android asks to unlock first |

## 15. Manual checklist on real phones (run at the end of each stage, and before every release)

Phones: the owner's **Samsung** and **Nothing Phone**, plus at least one of **Xiaomi, Oppo, Vivo** (the strictest at
killing background apps) and one **Android 10** phone.

1. L-10 and L-13 on every phone: 120-min sit, screen off, on battery, battery saver on and off.
2. A-08 to A-10 on every phone's own Do Not Disturb screen.
3. X-02, X-03: font 200 % and the largest display size.
4. TalkBack: a whole sit, Save, Discard, delete in History.
5. Drive end to end (`docs/google-drive-setup.md` section 5): test build and Play build, two accounts, revoke access.
6. Uninstall and reinstall: nothing restored by Android backup; Connect brings history back.
7. Thai and English, dark and light.

## 16. Open items (answer before writing these tests)

- **O-1** Battery-killing phones: **decided for now** (owner, 30 Nov 2026). A 120-minute sit on the owner's Samsung with the
  prototype rang on time, the dimmed screen staying on throughout, with no screen timeout and no interruption. Ana keeps the
  foreground service plus the exact-alarm backup and adds no battery hint. Other makers are tried in closed testing
  (Stage 7) with `spikes/battery-test`; reopen if one fails.
- **O-2** Very low alarm volume: **decided, no extra warning** (owner, 30 Nov 2026). Only alarm volume 0 shows a banner.
