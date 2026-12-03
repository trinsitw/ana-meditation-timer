# Ana · Design decisions

This file records the product and design decisions for Ana. Code is written only after the design is finished.

## 1. Positioning

- A meditation timer for breath-based sitting practice. It contains **no teachings, no religious terms and no guidance**.
- **Religion-agnostic (owner, 1 Dec 2026).** Ana suits anyone who sits, of any tradition or none. The name is not
  explained or tied to any tradition anywhere (app, store, website, README); a line deriving it from Anapanasati was
  added and withdrawn the same day for this reason. The Buddhist year in Thai dates is Thailand's civil calendar, not
  a religious marker.
- It only tells the user when time is up. Sounds from the outside world are not Ana's business.
- Free, with no ads, no in-app purchases, no account and no analytics.
- Built for the 95% case: one person, one Google account, a phone and maybe a tablet.
- **Design philosophy (owner, 1 Dec 2026): simple in front, careful behind.** What the user sees stays as plain as
  possible: few words, one action at a time, no questions, nothing to set up twice. The hard cases are the app's job,
  decided in this document and covered by tests, never handed to the user. Google Drive is the model: one card, one
  line, at most one button; behind it, merging devices, deletes that never come back, Delete all from offline, accounts
  kept apart, expired access, and nothing ever lost in silence.

**Never in scope:** group mode, background sounds, breathing guides, post-sit self-rating, interval bells, automatic Do Not Disturb, Health Connect.

## 2. Language and words

- Icons, images and numbers first. Words only where unavoidable, one or two at a time.
- English (default and fallback) and Thai. Other languages are added with one `values-xx/strings.xml` file.
- Per-app language uses Android 13+ `locales_config`. The app has no language menu of its own.
- Every icon-only control has a `contentDescription` for TalkBack (see 3c).

| English | Thai |
|---|---|
| min · sec | นาที · วินาที |
| total hours | ชั่วโมงรวม |
| day streak | วันติดต่อกัน |
| Save · Discard (spoken label only) | บันทึก · ไม่บันทึก |
| Stats · Settings · About (page titles) | สถิติ · ตั้งค่า · เกี่ยวกับ |
| Manual · FAQ | คู่มือ · คำถามที่พบบ่อย |
| Reset timer buttons | คืนค่าปุ่มเวลา |
| Your first sit will show here. · No sits yet | รอบนั่งแรกของคุณจะแสดงที่นี่ · ยังไม่มีรอบนั่ง |
| Hold to delete | กดค้างเพื่อลบ |
| History · Go to a date | ประวัติ · ไปที่วันที่ |
| 20 of 27 days | 20 จาก 27 วัน |
| best streak · per day · 28 days | ติดต่อกันสูงสุด · ต่อวัน · 28 วัน |
| Year · Previous year · Next year | รายปี · ปีก่อน · ปีถัดไป |
| Time sat · Day · Week · Month · When you sit · most often | เวลานั่ง · วัน · สัปดาห์ · เดือน · ช่วงเวลาที่นั่ง · บ่อยที่สุด |
| How long you sit · sits · Time sat, all of it | นั่งนานแค่ไหน · รอบ · เวลานั่งสะสมทั้งหมด |
| Records · Longest sit · Best day · Best week · Best month · Longest streak | สูงสุด · รอบที่นานที่สุด · วันที่มากที่สุด · สัปดาห์ที่มากที่สุด · เดือนที่มากที่สุด · ติดต่อกันนานที่สุด |
| Alert | เสียงเตือน |
| meditation timer (describing Ana: store, website, graphics; owner, 3 Dec 2026, not ตัวจับเวลา) | แอปจับเวลานั่งสมาธิ |
| Bell · Beep · Marimba (and "the bell" anywhere: app, store, website; owner, 2 Dec 2026, never ระฆัง) | กริ่ง · บี๊พ · มาริมบา |
| Countdown | นับถอยหลัง |
| Connect · Disconnect | เชื่อมต่อ · ตัดการเชื่อมต่อ |
| If you disconnect, your history moves to your Drive. Connect again to bring it back. | ถ้าตัดการเชื่อมต่อ ประวัติจะย้ายไปอยู่ใน Drive เชื่อมต่ออีกครั้งเพื่อดึงกลับ |
| This phone | เครื่องนี้ |
| Not connected · Sits are only on this phone · Keep your sits safe and in sync in your own Drive | ยังไม่เชื่อมต่อ · รอบนั่งอยู่ในเครื่องนี้เท่านั้น · เก็บสำรองและซิงค์รอบนั่งไว้ใน Drive ของคุณ |
| Synced · 05:52 | ซิงค์แล้ว · 05:52 |
| Signed out · 2 sits not synced · Reconnect | ต้องลงชื่อเข้าใช้ใหม่ · 2 รอบยังไม่ซิงค์ · เชื่อมต่อใหม่ |
| Alarm volume is 0 · You will not hear the bell. · Volume up | เสียงนาฬิกาปลุกเป็น 0 · คุณจะไม่ได้ยินเสียงกริ่ง · เพิ่มเสียง |
| Do Not Disturb silenced the end bell | โหมดห้ามรบกวนปิดเสียงจบไว้ |
| Offline · 2 sits not synced | ออฟไลน์ · 2 รอบยังไม่ซิงค์ |
| Do Not Disturb blocks alarms · You will not hear the bell. · Open settings | โหมดห้ามรบกวนปิดเสียงปลุกอยู่ · คุณจะไม่ได้ยินเสียงกริ่ง · เปิดการตั้งค่า |
| Alarm volume | เสียงนาฬิกาปลุก |
| About · Version · Made by · Source code · Privacy policy · Open-source licenses | เกี่ยวกับ · เวอร์ชัน · จัดทำโดย · ซอร์สโค้ด · นโยบายความเป็นส่วนตัว · สัญญาอนุญาตโอเพนซอร์ส |
| Delete all history · Hold to delete · Cancel | ลบประวัติทั้งหมด · กดค้างเพื่อลบ · ยกเลิก |

## 3. Screens

