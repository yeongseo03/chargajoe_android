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
