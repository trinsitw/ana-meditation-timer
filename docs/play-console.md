# Ana · Google Play Console, internal testing

The steps for the owner, with the answers to paste. Written 1 Dec 2026 for version 0.6.9 (version code 28).
Play changes its console often: where a screen differs, the answers stay the same.

## 1. Create the app

Play Console (the account that publishes Canny Grind) → **Create app**

| Field | Answer |
|---|---|
| App name | `Ana Meditation Timer` |
| Default language | English (United States) – Thai is added as a translation of the store listing later |
| App or game | App |
| Free or paid | Free (permanent: a free app can never become paid) |
| Declarations | Developer Program Policies ✓, US export laws ✓ |

## 2. Internal testing release

**Test and release → Testing → Internal testing**

1. **Testers** tab → Create email list `Ana owners` → your Gmail (and anyone else you want) → Save.
2. **Create new release**.
3. **App signing**: choose **Use a Google-generated key** (Play App Signing, the default). Google keeps the key
   that signs what Play installs; our upload key only proves the uploads come from us.
4. Upload `Ana-0.6.9.aab`.
5. Release name: `0.6.9 (28)`. Release notes (English):
   ```
   <en-US>
   First internal test: the timer, stats, history, Google Drive sync and the Quick Settings tile.
   </en-US>
   ```
6. **Next → Save → Send for review / Start rollout to Internal testing.**
7. Back on **Testers**: copy the **join link** and open it on the phone with the tester account.

## 3. Declarations Play asks for (because of Ana's permissions)

**Foreground service (special use)**, asked for `FOREGROUND_SERVICE_SPECIAL_USE`:
```
Ana is a meditation timer. When the user starts a sit, a foreground service keeps the timer and its end bell running
with the screen off, so the bell rings on time at the end of the sit, which is the app's core function. The service
runs only during a sit the user started, and stops when the sit ends, is paused or is cancelled. It shows nothing else
and does no other work.
```
If Play asks for a video: a 20–30 s screen recording: tap 5 on the Timer, the countdown, the sit, the screen turned
off, the bell and the Complete screen.

**Exact alarms** (`USE_EXACT_ALARM`): category **Alarm clock / timer**:
```
Ana is a timer app. The user chooses the length of a sit and Ana must ring the end bell at that exact moment. The
exact alarm backs up the foreground service, so the bell still rings on time if Android stops the app during a long
sit with the screen off.
```

## 4. App content (Policy → App content)

