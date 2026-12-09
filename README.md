# synchela-mobile

SyncHela for Android and iOS: one Kotlin Multiplatform codebase, Compose Multiplatform for the
UI on both, matching the `synchela-web` app screen for screen.

It talks to `synchela-api` with a bearer token of scope `mobile`, which the API's `current_user`
accepts on every protected endpoint. There is no cookie and no CSRF handling in this app.

## State of the build

Working: project scaffold, design system (both themes), HTTP client and error taxonomy, secure
token storage on both platforms, the offline-first database and outbox, password sign-in and
sign-up, and the overview screen. The other eleven screens are navigable stubs.

## Before it will build

Nothing here is checked: there is no Gradle and no Android SDK on the machine this was
scaffolded on, so the whole project is unverified except for the ported helpers, which have
tests (`composeApp/src/commonTest`). Expect to fix a version or two on the first sync.

1. **Android SDK** — install it (Android Studio, or the command-line tools), then
   `cp local.properties.example local.properties` and set `sdk.dir`.
2. **Gradle wrapper** — `gradle/wrapper/gradle-wrapper.properties` is here, but the `gradlew`
   scripts and `gradle-wrapper.jar` are not: they are binaries this scaffold would not add
   unseen. Run `gradle wrapper` once with a local Gradle, or open the project in Android
   Studio and let it generate them.
3. **Versions** — `gradle/libs.versions.toml` holds plausible starting versions. Check them
   against the Kotlin Multiplatform wizard (kmp.jetbrains.com) and bump Kotlin, the Compose
   plugin and AGP together; they have to agree with each other.
4. **JDK** — this machine has JDK 25. AGP may want 17 or 21; if the sync complains, point
   Gradle at a 17/21 JDK rather than changing the project.
5. **iOS** — see `iosApp/README.md`. The Xcode project is created locally, not committed.

Then:

    ./gradlew :composeApp:assembleDebug          # Android
    ./gradlew :composeApp:testDebugUnitTest      # the ported-helper tests
    ./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64

## The one API change this needs

A native client cannot sign in to the deployed API today. `require_allowed_origin` rejects
`POST /auth/login` and `/auth/register` with 403 `origin_not_allowed`, because a native request
carries no `Origin` header, and the bearer exemption cannot help: login is where the token comes
from. Both endpoints are already rate-limited (10/60 and 5/300) and a native POST has no cookie
to ride, so exempting them when the request is not cookie-bearing costs nothing.

Until that lands, sign-in fails against a production server. The login screen reports it in
plain words rather than passing on "this request did not come from the web app".

Second, smaller: `ManualTransactionIn` has no `external_ref` field, so a replayed entry from the
outbox cannot be de-duplicated server-side. The app already sends `external_ref` (the column
exists and is unique per user); accepting it closes the duplicate window after a lost answer.

## Why it is shaped this way

**Offline-first means the database is the screen's only source.** Every screen reads a Flow from
SQLDelight; a refresh writes to SQLDelight and the screen follows. A cold start with no signal
shows the last known figures immediately, and nothing ever shows a spinner where a number
should be. `Loaded<T>` carries data *and* the failure together, because "here are Tuesday's
figures, we could not reach the server" is the normal case, not a contradiction.

**The overview is cached as the server computed it,** not recomputed on the device. The roll-up
rules — what counts as liquid, what counts as saved, which rows are excluded from totals — live
in `app/services/overview.py`. A second implementation on the phone would drift, and the person
would see two different totals for the same month.

**Writes go through an outbox, never straight to the API.** The ledger is append-only and
double-entry; only the server may post to it. So the device cannot apply a write itself, only
promise to deliver it: `pending_op` holds it, `SyncEngine` replays it oldest-first, and a failed
op is kept with its reason rather than dropped. Dropping one would lose something the person
typed.

**The SMS parsers stay on the server.** `/api/ingest/sms` takes the raw message. Porting six
Python parsers to Kotlin would mean two implementations of the same rules, drifting apart, and
a parser bug would need fixing twice.

**Browsing works offline; searching says it needs a connection.** A search (`q` or `category`)
makes the API span all time, and caching arbitrary queries would mean a second partial copy of
the whole ledger on the phone.

## What cannot match the web app

**iOS cannot read SMS.** There is no API for it, with any entitlement. The Android build can
watch for M-Pesa messages; iOS gets an App Intent plus a user-configured Shortcuts automation
("when I get a message from MPESA → run this"), which is opt-in and best-effort. iOS onboarding
is built around PDF statement import instead. This is the one detail that will never reach
parity, and it is designed for rather than discovered late.

## Layout

    composeApp/src/commonMain/kotlin/ke/co/scxlabs/synchela/
      core/network/     ApiClient, ApiError          the only place that does HTTP
      core/security/    TokenStore, DeviceInfo       interfaces; platforms implement them
      core/sync/        SyncEngine                   the outbox
      core/time/        Nairobi                      the ledger's clock, not the device's
      data/local/       DriverFactory, wipe()
      data/remote/      Dto, SynchelaApi             one function per endpoint
      data/repository/  Auth, Overview, Ledger       DB-first, network-second
      domain/format/    Money, Dates, CategoryBadge  ported from js/lib, with tests
      domain/model/     Models                       what the screens see
      di/               Modules                      Koin
      ui/theme/         Tokens, Theme, ToneColors    css/tokens.css, ported
      ui/components/    shared pieces
      ui/navigation/    Routes, Navigator            the web's route table
      ui/screens/       auth, overview, …
    composeApp/src/commonMain/sqldelight/…/db/        the cache and the outbox
    composeApp/src/androidMain/                       Keystore, SQLite, SMS (phase 8)
    composeApp/src/iosMain/                           Keychain, SQLite, App Intent (phase 8)
    iosApp/                                           Swift shell; project made locally

## Next

3. Convert `assets/icons.svg` (38 glyphs) into vectors and register them in `GlyphRegistry`;
   drop Manrope into `composeResources/font`. Until then every badge is a neutral dot.
4. Ledger screen, then transaction detail.
5. The entry sheet (manual entry) — the largest single piece, 501 lines on the web, and the
   first screen that writes through the outbox.
6. Insights, budgets, categories.
7. PDF import with job polling, then receipt scan (QR + OCR on the device; the API takes
   `qr_text` or `raw_text`).
8. Android SMS receiver, iOS App Intent, app lock (`/auth/pin/*` plus biometrics).
