# Shuttle vehicle visibility follow-up — 2026-11-15

Android branch: `codex/android-shuttle-visibility`. Integrated Android main
718fc892bfb1, preserving the building/map overlay and existing shuttle stability.
The previous iOS-only shuttle branch was removed at the user's request; this
change targets the Android repository.

The existing captured six-vehicle scenario has three vehicles at one schematic
coordinate. Previously all six SDK labels existed, but three icons concealed each
other. HomeMap now shows a count pill at an actual member coordinate. It groups
using the final bitmap bounds, restores separate icons as the camera/vehicles
move apart, and prefers a representative inside the usable map. Individual
vehicle IDs, coordinates, label identity, source-age expiry, last-known status,
stops-only rendering and detail-sheet vehicle listings remain intact.

The downloaded CI APK for 1105685 had certificate SHA-1
`64caea97cadc72f3e402a979fa581be654c153c3`, differing from the registered map
certificate. CI now restores the existing Secret into `.local/debug.keystore`,
which build.gradle explicitly selects, and verifies the certificate of the
finished APK. The 48f25cc APK was independently checked with apksigner: SHA-1
`2e6cd0bc254e3bde5b877c413c23c0e7dd603480`, matching the registered development
certificate. No new certificate or map key was generated.

Fresh local checks after integration: tools/check_parity.py; 55 unit tests with
zero failures/errors; assembleDebug; assembleDebugAndroidTest; lintDebug (zero
errors, 31 warnings); bundleRelease. Android build workflow run 43690583524 also
passed these checks and the finished-APK certificate check. The AAB is an unsigned
verification artifact; no Play upload was performed.

Native runtime run 43691494970 passed eight SDK-state scenario groups on API 36 Google APIs
x86_64 with native Kakao Maps. It checked six vehicle identities, the shared
three-vehicle count, 14 stops and zero route lines, omitted/outlier/error responses,
filter/lifecycle round trips, actual SDK coordinate movement, expiry and recovery.
The crash buffer was empty. Reviewed screenshots and the instrumentation output
are under screenshots/2026-11-15-shuttle-visibility/. The initial screenshot can
precede basemap tile loading; later captures and Appetize showed map tiles.

Subsequent screenshot review caught an additional recovery gap: a Java label
collection/visible flag can be correct before the native engine has drawn its
icons. Reusing a removed vehicle's native ID and immediately mutating the new
label also crosses asynchronous SDK creation. A recovered vehicle now gets a
fresh SDK-generated ID and its final bitmap/visibility in LabelOptions; its public
vehicle ID/tag and fresh-session Label object remain stable. The runner now checks
actual blue icon pixels for every visible representative on initial display and
recovery, in addition to counts, coordinates and object identity.

The registered 48f25cc APK was also uploaded and launched in Appetize as build
b_vpag5czjariujjawfo2jvvph7u. Public DEBUG preview opened the real map, stops and
shuttle status without signing into a production account. The device location
permission was declined. Appetize's native screenshot download failed at its
device host; the emulator screenshots provide the saved native evidence.

The disposable runner uses an explicit shared AVD directory and a 2GB data
partition; default tool directories differed and the default 12GB partition
exceeded hosted-runner free space. These setup failures were corrected before
the successful runtime run. Capture of recovery waits for asynchronous SDK icon
texture upload, in addition to checking the Java label state.

Live route 41946 returned HTTP 200 and zero vehicles at
2026-11-15T07:31:51.779Z. Captured vehicles stay exclusively in androidTest; no
production simulation was added. Actual weekday bus movement and physical-device
GPS remain unverified.

---

# Signed Android release bundle 1.1.2 (5) — 2026-11-15

The user explicitly requested versionCode 5 for the distribution AAB. versionName
remains 1.1.2 and the product code is unchanged from the version-code-4 release.
The bundle reuses the same upload key. check_parity.py, all 49 unit tests,
assembleDebug, lintDebug (zero errors, 32 existing warnings), bundleRelease and
lintVitalRelease passed. The delivered AAB's version, non-debuggable manifest,
embedded source revision, strict upload-key signature, bundletool validation and
16KB native packaging/alignment were checked again. Delivery files and their
SHA-256 checksums remain outside Git; Google Play upload was not performed.

---

# Signed Android release bundle 1.1.2 (4) — 2026-11-15

