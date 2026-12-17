# Ana · Build plan for the real app

The prototype on the `prototype` branch is thrown away. The real app is built again on `main`, stage by stage, from
`docs/design.md` (what), `docs/test-cases.md` (what correct looks like) and this file (in what order).

## Rules for every stage

1. **Before code:** list questions and **[Open]** items that touch the stage; the owner answers first.
2. **Tests first:** write the stage's test groups, see them fail, then build until they pass.
3. **Regression gate:** the whole suite passes before a stage is called done.
4. **On real phones:** at the end of each stage, the stage's [Device] checks from `test-cases.md` section 15 run on the
   owner's phones (Samsung, Nothing Phone, plus the extra phones once we have them), with a signed test APK. The APK that
   is sent is the one that was checked (its contents and version), not a different build.
5. **The owner says "จัดไป"** before the next stage starts. A design change found on a phone goes into `design.md`
   (and the boards) first, then the code.
6. Exact scope: only what the documents say. Ideas go to the owner as one line and wait.

## Stack and structure

- Kotlin, Jetpack Compose, Material 3 only where it helps; minimum Android 10, target the current SDK.
- Same toolchain as Canny Grind (known to build here): Gradle, AGP, Kotlin and Compose versions of its
  `gradle/libs.versions.toml`, Maven Central through Google's mirror in this environment.
- Modules: **`core`** (pure Kotlin: rules, stats, sync merge; no Android) and **`app`** (screens, service, storage, Drive).
- Storage: Room (sits, deleted markers, pending sit, paused sit), DataStore for settings.
- Package `com.cannygrind.ana`; a shared test key in `keystore/` for test builds (its SHA-1 goes into the Drive OAuth
  client); release bundles signed by the upload key from GitHub secrets, never in the repository.
- Tests: JUnit for `core` with the golden fixture; Robolectric for screens and the service; the manual checklist.
- Fonts: IBM Plex Sans and IBM Plex Sans Thai (OFL) bundled.

## Stage 0 · Project and the riskiest check (about 1 session)

- Project, modules, CI build of a test APK, theme tokens (dark and light), strings EN/TH, help assets, app icon.
- **Battery spike first** (`spikes/battery-test`): a bare foreground-service timer that rings after 120 min with the
  screen off, on the owner's Samsung and Nothing Phone (the only phones available; other makers wait for closed testing
  in Stage 7). This answers **O-1** before anything is built on it.
- Done when: the empty app installs; the spike result is written into `design.md`.
- **Status (30 Nov 2026):** done. Project with `core` and `app`, CI (`.github/workflows/build.yml`), dark and light tokens,
  IBM Plex Sans Thai (its Latin letters serve English too), the logo icon from `tools/make_icon.py`, splash, EN/TH,
  help texts copied from `docs/help` at build time, Android backup off, test key `keystore/test.keystore`.
  O-1: the owner's 120-minute sit on Samsung (prototype) rang on time; the owner chose to go on without more Stage 0 runs.

## Stage 1 · The sit (groups S, L, A, E-01 to E-06)

- `core`: the sit state machine (Idle, Countdown, Sitting, Paused, Complete) driven by an injected clock.
- Foreground service, CPU wake lock, exact alarm backup for the end bell, `USAGE_ALARM` sounds.
- Countdown, Sitting, Paused, Complete screens; dimming; OLED drift; over the lock screen at the end.
- Room storage for saved sits, so Save keeps them for good (moved here from Stage 2); the day of a sit and the streak
  for Complete's tiles. A minimal Timer (ten default buttons) and Settings (alert sound, countdown) to drive the sit.
- Test builds only: *Simulate Android closing Ana* (kills the process the way Android does) for L-07.
- Leaving the app pauses; swipe-away discards; restart restores Paused or Complete.
- Banners: alarm volume 0, DND blocks alarms; the DND line on Complete.
- Done when: groups S, L, A pass; L-10, L-13, A-08 to A-10 pass on the phones.
- **Status (1 Dec 2026): done, version 0.1.4.** Automated: 30 tests pass (23 rules in core, 7 on Android). On the owner's
  Samsung and Nothing Phone: screen off to the end (bell, Complete over the lock screen, back to the lock screen after
  Save); DND blocking alarms (one banner, the orange line on Complete); leaving Ana (countdown cancelled, sit paused);
  Save raises the streak; L-07 (*Simulate Android closing Ana*): the bell rings on time and finishes, Complete waits
  until Ana is opened. Found and fixed on the phones: the end bell fell silent when Ana had just been started by the
  backup alarm (sounds not loaded, player not held, service stopped too early). An alarm-clock alarm to open the screen
  was tried and removed (it did not open it on either phone).

