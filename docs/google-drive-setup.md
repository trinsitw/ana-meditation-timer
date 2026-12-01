# Ana · Google Drive setup (OAuth)

How to set up Google Drive access for Ana, learned from Canny Grind, which went through it first
(its `docs/Release_Readiness.md` and `docs/Canny_Grind_Requirements.md` section 9). Every step is done by the owner in
Google Cloud Console and Play Console; the code only needs the package name and the scope.

## 1. How the app asks for Drive

- **Google Identity Services `AuthorizationClient`** (`Identity.getAuthorizationClient(...).authorize(...)`) with one scope,
  `https://www.googleapis.com/auth/drive.appdata`. No Google Sign-In SDK of its own, no server, no client secret in the app.
- The result names no account; read the email from Drive's `about.get` (allowed with `drive.appdata`).
- Drive calls go straight to the Drive REST API with the access token.
- An Android OAuth client is matched by **package name + SHA-1 of the certificate that signed the installed app**.
  The app holds no client id; Google finds the client from those two.

## 2. Google Cloud project

- **Use a project of Ana's own, not Canny Grind's.** The `appDataFolder` belongs to the Cloud project: every app in one
  project sees the same hidden folder, and the consent screen shows one app name and one privacy policy. Ana's `ana.json`
  must not sit next to Canny Grind's log books, and users must see "Ana" when they grant access.
- **Keep that project for ever.** Users' `ana.json` lives in the project's app data folder; a new project could not see it.
- Turn the **Google Drive API** on.
- **OAuth consent screen**: app name Ana, support email cannygrind@gmail.com, the privacy policy address
  (https://trinsitw.github.io/ana-meditation-timer/privacy.html), scope `drive.appdata` only.
  **Publish it to production** before anyone else uses the app: an app left in "Testing" asks users to sign in to Drive
  again about every 7 days and allows only listed test users. Check Google's current rules on whether `drive.appdata`
  needs verification.

## 3. Android OAuth clients (one per signing certificate)

Package name for all of them: `com.cannygrind.ana` (and `com.cannygrind.ana.prototype` only if the prototype ever gets Drive).

| Build | Signed by | SHA-1 |
|---|---|---|
| Test builds of the real app | the shared test key `keystore/test.keystore` (alias `test`) | `40:A3:1F:E4:A8:45:B4:F3:E0:94:28:F8:F2:DC:E5:DE:00:81:9D:26` |
| Every install from Google Play | **Play's deployment certificate** (`deployment_cert.der`, made 1 Dec 2026) | `1A:65:FB:C2:3A:77:7D:82:F1:AD:12:EE:82:CB:84:8C:D8:A7:B2:FE` |
| Prototype (only if it gets Drive) | `prototype/keystore/prototype.keystore` | `35:B2:2D:E9:8C:79:A1:F0:B7:4F:6A:BE:E5:4E:3E:6B:79:26:78:69` |

**The trap Canny Grind fell into:** Play Console's App signing page can show several certificates (with a Quantum-ready
key: "Classical key", "Post-quantum cryptography key", and the deployment certificate). **Only the deployment
certificate signs what Play installs.** A client made with the "Classical key" SHA-1 made every Drive connection from the
Play build fail with status 8, `UNREGISTERED_ON_API_CONSOLE`. To read the right SHA-1:

- Play Console → Protected with Play → Play app signing → **Download certificates** → `deployment_cert.der`, then
  `openssl x509 -inform DER -in deployment_cert.der -noout -fingerprint -sha1`; or
- download the **Signed, universal APK** from App bundle explorer and run `apksigner verify --print-certs`.

The **upload key** needs no OAuth client: Google re-signs every bundle with the app signing key.
A spare client for a certificate that is never used is deleted by Google after 6 months unused; that is fine.

## 4. What the app must do when it goes wrong

- **Google returns an error instead of a grant** (new client not active yet, wrong SHA-1, status 8): say so with
  Google's status code instead of returning silently. A cancel by the user is not an error.
- **Drive refuses a token with 401** (a token still cached after the user removed Ana's access on the Google Account
  page): clear that token, ask Google once more (which shows the consent screen again), and only if Drive still refuses,
  show the error. Without this, Connect fails at once on every try.
- **Offline**: say Drive needs a network connection; nothing else changes.

## 5. Check on a real phone before release

- First consent with an account that never granted access; Connect, Disconnect, Connect again; two accounts.
- The same with the **Play build** (internal testing track), not only the test build: it is signed by a different
  certificate.
- Remove Ana's access on the Google Account page, then use Ana: it must ask again, not fail for ever.
- Uninstall and reinstall: nothing comes back from Android backup (it is off); Connect brings the history back from Drive.