The user requested a distribution AAB for the completed map/shuttle changes on
Android main (718fc89). Only release metadata changed: versionName 1.1.2 and
versionCode 4, following the existing locally signed version-code-3 artifact.
The existing upload keystore was reused and its certificate fingerprint matched
the previously recorded upload certificate. No key material is stored in Git.

Passed: check_parity.py; all 49 unit tests; assembleDebug; lintDebug (zero errors,
32 existing warnings); bundleRelease and lintVitalRelease. The signed AAB passed
bundletool 1.18.1 validation and strict jarsigner verification with the existing
upload keystore. Its manifest confirms org.chargajoe.chajajwo, version 1.1.2 (4),
minimum API 26, target API 36, and non-debuggable/non-test-only release behavior.
Bundle configuration uses PAGE_ALIGNMENT_16K; the arm64 native library's ELF
load segments have at least 16384-byte alignment. JDK verification reports the
same ZIP metadata/JarInputStream manifest-order warnings as the previous release;
strict JarFile signature verification succeeds.

The AAB, SHA-256 checksum, manifest, signature/structure validation logs and
release report are delivered outside Git. Existing native map/shuttle UI evidence
below covers the unchanged product code; screen/device tests were not repeated
for the version-only change. Google Play upload/rollout was not performed.

---

# Native Android port of iOS PRs #14–#16 — 2026-11-15

Android base: ffb2eb5. The user explicitly requested the three iOS PRs and merging
their native equivalents into Android main. These are separate unmerged PR heads;
the general iOS main baseline remains 4ea2e739522b and the account overlay remains.
sync/map-features.json pins the exact source revisions and the enriched resource
override. References under upstream-features/maps are evidence, not Android code.

| Source PR | Revision | Native behavior |
| --- | --- | --- |
| #14 | 9351fb50a4ba | Shared in-app directions, offline building endpoint picker, swap and walking/transit/car selection |
| #15 | 47346a61d85f | Native building/POI taps, selected marker/card, filter preservation and usable map viewport |
| #16 | 72cdd708dad1 | 251 offline building records, 646 facility entries, contact/usage/accessibility/notice/source information |

The combined implementation retains PR #15's stricter 32dp AND 45m hit test at
zoom 15+, native POI matching within 45m, stable tie handling and preservation of
Food/Shuttle filters. Existing custom markers retain their precise native click
handlers. Search closes a previous quest preview and also searches English names
and published facilities. Optional details and absent building numbers remain
readable for a legacy catalog. Existing building IDs and geographic coordinates
are unchanged; the source's corrected 901 residence name is retained.

Building cards scroll through floor facilities, usage/contact information,
accessibility registrations, dated notices and official sources. They retain
linked dining actions and OpenStreetMap attribution. Enlarging a card reserves
100dp of visible map below the search controls, moves the controls into a compact
row when necessary and re-centers after the SDK confirms its padding change.
This callback is needed because moving the camera before the asynchronous padding
update could place the selected building behind the expanded card.

Building, dining and shuttle-stop directions use DirectionsActivity. Only official
Kakao/Daum map hosts may navigate there; legacy HTTP map links upgrade to HTTPS.
External app/store schemes, unrelated/lookalike domains, user-info URLs and
unexpected ports are blocked. The browser has no native JavaScript bridge; file
and content access are disabled, cookies are disabled during the browser session,
and visited map origins' DOM storage/cache are cleared on disposal. The official
Kakao landing page is preserved. Native tests physically select its visible
continue-without-install link and reach m.map.kakao.com without an external app.
Phone actions use ACTION_DIAL. Instrumentation intercepts that intent; it never
places a real call. The planner rejects identical/invalid endpoints and preserves
both endpoint names and transport through the official web redirect.

Ran: check_parity.py; 49 unit tests, zero failures/errors; assembleDebug;
assembleDebugAndroidTest; lintDebug with zero errors; bundleRelease. The bundle
is an unsigned verification build. CI also builds the separate test APK.

Ran: seven native map/directions scenario groups at 402dp/font 1.0 and at
320dp/font 1.3 (API 36 Google APIs x86_64/ARM64 native bridge, SwiftShader).
They cover a real SDK touch at the same building used by the iOS UI test,
expanded-card viewport/control placement, replacing a quest card via facility
search, offline floor data, phone intent, museum notice, planner selection/swap/
transport, in-app web continuation, blocked app schemes, injected HTTP-error
retry and closing. Seven existing shuttle regression groups also passed: stable
labels through missing/outlier/error data, filter/lifecycle round trips, confirmed
movement, expiry/recovery and zero route lines with all 14 stop pins retained.

