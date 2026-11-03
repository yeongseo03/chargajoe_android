# Verification — 2026-11-03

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