1. **Splash**: the logo for at least 0.5 s (Android SplashScreen API), then the Timer.
2. **Timer**: ten large number buttons in two columns: 5 10 15 20 25 30 45 60 90 120 min. The last used value has a gold border. **One tap starts the countdown.** Top bar: day streak, stats, settings. No alert indicator: sound is always on, and the sound set is chosen in Settings.
   - **Custom timer buttons**: long-press any number to open a bottom sheet with the value in large gold digits, − and + (1 minute per tap, hold to repeat, range 1–240) and **Save**. No typing, no slider. Duplicates are allowed. After saving, the buttons re-sort in ascending order. The ten values sync through Drive. **Reset timer buttons** in Settings restores 5 10 15 20 25 30 45 60 90 120 on a tap.
3. **Countdown**: a large number in a ring that pulses once a second, with the planned minutes under it inside the ring (`/ 20 min`, as on Sitting), and ✕ to cancel with a single tap. **Countdown, Sitting and Paused share one dial** (owner, 1 Dec 2026): the same 280 dp ring, the same 4 dp line (owner, 1 Dec 2026: Sitting and Paused as thick as Countdown), in the same place, and `/ 20 min` at the same spot, so nothing moves when one follows another; only the number changes (the countdown's as large as fits above the label, 120 sp; the sit's time at 64 sp). Cancelling here is the guard against a wrong tap. ✕ (cancel, nothing has started) is kept apart from ■ (end a sit that is running, hold 1 s) on purpose. From a new sit, ✕ goes back to the Timer and saves nothing; from the countdown after ▶ on Paused, ✕ goes back to Paused and the sit stays as it was.
4. **Sitting**: dim screen, thin ring, remaining time. **The ring shows the time left, like the number**: full when the sit begins, shrinking to nothing when the end bell rings, the same way as the countdown ring (and frozen at the same length on Paused). **The screen stays on** for the whole sit: the countdown runs at normal brightness, and 10 seconds after the sit begins the screen dims to a very low level. A tap brings normal brightness back for 10 seconds, then it dims again. The power button still turns the screen off and the sit carries on. To avoid burn-in on OLED screens during long sits, the ring and time drift by a few pixels every minute. The Paused screen does not keep the screen on. Controls: ⏸ on the left and ■ on the right, both 72 px circles with filled 24 px glyphs, grey so they do not draw the eye. ■ must be held for 1 s; a short tap only flashes its ring.
   - **Time is up with the screen off**: Ana comes back to the front at once. The screen turns on and Complete shows **over the lock screen**, with no unlock needed, while the end sound plays. Save and Discard work there too; afterwards the phone simply returns to its lock screen. The user locked the phone, so it stays locked; a user who wants to stay in Ana can leave the screen on, since it only dims during a sit. (Asking for the unlock after Save, or staying in Ana over the lock screen, were considered and declined. Android never lets an app unlock a phone itself.) Complete then follows the phone's normal screen timeout (it does not keep the screen on); if the screen goes off before a choice, the sit stays pending as usual. This case only arises with Ana on top when the screen went off, since leaving Ana pauses the sit.
   - How: during Countdown, Sitting and Complete, Ana's screen is allowed to show when locked and to turn the screen on (`setShowWhenLocked`, `setTurnScreenOn`). This needs no permission and no notification. **Proven on the owner's phone with the prototype (30 Nov 2026):** the screen turned off during the sit, and at the end it woke and showed Complete over the lock screen. It must still be checked on other makers; Android's other route (a full-screen alarm notification) needs the notification permission that Ana does not ask for, so if the first way fails, this is reopened, not quietly dropped.
   - Ending early with ■: the timer stops, **no end sound** (the user chose to stop), then Complete shows `9 / 20 min`.
5. **Complete**: minutes sat (`9 / 20` when ended early), the streak and total hours with what this sit adds, in brackets and gold after each number, so it reads as already counted: day streak `12 (+1)` (nothing in brackets for a second sit on the same day), total hours `186 (+20 min)` / `186 (+20 นาที)`, the minutes sat (owner, 1 Dec 2026; replaces `+0.3`), **Save** (primary, acts on a tap) and **Discard** (a round 72 px button with only a bin icon, left of Save; acts only after a 2-second hold, with a red ring filling around it the same way as the bin in History; letting go early does nothing). Discard means the sit never happened: it is not stored anywhere. There is no automatic choice:
   - A sit shorter than 1 minute is discarded silently, with no Complete screen.
   - Otherwise the sit stays **pending** until the user taps Save or holds Discard. The Complete screen cannot be dismissed (Back does nothing) and comes back on every way into Ana: opening the app or the Quick Settings tile. Only one sit can be pending, since a new sit cannot start until it is decided.
   - While pending: the Quick Settings tile shows a gold outline, a ✓ icon and `20 min`, and opens Complete instead of starting a sit; the sit is not in stats and not synced; swiping Ana away keeps it pending (unlike a swipe during a sit, which discards).
   - Saved days later, the sit still counts on the day it started, and the streak is recomputed.