Native captures, scenario output, source-run references and report.json are under
screenshots/2026-11-15-map-features/. iOS native artifacts were inspected from
PR #14 run 43684204581, PR #15 run 43685586282 and PR #16 run 43685203516; all
three artifact heads match the pins above. Representative originals accompany
the Android captures. Header/card hierarchy, actions, floor rows, notices and
planner controls were compared; platform rendering and the explicitly preserved
Android five-tab/shuttle differences prevent a claim of pixel identity.

Limits: the emulator's native basemap tile downloads remained unavailable, so
native overlays, SDK coordinates and visible UI were checked independently.
The web route page was reached, but real walking/navigation, real GPS, physical
devices and API 26–35 runtime behavior were not field-tested. Backend/account/
email/quest writes, iOS repository changes and Google Play publishing were not
performed. No keys or signing material were replaced.

```text
python tools/check_parity.py
gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug bundleRelease
adb shell am instrument -w -e scenario maps org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
adb shell am instrument -w org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
```

---

# Stable shuttle observations and stops-only map — 2026-11-15

Explicit Android request, based on Android main 8c5fb86. The iOS baseline,
account overlay, credentials, and release version remain unchanged.

The remaining flicker originated in CircularTracker: each successful response
replaced the vehicle collection, so an omitted row removed its marker immediately.
Rejected jumps also set the vehicle invisible until a later accepted observation.
Interpolation could lag a coarse operator update by another 30 seconds. HomeMap
also discarded history on pauses/other filters and repeatedly moved/rotated
stationary SDK labels. A shared connection field allowed old request cleanup to
race with a later generation's cancellation.

- ShuttleFeed now owns transport, bounded response parsing, server-clock age
  validation, and a separate cancellable connection per request. One malformed
  row does not invalidate the other vehicles. HomeMap schedules one request at
  a time, about five seconds after the previous request completes.
- ShuttleState rejects duplicate/replayed and out-of-order snapshots. Proxy
  checkedAt age is translated to the monotonic clock; replaying an observation
  or returning to a filter cannot renew its lifetime.
- CircularTracker keeps each last good position through transient omissions and
  implausible jumps. Three independent, consistent observations spanning ten
  seconds can re-anchor an operator reset. Rejected rows do not refresh expiry.
  Positions expire 20 seconds after their accepted source snapshot timestamp.
  Confirmed motion interpolates for at most five seconds; unchanged coordinates
  never create movement.
- Vehicle SDK labels retain identity across filters and short pauses. Stationary
  labels receive no repeated move/rotation operations. The indicator and detail
  sheet identify delayed/last-known data and show each vehicle's observation age.
- Home/All and Shuttle retain the 14 stop pins, including when zoomed out. No
  shuttle RouteLine is created. Road geometry stays as internal projection data.

Ran: tools/check_parity.py; 35 unit tests, zero failures/errors; assembleDebug;
assembleDebugAndroidTest; lintDebug (zero errors, 32 warnings); bundleRelease.
The release bundle is an unsigned verification build. There was no Play upload.

Ran: ShuttleMapTestRunner on API 36 Google APIs x86_64 with ARM64 native bridge,
SwiftShader, 402dp width and font scale 1.0. Seven scenario groups verified vehicle
identity, omissions/errors/outliers, filter and map lifecycle round trips,
confirmed SDK coordinate movement, expiry and recovery. The SDK route-line count
is zero, and All/Shuttle both retain 14 stops. Screenshots and a machine-readable
report are in screenshots/2026-11-15-shuttle/. The crash buffer was empty.

Live proxy requests on November 15 returned HTTP 200 and no vehicles. Vehicle
scenarios therefore used the public operator snapshots captured November 9,
injected only by the separate androidTest APK. Production contains no simulated
vehicle source or test replay switch. The operator endpoint supplies schematic
coordinates and proxy query timestamps, not GPS fixes or GPS capture times.

Verification limits: no physical-device or actual weekday bus movement test.
Kakao authentication passed with the existing registered development certificate.
The emulator required an explicit DNS setting to initialize the native map;
basemap tile downloads remained unavailable, so the screenshots validate native
overlays and the UI, not complete basemap rendering. SDK label identity/coordinates
and route-line absence were checked independently of those tile downloads.
No production accounts, authentication emails, quest writes, backend or iOS source
changes were performed.

Reproduce the native scenarios on a disposable emulator with an authorized map
development certificate:

```text
gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug bundleRelease
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
```

---