## Stage 2 · Saving and History (groups E, D, H, T)

- (Room storage, the pending sit, Save and Discard and the under-a-minute rule moved to Stage 1, owner 30 Nov 2026.)
- Timer screen with custom buttons; History with hold-to-delete, Go to a date, the one-day view.
- Done when: E, D, H, T pass.
- **Status (1 Dec 2026): done, versions 0.2.0 and 0.2.1.** Automated: 50 tests pass (36 in core, 14 on Android, including the
  upgrade of Stage 1's database). On the owner's Nothing Phone and Samsung all seven checks pass: editing a button (45 → 48, no
  countdown), hold to repeat and the 1–240 limits, Reset timer buttons, History order with the sits from 0.1.x, the bin
  (a short tap does nothing, a 2-second hold deletes and the streak follows), Go to a date (jump, gold glow, only days
  with a sit), Thai dates (`27 พ.ย. 2569`). The one-day view waits for Stats' calendar (Stage 3). 0.2.1: Complete's tiles show what the sit adds in brackets,
  `(+1)` and `(+20 min)` (owner).

## Stage 3 · Stats (groups G, ST)

- All stats as pure functions in `core`, checked by the golden fixture **in full** before any chart is drawn.
- Stats screen in the documented order, empty state, Thai dates.
- Done when: G and ST pass; the owner reads the stats of their own sits on the phone.
- **Status (1 Dec 2026): versions 0.3.0 to 0.3.3.** Every number of group G checked against the golden fixture in core;
  the Stats screen tested for order, the one-day view, browsing, the empty state and Thai (ST-01 to ST-04, ST-09,
  ST-10). How long you sit: eleven fixed bars, the default timer values and 240 (owner), over a ruler with the minutes at
  each edge (owner chose it from two previews). 0.3.3 counts How long you sit by minutes sat (owner). The owner read Stats on the phone
  and found it fine (1 Dec 2026).

## Stage 4 · Settings, help, accessibility, look (groups SE, X)

- Settings (alert, countdown, reset buttons, Manual, FAQ, About, Delete all history, the Drive card's static states).
- Large text up to 200 %, TalkBack two-step confirm and spoken summaries, tablets, light theme, splash.
- Done when: SE and X pass; X-02, X-03 and the TalkBack walk-through pass on a phone.
- **Status (1 Dec 2026): done, versions 0.4.0 to 0.4.2.** Settings complete (Drive card in its Not connected state, Connect comes in
  Stage 5; Reset timer buttons; Manual and FAQ read from docs/help; About; Open-source licenses; Delete all history with
  its 2-second hold). TalkBack: the two-step confirm on every hold button, the spoken phrases on Countdown, Paused,
  Complete and Sitting's time, one summary per chart. Large text: big numbers capped, Complete's and Stats' tiles stack,
  chart labels thin out, the dial keeps 0 6 12 18, History and Records rows wrap; checked in Thai at 200 % by picture.
  Tablets: the phone layout in a centred column of at most 480 dp. Tests: SE-02, SE-03, SE-05, SE-06, X-04, X-07 and the
  core rules (two-step, help reader, spoken summaries). 0.4.1: FAQ laid out like the Manual. 0.4.2: Countdown, Sitting
  and Paused follow the phone's theme (owner). **Done: the owner passed Stage 4 on the phones (1 Dec 2026).**

## Stage 5 · Google Drive sync (group Y)

- Owner first: the Cloud project of Ana's own and the OAuth clients (`docs/google-drive-setup.md`).
- `core`: merge by id, `deleted` markers, `logbookId` / `resetAt`, the connected-account rule, all with a fake Drive.
- `app`: AuthorizationClient, Drive REST, automatic sync moments, the four Drive card states, 401 retry, error codes.
- Done when: Y passes; Drive end to end passes with the test build **and** a Play internal-testing build.
- **Status (1 Dec 2026): done with the test build, versions 0.5.0 to 0.6.0.**
  Core: the sync rules with a fake Drive, all of group Y's logic (union, markers, Delete all with resetAt from offline,
  a sit that never belonged uploaded whole, disconnect, settings where the last change wins, the four card states).
  App: Google Identity's AuthorizationClient with `drive.appdata` only, Drive REST for the one `ana.json`, the 401 retry,
  sync after a sit, on app open, when the network returns and on pull-to-refresh, the Drive card's four states, Delete
  all shows the account when connected. Settings sync: the last change wins (owner).
  The owner's Cloud project `canny-grind-ana`: Drive API on, consent screen in Testing with `drive.appdata` only
  (a non-sensitive scope), the test builds' Android client. On the Nothing Phone with 0.6.0 (1 Dec 2026): Connect works,
  and an empty app downloads the history from Drive (Y-02).
  Then on the Samsung and the Nothing Phone, one account, all eight checks passed (1 Dec 2026): two devices merge,
  a new sit reaches the other, a delete reaches the other, offline shows `Offline · 1 sits not synced` without
  Disconnect and syncs on its own when the network returns, a timer button change syncs, Disconnect empties the app and
  Connect brings the history back, removed access shows Signed out and Reconnect works, Delete all shows this phone and
  the Drive account and empties the other device. The Play build passed too (1 Dec 2026); left for Stage 7: the consent
  screen in production.

## Stage 6 · Quick Settings tile (group Q)

- The five tile states; tapping starts the last duration or opens the current screen.
- Done when: Q passes on the phones.
- **Status (1 Dec 2026): done, version 0.6.0.** Core: the five tile states (Q-01). App: the tile redraws when the sit
  changes and every second while the clock runs; a tap starts the last used duration when nothing is going on, or opens
  the sit's screen; Android asks to unlock first. **Done: all six tile checks passed on the owner's phone (1 Dec 2026).**

## Stage 7 · Release

- **Status (17 Dec 2026): Ana is live on Google Play** (production, 0.8.6 (37)). Stage 7 done: the owner approved the
  production release. https://play.google.com/store/apps/details?id=com.cannygrind.ana
- **16 Dec 2026: applied for production access** after the closed test; answers in `docs/play-console.md`
  section 10. Waiting for Google's decision (by email).
- **4 Dec 2026: 0.8.6 (37) on the closed track; store screenshots 05 and 08 replaced** (History day totals,
  durations without a zero part). Website live with the same pictures and the Google Play badge fix.
- **3 Dec 2026: 0.8.3 (34) on the closed track; the store listing updated** (แอปจับเวลานั่งสมาธิ, new feature
  graphic, screenshots 05–08, website cannygrind.com/ana/). Waiting for the 14 days with the testers.
- **3 Dec 2026: 0.8.3 (34) checked by the owner on the phone** (History headers with the day name). The website shows the
  new screens (nine pictures, versioned addresses).
- **Status (2 Dec 2026): 0.8.1 (32) on the closed track**, the store listing updated (กริ่ง, Time sat by day, week or
  month, new screenshots 05–07), testers being recruited through the Google Group. Website live at
  cannygrind.com/ana/. Next: the 14 days with the testers, then apply for production.
- **1 Dec 2026: closed testing live.** Store listing (EN/TH), every App content form, the testers' Google Group
  `ana-testers@googlegroups.com` and the consent screen *In production* are done (`docs/play-console.md` section 9).
  0.6.9 (28) passed review on the closed track and installs from Play on both phones; a second Google account
  connects Drive. Samsung first showed "Can't download" for a while (Play still rolling the release out); it installed
  later. Next: recruit testers (check Dashboard → Closed testing → View tasks for the 12 testers / 14 days rule).
- Earlier the same day: internal testing started. The owner chose: Play name `Ana Meditation Timer`, the same Play
  account as Canny Grind, an upload key made in the session (`ana-upload.jks`, sent to the owner, not in the
  repository). The first bundle 0.6.9 (28) is signed with it; `docs/play-console.md` holds the steps and every answer.
  The owner installed 0.6.9 from the internal testing track and Connect to Google Drive works with the Play build
  (the second OAuth client `Ana (Play)`, from Play's deployment certificate). **Stage 5 is now complete**, including
  the Play build check.
- Earlier, on hold: The owner uses version 0.6.0 alone for a while first, to adjust the UI where daily use
  shows it. Open questions for when Stage 7 starts: the Play Console account and whether closed testing (12 testers,
  14 days) applies again; a new upload key of Ana's own in GitHub secrets; the Play title and category; the testers.

- Play listing (EN/TH) and screenshots from the real app; Data safety form (sits collected only into the user's own Drive, optional); privacy policy link.
- Closed testing is also the chance to try Ana on phones the owner does not have (Xiaomi, Oppo, Vivo, Realme): ask testers to run `spikes/battery-test` and send its report.
- Play's exact-alarm declaration: Ana is a timer app, so `USE_EXACT_ALARM` should be accepted; if refused, the fallback in
  `design.md` section 8.
- Auto Backup off check; open-source licenses screen; version and signing; internal testing, then closed testing as
  Google currently requires for new personal accounts; the whole manual checklist on every phone.
- Done when: the owner approves the production release.

## After each stage, the owner receives

- The signed test APK (checked: version, sounds, help files inside).
- What changed, what was tested and how, what was not tested, and the questions for the next stage.