6. **Stats** (one long scrolling page):
   1. Four tiles: day streak, total hours (no unit after the number, same words as Complete), average minutes per day over the last 28 days (rest days included), best streak.
   2. Month calendar: date numbers, ‹ › to browse, summary under the month: `20 of 27 days · 8 h 49 min` / `20 จาก 27 วัน · 8 ชม. 49 นาที` (days sat of the days so far, or of all days for a past month, then the month's total time). Each day is filled in one of four gold shades **relative to the user's usual day** (owner, 1 Dec 2026): the usual day is the median of the minutes sat on every day with a sit, over the whole history; under half of it is the darkest shade, under it the second, under 1.5 times it the third, more the brightest. So a steady sitter's usual days are bright however short they are, and the shades reward steadiness rather than length; over the whole history the usual day moves slowly, so past days keep their shade. The same shades are used by Year and by History's date sheet. The legend's words: `Brighter gold: longer than your usual day` / `สีทองยิ่งสว่าง ยิ่งนั่งนานกว่าปกติของคุณ`. Today has a ring. ‹ goes back as far as the month of the first sit and fades there, as › does at the current month. Tapping a day with a sit opens that **day on its own** (board 5g): the same screen as History (title `History`, the date as the same small grey header, the same rows and bins) listing only that day's sits, without the calendar button; back returns to Stats. Other days do nothing.
   - A full-width **History ›** row sits right under the calendar.
   3. **Time sat by day, week or month** (owner, 2 Dec 2026; replaces *Last 12 weeks*, after Canny Grind's chart): title `Time sat` / `เวลานั่ง`, three choices `Day · Week · Month` / `วัน · สัปดาห์ · เดือน` (Week the first time; the last choice is remembered on this phone, not synced). One bright gold bar (`#D2AA64`) per period, **from the first sit's period to today's**, oldest on the left; it opens at today on the right and scrolls left as far as the first sit, no further. 14 days, 12 weeks or 12 months fill the width; a shorter history keeps the same bar width, aligned right, and does not scroll. Weeks start on Monday. A period without sits keeps its place as a thin line. **The vertical axis is fixed for the whole history of the chosen span**, so scrolling never stretches the bars and periods far apart compare truly: a round step (days in minutes 5 · 10 · 15 · 30 · 60 · 120; weeks and months in hours 1 · 2 · 5 · 10 · 20 · 50 · 100 · 200), the smallest whose five steps reach the tallest bar, the top the next step at or above it; faint grid lines with the numbers on the left (`0 10 20 30 min`, `0 2 4 6 h`). Labels under the bars: the day of the month, or the short month on the 1st (days); the Monday's day, or the short month when it changes (weeks); the short month, and the year in January (months). No numbers on the bars: **above the chart one line names a period and its time**, the latest by default (`2 Dec 2026 · 20 min`, `30 Nov – 6 Dec 2026 · 2 h 30 min`, `Dec 2026 · 11 h`; never a zero part); tapping a bar names that one and marks it with a faint column, tapping it again returns to the latest. TalkBack reads the chart as one item: what the screen shows (`Weeks, 8 Sep to 30 Nov 2026: 34 hours in all`) and the named period, with actions to show earlier and later bars, a screen at a time.
   4. **Year**: every day of a calendar year as a small dot (4.5 dp, rounded), one column per week with Monday on top, in the calendar's four gold shades; days without a sit are dark grey, days still to come barely visible, today ringed. Header `‹ Year · 2569 ›` / `‹ รายปี · 2569 ›` browses back to the year of the first sit, like the month calendar; under it `212 of 331 days · 186 h` (days so far for this year, all days for a past year). Every other month is named along the top. A quiet, at-a-glance picture of the whole year; nothing to tap.
   5. **Time sat, all of it**: cumulative hours since the first sit, one gold area. Above the chart: a date on the left and the hours sat up to that date on the right, today by default. One point per day. Touch and drag along the chart to move a dashed marker day by day and read the total (`h min`) up to that date; let go and it returns to today. Labels sit under their real dates: month names while the history is up to about 14 months long, then years (2567 · 2568 · 2569, at 1 January of each). The chart always runs from the first sit to today, however many years that is, squeezed into the same width; there is no zoom or paging. Dragging reads the day under the finger, so with a long history it moves in steps of weeks rather than days (the month calendar and Year show the detail). Dates and years in Thai use the Buddhist year (2569), as everywhere in Ana. The end dot keeps a margin from the card's edge so it is never cut.
   6. **When you sit**: a 24-hour dial with one bar per hour, length by number of sits started in that hour. The dial runs clockwise with 06:00 at the 9 o'clock position, 12:00 at the top, 18:00 at 3 o'clock and 00:00 at the bottom, so the day half (06–18) is on top as a muted sky blue with 4 soft white clouds (rounded: a big puff on top, two smaller at the sides, a flat base, lit from above from white to a pale blue-grey, with a faint shadow; owner, 1 Dec 2026), and the night half (18–06) is below as deep navy with 11 small stars that twinkle slowly. Clouds and stars are placed at random each time Stats opens, inside the ring and clear of the hour numbers (still when the system asks for reduced motion), split by a dashed line. Hour numbers for every even hour (0 · 2 · 4 … 22) sit inside the inner ring so the bars never cover them; 0 · 6 · 12 · 18 are brighter and 1 px larger, the others a darker grey. A sun sits inside the ring at 12 and a moon inside the ring at 0, near the outer edge; clouds and stars are never placed on them. The centre is left empty.
   7. **How long you sit**: number of sits by the **minutes actually sat** (rounded down; owner, 1 Dec 2026: a 20-minute timer ended at 5 minutes counts in 5), all bars one bright gold (`#D2AA64`), nothing highlighted. **Eleven fixed bars, named by the default timer values and 240** `5 10 15 20 25 30 45 60 90 120 240` (owner, 1 Dec 2026): each bar counts the sits whose minutes sat are above the bar before it and up to its own value (1–5, 6–10 … 61–90, 91–120, 121–240), so 17 minutes counts in 20 and 37 in 45. All eleven always show, empty ones as a thin line with no number, so the chart keeps its shape whatever timers are used. Under the bars a **ruler**: a line with a tick at every edge between bars and the minutes under each tick (`0 5 10 … 90 120 240`, 9 sp), so each bar reads as the minutes between its two numbers; one line under it says so (`Minutes sat: each bar counts the sits between its two numbers.` / `นาทีที่นั่งจริง: แต่ละแท่งนับรอบที่อยู่ระหว่างตัวเลขสองข้าง`).
   8. **Records**: longest sit, best day, best week, best month, longest streak, each with its date.
   Order on purpose: the overview tiles, then how much, zooming out step by step (month, any day, week or month back to the first sit, year, all of it), then how (when, how long), then the bests. Charts 5–8 use every saved sit since the first one. Hours are the local time where the sit happened. **How long you sit** groups sits by the minutes actually sat, like every other number on Stats.
   Not included on purpose: projections and ranks, moving averages, weekday averages, daily goals, filters by period, and adding a sit by hand (owner, 1 Dec 2026: Stats is full enough; more would crowd it).
7. **History** (detail): every saved sit grouped by date, **dates newest first, and the sits within a date in the order they happened** (earliest at the top), all the way back to the first sit; scrolling shows the days around any date. A calendar button at the top right (`Go to a date` / `ไปที่วันที่`) opens a month calendar sheet (board 5e) with the same four gold shades and ‹ › back to the first sit's month; only days with a sit can be tapped. Tapping one closes the sheet and scrolls History to that date, whose header glows gold once (board 5f), so the user can keep scrolling to the days around it. Each date header names the day first (owner, 3 Dec 2026): `Wednesday 2 Dec 2026` / `พุธ 2 ธ.ค. 2569`, Thai without the word วัน; the same in the one-day view; other dates in Ana stay short. **At the right of each header, the time sat that day** in gold (owner, 3 Dec 2026): `55 min` under an hour, `1 h` for whole hours, `1 h 15 min` otherwise (never a zero part, owner 4 Dec 2026; the same rule for every hours-and-minutes in Ana: the month summary, Records, Time sat), minutes actually sat as in Stats (`14 / 20` counts 14); it moves under the date when both do not fit (large text); TalkBack reads the header as one heading, `Wednesday 2 Dec 2026, 55 min in all` / `พุธ 2 ธ.ค. 2569 รวม 55 นาที`. Each row shows start time and minutes (`14 / 20` when ended early). Each row ends with a small grey bin icon (18 px glyph in a 44 px touch area), always visible, so nobody has to discover a swipe. **Hold the bin for 2 seconds** to delete that sit everywhere: a red ring fills around the icon while held; letting go early does nothing; a short tap only flashes the ring. No swipe gesture, no Undo.
8. **Settings**: Alert card (three sound sets and the alarm volume row), Countdown card, Google Drive card, Reset timer buttons, **Manual**, **FAQ**, About, Delete all history.
   - **Manual** (`คู่มือ`) and **FAQ** (`คำถามที่พบบ่อย`) open in-app reading pages with the same header row (‹ and the title). Their text is `docs/help/manual.*.md` and `docs/help/faq.*.md` (English and Thai), shipped word for word as app assets in the phone's language; if the app behaves differently from what they say, the app or the text is fixed, never left apart. Plain text with headings, scrolls, follows large text.
9. **Delete all history**: bottom sheet with what will be lost (sessions, hours, streak), **where it will be deleted** (📱 this phone, plus ☁ and the account when connected) and a 2-second **Hold to delete** button. This one stays a wide button with its words, not a round icon like Discard and the History bin: deleting everything deserves the words. One button only: when not connected the app holds nothing that is also in Drive, so deleting the app's history is deleting all of it. To delete an old account's Drive history, connect it first (its history comes down), then Delete all history.
10. **About**: logo, `Ana · Meditation Timer`, version. Four plain facts: free with no ads or purchases; no account and no tracking; sits stay on the device and in the user's own Google Drive if connected; open source under GPL-3.0. Links: source code, privacy policy, open-source licenses (a generated list of third-party notices, such as the IBM Plex fonts under OFL-1.1 and AndroidX under Apache-2.0; the About screen itself names none of them). At the foot: Made by Canny Grind Studio. Selfless on purpose: no donate button, no rating prompt, no social links, no other apps.
11. **Quick Settings tile** (outside the app): an **Ana** tile for the system's quick settings panel. Five states. A **gold fill** means the clock is running; a **gold outline** means it is not.
    | State | Tile | Tap opens |
    |---|---|---|
    | Ready | outline, ring icon, `Ana` · `20 min` (last used) | the countdown for that duration |
    | Countdown | fill, ring icon, `Ana` · `8` (seconds to go) | the Countdown screen |
    | Sitting | fill, ring icon, `Ana` · `12:34` (time left) | the Sitting screen |
    | Paused | outline, ⏸ icon, `Ana` · `12:34` (time left) | the Paused screen |
    | Waiting for Save or Discard | outline, ✓ icon, `Ana` · `20 min` | the Complete screen |

    On a locked phone Android asks to unlock first. Ana never prompts the user to add the tile; users add it from the panel's edit mode themselves.

    Android draws the tile in the phone's own colours: "filled" is the system's active tile and "outline" its inactive tile; an app cannot make them gold. Waiting for Save or Discard shows the minutes sat (`9 min` for a sit ended at 9).

**Orientation**: on phones Ana is locked to portrait, so the screen never flips when the phone is laid down or picked up during a sit. Large screens (tablets, unfolded foldables) rotate freely, since Android 16+ ignores orientation locks there. On them Ana shows the **same phone layout in a centred column**, at most about 480 dp wide, with the ground colour on both sides, in portrait and landscape alike. Pages taller than the screen scroll; Countdown, Sitting, Paused and Complete follow the same fit rules as large text (3b). No separate large-screen layouts.

Theme follows the system setting (dark or light). There is no theme switch in Ana.

**Motion and finish (owner, 1 Dec 2026).** Quiet, never showy, and all of it off when the phone asks for reduced motion
(animations off):
- Screens fade into each other in a quarter of a second (Timer → Countdown → Sitting → Complete, and every page).
- Complete: the ring closes and the ✓ draws itself, then the minutes count up to the real number in about 0.7 s.
- Buttons sink a little when pressed and spring back, instead of Android's grey ripple (timer buttons, Save, sound sets,
  countdown lengths).
- The last used timer button: a gold edge with a soft gold glow around it; the others a fine 1 dp line.
- Every number uses tabular figures, so a running time never shifts left and right.
- Full screens have a faint warm light from the top fading into the ground colour, so dark is not a flat black.
- All line icons share one stroke weight (1.7 dp), whatever their size.

| Token | Dark | Light |
|---|---|---|
| ground | `#0F1115` | `#F5F2EA` |
| card | `#1A1D23` | `#FFFFFF` |
| line | `#2A2E36` | `#E2DCCD` |
| text | `#E8E6E1` | `#1F1D18` |
| muted | `#9AA0A6` | `#6B665B` |
| gold (icons, fills) | `#E0B872` | `#A67C2E` |
| gold text (words and small numbers in gold) | `#E0B872` | `#86631F` |
| selected fill | `#1E1A12` | `#FBF3E0` |
| warning words (DND line, Drive status, errors) | `#F0A04B` | `#A9520E` |

Every text colour reaches at least 4.5:1 against the ground and cards it sits on (WCAG AA); checked 1 Dec 2026, when the light theme's orange (1.9:1) and gold text (4.4:1) were darkened. The orange banners keep their dark fill in both themes.

**Page titles**: every screen reached with ‹ Back shares one header row: ‹, then the page name at 18 sp, and at most one icon button on the right (History's calendar). Stats `Stats` / `สถิติ`, History and the one-day view `History` / `ประวัติ`, Settings `Settings` / `ตั้งค่า`, About `About` / `เกี่ยวกับ`. The Timer, Countdown, Sitting, Paused and Complete have no title: they are the main screen and the sit itself.

**Countdown, Sitting and Paused follow the phone's theme too** (owner, 1 Dec 2026; they were dark in both themes before). In light they use the light tokens, kept quiet: ground `#F5F2EA`, ring `#C9AE78` on `#ECE6D8`, time `#7D776B`, the countdown ring and ▶ in light gold `#A67C2E`. Sitting still dims the screen after 10 seconds. Sitting and Paused use Countdown's colours, as bright (owner, 1 Dec 2026: the screen itself dims 10 s into a sit, so the colours need not): the gold ring on its track, the time in the text colour, `/ 20 min` in grey, on the same ground. Font: IBM Plex Sans + IBM Plex Sans Thai.

## 3b. Large text (up to 200%)

Ana follows the phone's font size up to **200%** and must never break: no text cut off, no "…", no overlap, nothing pushed off the screen. Design boards at 200% (Thai, the taller script): Timer, Complete, Stats (whole page), Settings.

General rules
- **Change only what no longer fits, only when it no longer fits.** A layout switches (tiles stack, a button moves under its row, a value drops under its label) when its content does not fit at the current size, not at a fixed percentage. At 100–130% everyone sees the normal layout. Known switches around 150%: Complete tiles, the Drive account row, the Time sat labels, the Alarm volume row.
- All text is in `sp` and scales fully. Icons, rings, charts' drawing and touch targets are in `dp` and stay the same size. Every touch target is at least 48 dp, and grows with its text.
- Text never sits in a fixed-height box. Rows grow; long text wraps onto the next line. Thai is never truncated.
- A row with a label and a value (`Alarm volume 80% ›`, Countdown title and `sec`) lets the value drop under the label when they no longer fit side by side.
- Every screen that can grow scrolls. Only Countdown, Sitting, Paused and Complete must fit on one screen without scrolling.
- **Big numbers grow, with a ceiling** that keeps them inside their shape: Timer buttons 54 → at most 64 sp; Countdown digit 112 and Complete minutes 120 do not grow (already the largest text); time left on Sitting and Paused 64 → at most 80 sp; the streak on the Timer grows fully.

Per screen
- **Timer**: buttons keep 112 dp height and two columns; the page scrolls when buttons, banner and `min` no longer fit. Banners stack: title, line, then a full-width button.
- **Countdown, Sitting, Paused**: one centred group; nothing else on screen, so 200% fits.
- **Complete**: the two tiles stack one above the other; the check circle and spacing shrink a little so Save stays on screen.
- **Stats**: the four tiles become one column. The calendar keeps seven columns (date circles 30 → 42 dp, numbers up to 24 sp). Chart drawings keep their size; their labels grow and are thinned out so they never collide: Time sat keeps its bar widths and names every second or third bar, its axis numbers grow and the column for them widens, and Day · Week · Month wrap under the title when they no longer fit beside it; Year keeps its dot size and names every third month; How long you sit shows every other duration under the bars and drops the counts above them (TalkBack still reads them); the dial's hour numbers grow to at most 16 sp, and from the size where the in-between numbers (2, 4, 8 …) would collide only 0 · 6 · 12 · 18 stay. Time sat puts the date above the total. Records rows stack: name, date, then the value on its own line at the right. Board: 5 · Stats, text 200% (whole page).
- **History**: date headers and rows grow; the time and minutes wrap above the bin when the row is too narrow; the bin stays at the end.
- **Settings**: the Drive account and its email wrap (an email may break anywhere); Disconnect moves under the account as a full-width button. All cards grow and the page scrolls.
- **Delete all history, Edit timer button (sheets)**: the sheet grows up to the full screen and scrolls inside; the hold button stays visible at the bottom.
- **About**: scrolls.
- **Quick Settings tile**: drawn by Android, which handles its own text size.

## 3c. TalkBack and Switch Access

With TalkBack on, touching the screen only reads what is under the finger; a double tap presses the item that was read. A finger held on a button never reaches Ana, and a blind user cannot see a ring fill, so the hold buttons need another way in. The aim: everything a sighted user can do, a TalkBack or Switch Access user can do the same way in spirit, and **nothing changes for anyone using touch**.

- **Hold buttons become a two-step confirm, for accessibility clicks only.** ■ (end early), Discard, the History bin and Delete all history:
  1. First activation: the red ring fills to half and TalkBack says, for example, `Double tap again to delete` / `แตะสองครั้งอีกครั้งเพื่อลบ` (`… to end` / `… เพื่อจบ` for ■, `… to discard` / `… เพื่อไม่บันทึก` for Discard).
  2. A second activation within 5 s does the action. After 5 s, or if focus moves elsewhere, the button returns to normal and nothing happens; TalkBack says `Cancelled` / `ยกเลิก`.
  - This is tied to the click that an accessibility service sends (`performAccessibilityAction`), never to finger touches. A touch on the screen always follows the hold rule, so touch users are not affected, and Ana never guesses from which services are switched on (password managers also run accessibility services).
- **Long-press on a timer button** (edit its value) is offered as the custom action `Edit` / `แก้ไข` in TalkBack's actions menu. In the sheet, − and + work with single activations.
- **What TalkBack says, and only that:**
  - Timer buttons: `20 minutes, start` / `20 นาที เริ่ม`. Banners are read in full with their button.
  - Countdown: `Countdown, 10 seconds` once on arrival; the numbers are not read every second (the ticks are heard).
  - Sitting: nothing is announced (silence is the point). Touching the time reads `10 minutes 42 seconds left of 20`.
  - Paused: `Paused, 10 minutes left` / `หยุดชั่วคราว เหลือ 10 นาที` on arrival.
  - Complete: `20 minutes. Save or Discard` / `20 นาที บันทึก หรือ ไม่บันทึก` on arrival; tiles read as `12 day streak, plus 1` and `186 total hours, plus 20 minutes`.
- **Charts are read as one short summary each**, since the pictures cannot be heard:
  - Calendar: the month line, then each day `27 November, 30 minutes` (days without a sit: `27 November, no sit`).
  - Time sat: one item, `Time sat by week, 8 Sep to 30 Nov 2026: 34 hours in all. 30 Nov – 6 Dec 2026: 2 h 30 min`, with the actions `Earlier` and `Later` (a screen of bars at a time).
  - Year: the header line, `Year 2569: 212 of 331 days, 186 hours`; the dots themselves are not read one by one.
  - When you sit: the dial is one element; its numbers, sun, moon, clouds and stars are decoration and are skipped. It reads `When you sit: most often 05:00–06:00, then 21:00–22:00` / `ช่วงเวลาที่นั่ง: บ่อยที่สุด 05:00–06:00 รองลงมา 21:00–22:00`. The busiest hour always; a second hour only if it has at least half as many sits and is at least 2 hours away; 24-hour times, the same as the dial. With no sits: `No sits yet` / `ยังไม่มีรอบนั่ง`.
  - How long you sit: `Most often 20 minutes, 48 sits; then 30 minutes, 21 sits`.
  - Time sat, all of it: `186 hours since 3 March 2025`. The total up to a chosen date (the drag) is not offered by voice; accepted.
- Ana is tested with a real TalkBack user before release where possible.

## 4. Alerts

| Moment | Sound |
|---|---|
| Countdown, each second | tick |
| Second 0, sit begins | start |
| While sitting | silent |
| Time is up | end: about 4 s of strikes, then the last note rings out to silence (Bell about 13 s in all, Marimba 9 s, Beep 4 s) |

**Sound only, always on.** Ana has no vibration anywhere (alerts, taps or holds) and no silent mode. Android gives an app no way to check that vibration will really happen (the system's alarm vibration setting cannot be read, and a vibration request reports nothing back), so a vibrate mode could fail silently: the sit ends and the user feels nothing. Sound is the one channel Ana can check before every sit, so it is the only one. The cost, accepted on purpose: Ana does not suit places where no sound is allowed (alarm-stream sound also plays through the speaker when headphones are connected).

- Three sound sets, each with `tick`, `start` and `end`: **Bell** (default), **Beep**, **Marimba**. All share one pitch plan (tick A5, start A5 + E6), so they feel like one family.
- **Sound quality (version 2, owner, 1 Dec 2026)**, made by `design/sounds/generate.py`: every sound rings out to silence
  (about −60 dB) instead of being cut while it still rings; the three sets are matched by loudness as heard on a phone
  speaker (weighted toward 1–4 kHz, within 1 dB of each other), with a soft limiter so nothing distorts; the bell has a
  soft strike and slowly beating partial pairs, like a struck bowl; the marimba has a mallet tap, bar overtones at 4× and
  10× and a resonator swell. End sounds play through `MediaPlayer` (in a sit and in the preview), never `SoundPool`.
  The app carries them as Ogg Vorbis (`design/sounds/install.sh`, about 0.3 MB for all nine instead of 3.5 MB of WAV);
  the WAV masters stay in `design/sounds`.
- Tapping a sound set selects it and plays tick → start → end at once. There is no separate preview row. Tapping another set (or leaving Settings, or starting a sit) stops the preview at once, so two previews never overlap.
- Sounds use `AudioAttributes.USAGE_ALARM`. Ana never changes the user's Do Not Disturb or system volumes, and its alert still rings through silent mode and through Do Not Disturb that allows alarms (Android's default).
- **Other audio** (music, podcasts, other apps): Ana's sounds simply play on top, in every case. Ana takes no audio focus, never pauses or lowers other apps, and is never lowered by them on purpose. If other audio is loud enough to cover the end bell, that is the user's own setup (outside what Ana can check before a sit; see below).
- **Volume**: Ana has no volume slider of its own. Its sounds play at the phone's alarm volume. The Alert card shows one row, `⏰ Alarm volume 80% ›`; tapping it shows the system alarm volume slider for the user to adjust. One volume only, so a sound can never end up quietly multiplied down (for example 10% × 10% = 1%).
- **Alarm volume at 0**: when the phone's alarm volume is 0 the Timer shows an orange banner: `Alarm volume is 0 · You will not hear the bell.` with a **Volume up** button. It cannot be dismissed. **Volume up** is the one place Ana changes a system setting, and only because the user asked: it raises the alarm volume to about 50%, shows the system volume slider, plays the start sound once, and the banner goes away. If the phone refuses (for example in total-silence mode), it opens the system sound settings instead. Starting a sit is never blocked.
- **Do Not Disturb that blocks alarms**: when the phone is in total-silence DND, or the user's DND rule does not allow alarms, the Timer shows the same kind of orange banner (and **only this one**: while DND blocks alarms, Android also reports the alarm volume as 0, so the Alarm volume banner is not shown then), `Do Not Disturb blocks alarms · You will not hear the bell.`, with an **Open settings** button that opens the system DND settings. Ana does not change DND itself. The banner cannot be dismissed and goes away once alarms can sound. Starting a sit is never blocked.
- **What Ana can promise, and Android's limits.** Android gives an app like Ana exactly one way to ring through silent mode and Do Not Disturb: the **alarm** channel, the same one the phone's own Clock app uses. Ana uses it. Above that, the user's Do Not Disturb always wins, for every app: a mode that blocks alarms (total silence, or alarms switched off) silences Ana just as it silences the phone's own morning alarm. Sounds that break through every mode are reserved for the system (for example emergency alerts); no ordinary app can ask for them, with or without a permission. Android also does not let an app read the user's Do Not Disturb schedules (including Bedtime), so Ana cannot know ahead of time that a mode will start during a sit.
  - **Before the sit**: everything that would silence the end bell and that Android lets an app read shows a banner on the Timer: alarm volume 0, and a Do Not Disturb mode that blocks alarms. Reading the DND alarm policy without extra permissions works (prototype, 30 Nov 2026, Alarms switched off in Do Not Disturb showed the banner) on a Samsung phone and on a Nothing Phone with Android's newer Modes screen. With alarms blocked, a 1-minute sit ended without the bell and Complete showed the orange line, as designed. Samsung's alarm volume cannot go below 1, so the volume-0 banner never shows there; it stays for makers that allow 0. A very low but non-zero alarm volume gets no warning (owner's decision).
  - **During the sit**: if a mode that blocks alarms starts on its own (a schedule) or is switched on, Ana cannot warn the user, who is sitting with eyes closed. At the end the screen still turns on and shows Complete as usual, with one orange line under the minutes: `Do Not Disturb silenced the end bell` / `โหมดห้ามรบกวนปิดเสียงจบไว้`, so the user knows why nothing rang and can adjust their own schedule.
  - Ana does not fall back to the media channel and does not flash the screen; both were considered and declined.
- Countdown: 5 · 10 · 15 · 20 s, default 10.

Sound files and their generator: `design/sounds/`.

## 4b. Leaving the app during a session

| Event | Countdown | Sitting |
|---|---|---|
| Screen turns off, phone locked | continues | continues |
| Notification shade pulled down | continues | continues |
| Home, switch to another app, answer a call | new sit: **cancelled**, nothing saved, Timer on return (the user has given up the sit); countdown after ▶: back to Paused | **pauses** |
| User closes Ana (swipes it away from recent apps) | session discarded | **session discarded: never saved, not even in History** |
| Android stops Ana in the background on its own (the phone keeps running) | new sit: discarded, Ana opens on the Timer; countdown after ▶: back to Paused | **the sit goes on**: the exact alarm left with Android brings Ana back at the end and the bell rings on time (the phone's uptime clock kept counting). Complete waits, pending, until the user opens Ana: Android does not let an app it closed open its own screen, and an alarm-clock alarm did not open it either on the owner's Samsung and Nothing Phone (tried 1 Dec 2026, removed: it also showed as a next alarm). Rare in practice: a foreground service is seldom closed (a 120-min sit on Samsung was never interrupted). Test builds have a *Simulate Android closing Ana* button to try this |
| Phone shuts down or restarts (battery empty, crash) | new sit: discarded, Ana opens on the Timer; countdown after ▶: back to Paused | state kept, **Paused** the next time the user opens Ana |

- Paused time is never counted.
- After a restart Ana does not open by itself: the user may no longer be sitting. Time while the phone was off is not counted; the Paused screen shows the time left at the moment it went off. A sit waiting for Save or Discard also survives a restart and Complete shows on the next open.
- Coming back shows the **Paused** screen: the frozen ring and time left (the time fades slowly in and out, 100% → 30% → 100% over 2 s, so paused never looks like running; it holds still when the system asks for reduced motion), a gold ▶ in the same place as ⏸, and the same ■ (hold to end). The user can also pause on purpose with ⏸. Ana never resumes on its own. Tapping ▶ runs the full countdown from Settings (5 · 10 · 15 · 20 s) with its ticks, then the start sound, and the sit continues from where it stopped.
- **No notifications.** Ana never asks for the notification permission and posts no reminders (not while sitting, paused, or waiting for Save or Discard). Ana is used in one go: open, sit, save, close; whatever is left is decided the next time it opens. Bells do not depend on notifications. On Android 12 and below the system itself still shows a small ongoing notification while the foreground service runs; Ana cannot hide it.
- A foreground service keeps the session alive with the screen off, and an exact alarm (`USE_EXACT_ALARM`) backs up the end bell. A 120-minute sit on the owner's Samsung (prototype, 30 Nov 2026) rang on time with the dimmed screen on throughout; other makers are tried in closed testing.

## 5. Sessions and stats

- Every saved sit is stored with: unique id, start time (UTC) with time zone, planned seconds, actual seconds.
- Stored in real seconds. Shown in whole minutes, rounded down. Totals are summed in seconds before rounding.
- A sit is either saved or never existed. There is no "not counted" state: every saved sit counts in every stat.
- Every destructive action uses the same 2-second hold: Discard, Delete in History, Delete all history. Saving and everything else act on a tap.
- A day is a normal calendar day in the local time zone. A streak breaks when a day is missed.
- **Today is not missed until it is over.** With sits up to yesterday, the streak shows its full count all day (Timer, Stats, Complete `12 (+1)`) and drops to 0 only after a whole day passes with no sit. No warning, colour change or reminder that a streak is at risk.
- **A sit belongs to the day its countdown started**: the local date at the moment the user tapped a number (or the Quick Settings tile) and the first countdown began. A sit tapped at 23:59:55 with a 10-second countdown counts on that day, even though sitting begins at 00:00:05. A sit from 23:50 to 00:20 counts on the first day. Pauses and the countdown after a resume do not change it.
- The stored start time is this same moment, so the calendar, the streak, History and the **When you sit** dial all use one time. The minutes sat are still measured only from second 0 and exclude the countdown and pauses.
- **Delete all history** clears history on all devices. Settings are kept.

## 6. Google Drive sync

- No account of our own. The user connects a Google account in Settings. Data lives in that account's Drive **app data folder** (`drive.appdata` scope), hidden from the user's files.
- **One file only** in the app data folder: `ana.json`. It is always rewritten in place, never copied, so Drive never collects old files however often the user deletes. It holds:
  - `logbookId` and `resetAt` (see Delete all history below)
  - `sessions`: saved sits
  - `deleted`: id-only markers for sits deleted one by one
  - `settings`: countdown length, last used duration, the ten timer button values
- Sync is automatic and two-way: after a sit, on app open, when the network returns, and on pull-to-refresh in Stats and History. There is no Sync now button.
- Merge is by session id. Saved sits never change, so merging is a union. A sit deleted one by one leaves an id-only marker in `deleted` so other devices drop it too.
- **Delete all history** writes a new `logbookId` and `resetAt` (the moment of the delete) into the same `ana.json`, and empties `sessions` and `deleted`. Rule on every device, including one that was offline: **a sit that started before `resetAt` is removed; a sit that started after it is kept** and moved into the new logbook. A device that deleted while offline reads Drive first when it reconnects, so sits another device saved after the delete survive. Clocks far out of step can misplace a sit started within minutes of the delete; this is accepted.
- Markers in `deleted` older than `resetAt` are dropped at each reset, so the file stays small.
- **Wording: Ana says "sync" (ซิงค์) to the user**, unlike Canny Grind, which says "backup": Ana really syncs both ways between several devices, while Canny Grind keeps a one-way copy. Decided by the owner.
- **Core rule: the history in Ana belongs to the connected account. When the user disconnects, the history leaves the app and stays in that account's Drive.** No questions are ever asked.
  - **Connect** with history in the app (never connected before, or sat after a Disconnect): it is uploaded and merged into Drive.
  - **Connect** with an empty app: the account's history is downloaded.
  - **Disconnect**: Ana syncs first, then clears the history from the app; the app is empty afterwards. Under the button: `If you disconnect, your history moves to your Drive. Connect again to bring it back.` If there are unsynced sits and no network (or the sign-in has expired), Disconnect is hidden until they have synced, so nothing can be lost.
  - Because a Disconnect always empties the app, one account's history can never end up in another account. A shared tablet keeps each person's history apart. A person who moves to a new account starts it empty; the old history stays in the old account's Drive.
  - `resetAt` applies only to sits that were synced with that logbook. Ana remembers the `logbookId` it last synced; sits that never belonged to it are uploaded whole.
- A pending sit (Complete not yet decided) blocks the rest of the app, so it can never be lost through a Disconnect.
- Pending sits are not synced until saved.
- **Drive card**: one layout for every state, so only the words, colours and button change (boards 6, 6b–6d):
  1. Identity row: a 36 dp circle (the account's initial, or a phone icon when not connected), a title (the email, or `Not connected`), and one status line in the form **state · consequence**.
  2. At most one full-width 48 dp button: gold for the action the user needs, quiet (outlined) for Disconnect.
  3. At most one grey note with an ⓘ.
  The status marks (✓ synced, ⚠ signed out, a crossed-out cloud for offline) are drawn as icons, not typed: the font has
  no such glyphs and the phone would show other signs or coloured emoji.

  | State | Title | Status line | Button | Note |
  |---|---|---|---|---|
  | Not connected | `Not connected` | `Sits are only on this phone` (grey) | gold **Connect** | `Keep your sits safe and in sync in your own Drive` |
  | Connected | email | `✓ Synced · 05:52` (grey) | quiet **Disconnect** | `If you disconnect, your history moves to your Drive. Connect again to bring it back.` (owner, 1 Dec 2026: reads as what Disconnect would do, not as the current state) |
  | Signed out (access expired or revoked) | email | `⚠ Signed out · 2 sits not synced` (warning colour) | gold **Reconnect** | none |
  | Offline with unsynced sits | email | `☁ Offline · 2 sits not synced` (warning colour) | none | none |

  - Disconnect is not offered while signed out or offline with unsynced sits, because it must sync first; it comes back once the sits have synced. If Reconnect fails for good (for example the Google account was deleted), Disconnect comes back after the failed attempt with a warning that the sits not yet synced will be lost, so the user is never stuck.
  - When everything is synced, `· 2 sits not synced` is left out (`⚠ Signed out`); offline with everything synced shows the normal Connected state.
  - Long emails wrap; they are never cut with `…`.
- **Alert settings (sound set, volume) are local to each device** and never synced.

## 7. Brand

- Name: **Ana**. Store title: **Ana · Meditation Timer**. Launcher label: **Ana**.
- Logo: a gold ring (`#E0B872`), cut cleanly between 11 and 12 o'clock, with **ana** in lowercase gold, centered in the ring.
- The logo is also the app icon and the splash icon.
- The splash screen and the logo inside Ana follow the system theme: gold `#E0B872` on `#0F1115` in dark, gold `#A67C2E` on `#F5F2EA` in light.
- The launcher icon is one fixed design and **always has a dark background** (`#0F1115`) with the gold ring and **ana** (`#E0B872`), whatever the system theme. On Android 13+ a one-colour themed icon is also provided, so the launcher can tint it to match the user's wallpaper.

## 8. Release

- **Minimum Android 10** (API 29), the first version with a system-wide dark theme, which Ana follows. Below Android 13:
  - Language follows the phone's language; picking a language for Ana alone needs Android 13+. Ana still has no language menu of its own.
  - The end bell's exact alarm uses `SCHEDULE_EXACT_ALARM` on Android 12 (granted by default; if the user turned it off, the foreground service alone keeps time) and needs no permission on Android 10–11.
  - Splash uses the AndroidX SplashScreen library. The one-colour themed icon simply does not appear.
- **No permission prompts** (owner, 1 Dec 2026): Ana asks for nothing at install or first start. The end bell's exact alarm
  uses `USE_EXACT_ALARM` (Android 13+), which Android grants to alarm and timer apps at install. Reliability comes first:
  the bell must ring even when Android has closed Ana, and an inexact alarm can be held back by minutes in Doze, not
  seconds. If Google Play refuses `USE_EXACT_ALARM` for Ana, the fallback is `SCHEDULE_EXACT_ALARM`, asked once in plain
  words at the first sit, never a permissions screen; without it the foreground service alone keeps time.
- Application ID: **`com.cannygrind.ana`** (permanent once published).
- Google Play, free. Privacy policy: `docs/privacy.md` in this repository (English and Thai), published as an ordinary web page at https://trinsitw.github.io/ana-meditation-timer/privacy.html (GitHub Pages, built from that file by `.github/workflows/privacy-page.yml`, with a short home page at `/ana-meditation-timer/` for the OAuth consent screen) and linked from the store and from About. Data safety form: sits collected only into the user's own Drive, optional, not shared.
- **Website `cannygrind.com/ana/`** (owner, 1 Dec 2026), in the studio's site repository `trinsitw/cannygrind-site`
  (plain HTML and CSS, no JavaScript, Firebase Hosting, live deploy by the owner's hand):
  - English at `/ana/` and Thai at `/ana/th/`, each with the Manual and FAQ copied word for word from `docs/help`
    (`/ana/manual/`, `/ana/faq/`, `/ana/th/manual/`, `/ana/th/faq/`). IBM Plex Sans Thai is self-hosted for Thai.
  - The studio site's layout and fonts, in Ana's colours (section 3 tokens), so both apps read as one studio.
  - The official Google Play badge links to the Play page now, though Ana is still in closed testing.
  - The privacy policy link stays on GitHub Pages (above); it does not move to cannygrind.com.
  - `cannygrind.com/` keeps redirecting to Canny Grind's page.
- **No crash reporting** and no other telemetry, confirmed by the owner. A crash is known only if a user writes in.
- **Android Auto Backup is off**, for both cloud backup and device-to-device transfer (`allowBackup=false`, plus `dataExtractionRules` excluding everything on Android 12+). The only backup is the Google Drive sync the user chooses, so a reinstall can never bring back history that was disconnected or deleted. A user who never connects Drive starts empty on a new phone (sync scenario 1).
- **No export or import of files** (owner, 1 Dec 2026). Ana stays simple: many users are older and not at ease with files. The safe way to keep history is Drive, which a family member can connect once for them.
- Google OAuth set-up (Cloud project of Ana's own, consent screen in production, one Android client per signing certificate, Play's **deployment** certificate): see `docs/google-drive-setup.md`, learned from Canny Grind.
- The app never asks the user for anything: no review prompts, no donations, no sign-ups.

## 9. Still to decide

Code starts only when the owner says so.

Nothing open. The light theme of screens other than the Timer is not drawn on purpose: it uses the colour tokens in section 3.