# Android shuttle, login, branding and navigation fixes — 2026-11-09

Explicit Android request; iOS main stays at 4ea2e739522b and the account overlay
and personal activity hub remain intact. Release version is 1.1.1 / code 3
because code 2 has already been uploaded. No backend or iOS source changes.

- Shuttle vehicles now render in their own front label layer. A visible vehicle
  count opens the shuttle view, status and route action. Route fitting excludes
  the header and bottom sheet so southern stops/vehicles are not hidden.
- All/Shuttle switching preserves the same tracker and in-flight request. Leaving
  tracking cancels pending work; transient failures retain only still-fresh
  positions. HTTPS response time validates feed freshness independently of an
  incorrect phone clock. Tracker interpolation feeds explicit zero-duration SDK
  moves/rotations instead of stacking the SDK's animation timelines.
- The live public route 41946 feed returned six vehicles. Its schematic coordinates
  repeat for tens of seconds; stationary or unchanged coordinates never generate
  artificial movement. Existing stale/jump validation remains enabled.
- Login providers have equal-width columns and centered, equal font-scaled caption
  boxes. Footer policy links and the direct-payment note use the full available
  width. The existing login-first, consent and production account contracts remain.
- Launcher, Android 12 splash, login and home branding use the pinned iOS AppIcon.
  Legacy density variants and Android 13 monochrome branding are included.
  Adaptive foreground artwork is inset inside Android's mask so the magnifying
  glass handle is not cropped by circular launchers.
- The bottom navigation contains Home, Quests, Dining, Lost/Found and My Info.
  Community is temporarily hidden; personal post activity and account APIs remain.

Native evidence: screenshots/2026-11-09-fixes/ (API 36 Google APIs x86_64).
The default viewport is 402dp, font scale 1.0. Login is also checked at 320dp and
font scale 1.3. The report covers the five tabs, real SDK coordinate changes from
live operator updates, All/Shuttle switching, branding and the crash buffer.
These are logged-out/DEBUG public preview checks; no account, email, quest or
bank writes were submitted. Release disables DEBUG preview entry.

Passed: check_parity.py, 22 unit tests (zero failures/errors), assembleDebug,
lintDebug (zero errors, 31 warnings) and signed bundleRelease. The icon warnings
concern legacy round PNG fallbacks and the pre-33 adaptive XML; API 26+ uses the
adaptive icon, with a dedicated monochrome override on API 33+. The API 36 system
icon was reinstalled and visually checked after safe-mask padding was corrected.
The new regression uses captured operator snapshots to verify
interpolation of confirmed movement, stationary buses and stale expiry.
The signed delivery reuses the existing local upload certificate; key material is
outside Git. Bundle validation, manifest and strict signing checks accompany the
local release artifact. Google Play upload/rollout and store listing icon changes
are not performed. A separate 512px listing icon is prepared with that artifact.

Limits: no physical Play-installed device/GPS test or authenticated end-to-end
write flow. The actual App Store release UI is still an unverified reference;
these fixes do not certify whole-app pixel identity. Earlier verification below
is historical and does not expand this scope.

SDK viewport contract used for route fitting:
https://apis.map.kakao.com/android_v2/reference/com/kakao/vectormap/KakaoMap.html

---

# Personal activity hub — 2026-11-05

My Info groups personal entry points into quests, lost/found and claims,
community posts, and restaurant favorites. Account settings and transactions
remain accessible. Function tabs keep their existing public discovery flows.

- Created/accepted quests: quest_feed(p_mine=true), split by is_mine and
  my_participation_status; use existing quest detail and transaction actions.
- Own lost/found records: authenticated lf_lost_list/lf_found_list with server
  mine flag filtering; existing detail and status actions remain available.
- Sent/received claims: lf_my_claims / lf_my_claims_inbox; incoming pending
  claims can be confirmed/rejected after a confirmation prompt, then reloaded.
- Own/saved posts: community_feed with server mine/is_saved flags, explicit
  60-row pagination and no shared-tab filters. My posts searches each feed page;
  a sparse page still offers more pages and never claims an exhausted empty list.
  Existing RPC offset limit (10,000) and visibility rules apply. Deleted/hidden
  entries not returned by the server are not reconstructed as activity history.
- Dining favorites are stored per authenticated UUID on this device. An explicit
  one-time import brings the former device-wide preferences into the chosen
  account; no automatic assignment or cross-account display. These preferences
  do not sync to other devices. Existing menu detail and removal are accessible.