| Item | Answer |
|---|---|
| Privacy policy | `https://trinsitw.github.io/ana-meditation-timer/privacy.html` |
| App access | All functionality is available without special access |
| Ads | No, the app contains no ads |
| Content rating | Questionnaire: category *All other app types*; answer **No** to every question (no violence, sexuality, language, gambling, user interaction, sharing of location, purchases) |
| Target audience | 13–15, 16–17 and 18 and over (owner's choice, 1 Dec 2026: teens who meditate are welcome). Nothing under 13, which keeps the Families policy out. Appeals to children: No |
| News app | No |
| Government app | No |
| Financial features | None |
| Health | If Play asks for the health apps declaration: Ana has **no health features** (a timer; it reads no health data and gives no health advice). If it insists on a category, *Meditation / mindfulness* |
| Data safety | See section 5 |

## 5. Data safety

Ana sends nothing to its makers. The only data that leaves the phone is the user's own sits, to the user's own Google
Drive (app data folder), when the user connects it.

Google's form counts data **transmitted off the device** as *collected*, even when it goes to the user's own cloud
storage, unless an exemption applies. Two honest ways to fill it:

- **If Play's current help page says that data sent to the user's own cloud storage at the user's request is not
  collected**: Data collection → **No**.
- **Otherwise** (the safe reading): Data collection → **Yes**, then only:
  - *App activity → Other user-generated content* (the sits: time, length): **Collected**, **not shared**,
    **optional** (only when the user connects Google Drive), purpose **App functionality** (sync across the user's
    devices), **encrypted in transit** (HTTPS).
  - *Personal info → Email address* (shown on the Drive card, kept on the phone only): not collected.
  - Users can ask for deletion: **Yes** (Delete all history in the app deletes it from Drive too).

Ask: how did Canny Grind fill this? Ana should match it, since both apps use Drive the same way.

## 6. After the first upload: the Drive client for Play installs

Play signs what it installs with **Google's** key, so Drive needs a second OAuth client:

1. Play Console → **Test and release → App integrity → App signing**.
2. Copy the **SHA-1** of the **App signing key certificate** (the *deployment* certificate; not the upload key, not a
   "classical" key: see `google-drive-setup.md`).
3. Google Cloud → project `canny-grind-ana` → Google Auth Platform → **Clients → Create client** → Android →
   name `Ana (Play)`, package `com.cannygrind.ana`, that SHA-1.
   Ana's deployment certificate (read from `deployment_cert.der`, 1 Dec 2026):
   `1A:65:FB:C2:3A:77:7D:82:F1:AD:12:EE:82:CB:84:8C:D8:A7:B2:FE`. Not the Classical key's SHA-1 on the same page.
4. While the consent screen is still *Testing*, every tester's Gmail must be in **Audience → Test users**.

The upload key's SHA-1, for reference only (it needs no OAuth client):
`9B:D8:39:73:BF:44:30:1E:E3:46:3B:08:94:FB:A1:69:B6:77:95:83`.

## 7. Installing the Play build

The Play build is signed by Google, the test APKs by our test key, so one cannot install over the other:
**uninstall Ana first** (your sits are safe in Drive), then install from the join link and **Connect** again in
Settings; the history comes back.

## 8. The upload key

`ana-upload.jks` (PKCS12, alias `upload`, valid to 2056) and its password were sent to the owner on 1 Dec 2026 and are
not in this repository. Keep both in a password manager. If they are lost, Play support can reset the upload key
(Play App Signing keeps the real signing key safe either way). To build a bundle:
```
ANA_UPLOAD_KEYSTORE=/path/ana-upload.jks ANA_UPLOAD_PASSWORD=... ANA_UPLOAD_ALIAS=upload ./gradlew -Pplay :app:bundleRelease
```

## 9. Closed testing (1 Dec 2026)

- Store listing (English + Thai), store settings and every App content form are filled (answers above; Data safety:
  collected = Yes, *Other user-generated content*, optional, app functionality, not shared; deletion: Yes; no
  accounts; trader status applies, like Canny Grind; no Terms of Service).
- Testers: Google Group `Ana Testers`, owned by cannygrind@gmail.com (anyone can join; members hidden). Testers join
  the group with the Google account their phone's Play Store uses, then open the join link.
- Google Cloud consent screen: Branding with home page `https://trinsitw.github.io/ana-meditation-timer/`, privacy
  link, authorized domain `trinsitw.github.io`, no logo (a logo would need brand verification); Audience
  **In production**, so any Google account can connect Drive (`drive.appdata` is not a sensitive scope).
- Release 0.6.9 (28) added from the library to the closed track; the warning about native debug symbols is harmless.

## 10. Applied for production (16 Dec 2026)

After the closed test (0.6.9 → 0.8.6), the owner sent **Apply for access to production**. The answers (each at most 300
characters), for reference when Play asks again or for the next app:

- **Recruiting:** family and friends first, then Facebook groups for people interested in meditation, linking to
  cannygrind.com/ana; testers joined through the Google Group and the opt-in link; no paid testing provider. Ease:
  difficult.
- **Engagement:** used as real users would (daily sits, stats, history); no problems reported; one tester praised a
  two-hour sit ending with the bell on time; one asked for an AI chatbot about meditation experiences, declined to keep
  Ana neutral and open to all beliefs.
- **Feedback:** collected in direct chats on Facebook Messenger and LINE.
- **Audience:** people who already meditate, including older adults; free, no ads or payments, nothing sent to us.
- **Value:** one tap starts a sit; the bell on time in long sits with the screen off; stats and history with optional
  Drive backup; no payment card needed on the phone, lowering the risk of card misuse.
- **Changes during the test:** 0.7.1 Manual on Save and Discard; 0.8.0 Time sat by day, week or month; 0.8.1 กริ่ง;
  0.8.3 weekday in History; 0.8.4 each day's total; 0.8.5–0.8.6 no zero part in durations. No bug fixes needed.
- **Readiness:** no bugs from testers; 154 automated tests on every release; each change checked by hand on the
  owner's Samsung and Nothing Phone, including two-hour sits with the screen off and Drive sync.
