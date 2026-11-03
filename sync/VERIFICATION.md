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

- Kakao map authentication returned 401; user is registering the Android package/debug certificate
- No authenticated production writes, account deletion or moderator operations were executed
- Physical GPS/compass and real bus movement not field-tested
- 16KB device runtime not exercised; static arm64 alignment passed
- Native Android and SwiftUI UI use platform rendering; pixel identity is not certified
- Release signing/Play publishing remain separate