Each activity dialog loads fresh data, provides loading/empty/error/retry states,
and rejects late completions after dialog close/account changes. No fake counts,
new direct table access, SQL migrations, production writes or Play deployment.

Passed: parity check; 21 unit tests (including ownership/role separation and saved
post filtering); testDebugUnitTest, assembleDebug, lintDebug, bundleRelease.
The emulator was launched but remained ADB offline this turn; new native renders,
claim actions and real-account end-to-end flows could not be visually verified.
Earlier screenshots below are historical and do not validate this new screen.
The current iOS snapshot was not changed: this is an explicit Android UI request.

---

# Android email callback correction — 2026-11-04

Live read-only Supabase Auth inspection confirmed a successful signup and resend,
followed by /verify returning OTP expiration / one-time-token-not-found. The
newly registered account remained unconfirmed. No credentials, auth codes, raw
links, email addresses or IPs are included in this report; no production account
was modified. The shared Supabase confirmation email template was updated through
the dashboard to display {{ .Token }} and keep the original confirmation link;
the versioned HTML is docs/auth/confirm-signup.html. No SQL or schema change.

The callback parser previously rejected all fragments before inspecting Supabase
errors, hiding an invalid/expired link behind an invalid-response message. It now
recognizes the server's duplicated query/fragment errors, displays fixed local
messages, and permits only an empty fragment or empty sb marker for code callbacks.
Implicit tokens, unknown fragment fields, duplicate parameters, invalid destinations
and missing/expired device PKCE verifiers remain rejected. Server descriptions are
never rendered. Signup/resend copy explains that only the newest email is valid. A native
confirmation-code screen now posts email/token/type=signup to /auth/v1/verify,
then uses the existing validated session and onboarding. Codes are masked, not
saved or autofilled, and cleared on completion and account changes. Login offers
a confirmation screen for already registered, unconfirmed email accounts. No
verification request is submitted until the user enters and confirms the code.

Validation: the two new regression tests failed before the fix; all 18 unit tests
passed afterwards. testDebugUnitTest, assembleDebug, lintDebug, bundleRelease and
check_parity.py passed. This turn's emulator failed to finish booting (ADB offline,
then emulator exited), so the changed copy and callback error screen have not been
visually retested. Earlier screenshots below belong to the initial port, not this
fix. The repeated fresh-link attempt was also rejected within 16 seconds, so old
links alone are not established as the cause. Mail tracking/link rewriting is a
possible cause, not a confirmed finding. Real email code verification and the
user's complete authenticated workflow still require installing this APK and
entering a code from a newly requested email. No authentication
checks were disabled or user manually confirmed.

Official server contract inspected:
https://github.com/supabase/auth/blob/master/internal/api/verify.go

---

# Account and quest port verification — 2026-11-04

Source feature: myunlee133-beep/charg_a_joe_app codex/login-ui-kakao-qr
88857c6357154ff52103d38fb1c133fb8e1ef7b8. Android base: 3225870.
The baseline iOS main pointer in applied.json remains 4ea2e739522b; this
explicit user-requested feature is pinned separately in account-feature.json.

## Passed

- python tools/check_parity.py: 49 baseline references, 9 account feature source
  hashes, 52 RPC names including 19 account/quest operations; identical shared
  public Supabase configuration and five canonical policy documents.
- Gradle testDebugUnitTest: 15 tests, zero failures/errors. Includes RFC PKCE
  vector, callback destination/expiry/verifier/duplicate rejection, minimal
  provider scopes, document tamper rejection, input validation, server quest
  coordinate mapping and atomic cache replacement.
- Gradle assembleDebug, lintDebug (no errors), bundleRelease.
- Existing emulator package updated using the same development certificate,
  without deleting its app data. Android Kakao map key and repository Secret
  were preserved. No signing key is committed.
- Seven read-only emulator flows in screenshots/2026-11-04-account/report.json:
  login-first root, input validation without submission, signup return/consent
  gate/pre-auth policy, password reset and QR guide, rejected no-verifier callback,
  private quest boundary, private transaction boundary. No new app crash entries.
- Native iOS login reference output/appetize-login-polish/login-final.png was
  compared with Android at 402dp width excluding OS safe areas. Brand/header,
  white input card, paired recovery/signup links, social circle sizes, restored
  Kakao mark, centered QR action, footer and removed tagline were inspected.
  Android checkboxes/dialogs retain native semantics; pixel identity is not claimed.

## Implemented behavior

