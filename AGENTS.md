# Android follows iOS main

The user explicitly authorizes keeping this repository updated from
https://github.com/myunlee133-beep/charg_a_joe_app main, including committing
and pushing tested Android source changes. Do not change the iOS repository.

Read sync/README.md before a synchronization. SwiftUI and Android Java require
semantic porting; copying Swift files or updating a revision is never sufficient
for a native feature change. Preserve source behavior, Korean copy, validation,
navigation, accessibility, location lifecycle, and offline fallback. In particular,
quests are session-only demos until iOS changes that behavior.

Use only iOS's public Supabase configuration and RPC contracts. Do not run SQL
migrations, transfer existing production users/data, deploy a release to Google
Play, or commit credentials. Those are outside this synchronization task.

Required checks: python tools/check_parity.py, Gradle testDebugUnitTest,
assembleDebug, lintDebug, and bundleRelease. For screen changes, launch the
app on an emulator, inspect screenshots, check relevant user flows and logcat.
Only advance sync/applied.json after the native port is implemented and checked.
Record remaining verification limits honestly in sync/VERIFICATION.md.

Do not overwrite unrelated user edits or force-push. If main advances, integrate
it and rerun affected checks. Push only the files for this task. If a check or
permission blocks progress, preserve work and report the concrete failure.