A single app-wide session owner uses Android Keystore AES-GCM encrypted private
files, serialized refresh and account generations. Browser/email callbacks
require the device PKCE verifier, an unexpired flow and the exact callback.
Recovery stays ahead of home. Tabs/map/location views are constructed only after
authentication and server-confirmed account readiness. Account transitions clear
private page caches, dialogs, password drafts and previous consent choices.

Published policy bodies are displayed unchanged and verified by SHA-256 before
consent submission. The Android policy reader separately explains its Keystore
storage because the shared document also mentions iOS Keychain. Real quest
registration, participation, review, cancellation, transaction records, optional
per-transaction bank disclosure/withdrawal, transfer report, receipt and dispute
use the existing server RPCs. No client chooses the actor user_id or recipient.
The demo fixture stays solely for geometry tests and is not a runtime fallback.

Google/Kakao use the shared Supabase OAuth provider configuration. The separate
Android native Kakao key remains map configuration. Apple activation is deferred.
QR opens the official account page with prompt=login after guidance and consent;
the user chooses QR there, subject to Kakao environment support.

## Remaining verification

- Real Google/Kakao browser grant, QR scan, callback token exchange and email receipt
  were not performed with a real user.
- No production account creation/deletion, quest or bank writes, SQL migration,
  existing-user transfer, actual bank transfer or Play deployment was performed.
- Authenticated two-person quest/payment scenarios require real test accounts;
  runtime ownership enforcement remains on the already configured shared backend.
- Release signing and physical-device GPS/compass testing remain separate.
- DEBUG public preview does not create sessions or grant private RPC permissions.
  Release ignores that preview intent.
- Future automatic iOS-main synchronization must preserve this explicit feature
  until upstream main includes it and the overlay is reconciled.

# Previous baseline verification — 2026-11-03

Baseline: myunlee133-beep/charg_a_joe_app main 4ea2e739522bdb434859b2720e772e4e9980e4a8

## Passed

- Gradle assembleDebug
- Gradle testDebugUnitTest: 10 passed
- Gradle lintDebug: no errors
- Gradle bundleRelease
- 49 upstream reference hashes and 34 RPC names
- Public iOS Supabase lf_centers_list: HTTP 200, 3 centers
- arm64 native library ELF and APK alignment: 16KB

## Emulator flows

- Six-tab navigation
- Session quest accept and result submission
- Dining list
- Lost-found and community login boundaries
- Profile and system back

## Remaining verification

- Release/Play signing certificates still need registration in the Android-specific Kakao app
- No authenticated production writes, account deletion or moderator operations were executed
- Physical GPS/compass and real bus movement not field-tested
- 16KB device runtime not exercised; static arm64 alignment passed
- Native Android and SwiftUI UI use platform rendering; pixel identity is not certified
- Release signing/Play publishing remain separate

## Android map and UI follow-up

The user chose a separate Android Kakao app. Its native key is configured in the
ignored local kakao.properties and encrypted GitHub Actions repository Secret,
never as an iOS-synchronized default. A fresh SDK authentication request returned
HTTP 200 for org.chargajoe.chajajwo and debug certificate hash
LmzQvCVOO95bh3xBPCPA591gNIA=. The actual emulator renders map tiles, original iOS
restaurant/stop assets, clustered quest markers, filters and map controls.
Supabase remains the iOS project. The earlier iOS-key HTTP 401 is resolved for
this debug certificate; it does not certify future Play signing certificates.

Native iOS reference screenshots were generated from main 4ea2e739522b in
source Actions run 41582183681. All six logged-out tabs were compared against native iOS reference run
41586992777 at matched 402dp width with OS safe areas excluded. The oversized Android button styling was
removed; home header/sheet, category icons, quest cards, dining filters/menu
prices, lost-found actions, community authentication and grouped profile rows
were revised. See ../design-qa.md for comparison scope and evidence.

A manual Android-repository workflow (ios-reference.yml) captures all six native
iOS tabs from the implemented SHA. It changes only debug launch selection in a
temporary runner checkout, never upstream views, backend data or the iOS repo.

Final follow-up checks: ten model tests, lintDebug, assembleDebug and bundleRelease
passed. Six-tab runtime navigation, quest acceptance/result submission,
authentication boundaries, map filters and quest map-preview flow passed. The
post-fix crash buffer was empty. Native comparisons and focused evidence are
committed under sync/screenshots/2026-11-03/. Account operations are retained
under the community profile so Me follows the iOS two-section layout.
