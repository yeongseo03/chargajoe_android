# Android UI review — 2026-12-16

The Android UI pass covers Home, Dining, Game, building photos and tabs,
study rooms, the timetable, directions and the treasure collection. The
[design review](../design-qa.md) records findings from the previous APK and the
changes made to each screen.

- The iOS contract check, all 83 unit tests, the app and instrumentation APKs,
  lint (0 errors, 48 warnings) and the release bundle passed locally.
  The [GitHub Android build](https://github.com/yeongseo03/chargajoe_android/actions/runs/49575052285)
  passed for application source `f974040125c1645b3d87c5ca8adc01a4abd4818f`.
- The native UI check passed on Android 16 at 402dp/100% and 320dp/200%.
  It checks the search keyboard and clear button, touch target dimensions,
  wrapped labels, dining filter visibility, the quest search layout,
  the timetable, the reservation action, the building sheet and routing modes.
  The small-screen check also runs in the native GitHub workflow.
- Twelve integrated runs also passed at 402dp/100% and 320dp/130%.
  Each configuration covered building, AR and directions parity, dining,
  quest game, study rooms, city buses and campus shuttle. The final APK was
  installed over the previous development build on the emulator. The crash
  buffer was empty after all 14 runs.
- [Home at 402dp](screenshots/2026-12-16-ui/home-402.png),
  [Dining at 320dp/200%](screenshots/2026-12-16-ui/dining-320-font200.png),
  [Game at 402dp](screenshots/2026-12-16-ui/game-402.png),
  [quest search at 320dp/200%](screenshots/2026-12-16-ui/game-search-320-font200.png),
  [building details at 402dp](screenshots/2026-12-16-ui/building-402.png)
  and [study rooms at 320dp/200%](screenshots/2026-12-16-ui/studyrooms-320-font200.png)
  were captured on the emulator using the installable APK. The Game screenshot
  uses a local test timetable and quest.

The signed installable APK supports Android 8.0 or later on ARM64 and ARMv7.
Its SHA-256 is `a22aab3683b9a7afe18bd849c23959bd0ea94604f52af0f1f04dba9c961ad0c1`.
Compatibility and integrated flows were checked on an emulator. City-bus
movement checks use controlled replay coordinates. Physical device behavior,
field GPS and school account sign-in were outside this verification.

---

# Cleaner map and iOS bus presentation — 2026-12-15

Compared the vehicle presentation and update loop against iOS main
`fd02da6dbbd7f174b402d6c5eb49243b0c5f5516`. Android uses the same vehicle art,
city route paths, 10-second city poll, zoom 15 vehicle threshold and zoom 17
number threshold. Labels stay attached to vehicles during movement, and route
numbers stay upright. City bus interpolation changes the rendered location only.
Vehicle expiry continues to use the original source timestamp. The simpler
map controls and transit cards avoid unnecessary view and marker rebuilds.

Contract checks, 83 unit tests, APK builds, lint (0 errors, 55 warnings) and the
release bundle passed. The [GitHub Android build](https://github.com/yeongseo03/chargajoe_android/actions/runs/49567804282)
passed on production source `29c301ed63822dbbe4e49efe106bea9fc7a3b7ea`.

API 36 native tests passed at 402dp and 320dp/130% for each city bus. They checked
rendered labels during the glide, rotation with stable numbering, zoom, filters,
resume, transient errors and expiry. Early heading samples were taken before
the five-metre turn threshold. The updated test waits for the threshold while
the bus is still moving. Existing shuttle, parity, quest game and study rooms
passed with the same app APK. The crash buffer was empty. Evidence is in
`screenshots/2026-12-15-transit/`. The initial capture used the live public feed.
Controlled movement used test coordinates. Physical phones and real vehicle
position accuracy were not tested in the field.

---

# AR game and campus quests — 2026-12-15

Compared iOS main `fd02da6dbbd7f174b402d6c5eb49243b0c5f5516` with the Android
reference. The AR game, landmark rules and target image group have the same
source as the pinned AR reference. The Android Game tab connects the existing
treasure game to quest requests, map pins, result submission and timetable
recommendations. The recommendation uses Seoul time and estimates distance
between buildings from the user's locally saved classes. AR visit results return
to the quest detail and leave submission and review as explicit actions.

`check_parity.py`, 79 unit tests, the debug and test APK builds, lint (0 errors,
55 warnings) and the release bundle passed. [GitHub Android build](https://github.com/yeongseo03/chargajoe_android/actions/runs/49564789997)
passed on application commit `c14f116dced37753d8e87622c93a2df0b3c769a7`.
The final app APK SHA-256 is
`ed394e84afc9241ea8b0d0f2f9d9484966568a03a12deab885b75526a8860b3c`.
The existing registered Android development certificate was verified.

Native API 36 checks passed for quest game at 402dp and 320dp/130%, regular
parity including the original AR fallback and treasure discovery, and study
rooms at 320dp/130%. City buses passed at both sizes after isolating the three
test vehicles from 21 previously loaded live labels. That correction affected
instrumentation only. The APK hash stayed identical. The crash buffer was empty
and the game screens were visually reviewed at both widths.

The public `quest_feed` read returned HTTP 200 with zero entries. Native quest
flows used a test fixture for recommendations, map selection and near/far AR
entry, and checked the guest sign-in gate. Signed-in production requests, result
submission and review require an authorized account and were not exercised.
Physical ARCore tracking and real GPS were not tested. The AR visit is optional
and has no effect on quest status or the original treasure collection.

---

# Integrated Android verification — 2026-11-29

All four requested changes are combined in one application: direct building-photo
entry with 시설정보 / 식당·카페·편의시설 / 이용 안내; retired tasks/reminders/upcoming
previews and space/time recommendations; the selected dining comparison design
and tab-scoped menu policy; green live city buses 5511/5516/5513; official study-room
timetables and explicit source limits. Building classes/favorites and ordinary
routing remain. Study-room links stay in Facilities/status on relevant libraries;
merging did not restore the removed home/task/recommendation screens.

Ran on the clean integration worktree: 75 unit tests, zero failures/errors/skips;
assembleDebug; assembleDebugAndroidTest; lintDebug (zero errors, 54 warnings);
bundleRelease and lintVitalRelease. Existing version and registered debug signing
configuration retained. APK is installable; the release AAB is unsigned and is
only a verification artifact. No Play upload or new signing key.

Ran: nine native executions with the same app/test APK hashes. Parity/building,
dining, studyrooms and city-buses each passed at 402dp/100% and 320dp/130%, plus
the seven-group shuttle regression at 402dp. Checks include three fully visible
ordered hub tabs; direct photo entry without an intermediate detail prompt; legacy
alarm/channel/notification retirement preserving classes/favorites; pharmacy/menu/
lab/timetable/guide flows; hidden restaurant menus and Dure self-corner filtering;
secure public calendar/error/SSO-browser flows; actual rendered green numbered
bus labels, filters/lifecycle/source expiry; and retained stops-only shuttle rules.
Captures require a focused app-owned window, including native app dialogs.
Final crash buffer empty. Focused final screens were visually inspected.

The first native case itself passed; screenshot collection was recovered after
fixing the Windows absolute-Unicode destination path. Installed APK hashes were
verified before continuing. Earlier shared-emulator attempts were discarded after
parallel work installed different APKs; they are not reported as integrated passes.
Dining images use real 2026-10-30 bundled menus in memory only. City bus visual
checks use test-only coordinates; no synthetic production positions were added.

[GitHub Android build](https://github.com/yeongseo03/chargajoe_android/actions/runs/46169607998)
and [native integration QA](https://github.com/yeongseo03/chargajoe_android/actions/runs/46169616353)
both passed on code commit `470eb7ef86bedc3dbb51cf61546b03d00f989932`.
The application source tree is pinned in the evidence report, so later
evidence-only commits can be distinguished from the exact tested code. CI includes
dining and studyrooms at both text sizes in addition to parity, city-buses and
shuttle checks. Local native QA used API 36 and cloud native QA used API 35.

[Integrated installable APK](https://github.com/yeongseo03/chargajoe_android/releases/tag/android-integrated-20261129)
was published with the tested source tag and verified GitHub asset SHA-256
`f6f028c025cf7a0a341e2a78a0d028460f01c4b0a8128e07a30d9a514ced6662`.
The repository remains private; GitHub downloads require an account with repository
access. The same APK is also provided as a local file. No visibility change.

Limits: Kwanjeong uses an official school-login browser timetable, not a native
per-room aggregate; private post-login content remains unverified. Dental provides
a public calendar, vet's timetable is unavailable and agriculture is telephone-only.
Unknown/error states never imply free rooms. Actual late-night city positions were
empty; physical AR/GPS and real vehicle field conditions remain untested. No
school login/booking submission, production data writes, iOS changes or Play rollout.

Evidence: screenshots/2026-11-29-integration/ and ../design-qa.md.

---

# Android dining feedback — 2026-11-29

The selected first concept is implemented as a native white menu-comparison
list with compact controls, two-menu previews and full details. Search,
account-scoped favorites, prices, open-now, cafe and map/directions remain.
DiningMenuPolicy hides menus for 버거운버거/220동식당/공대간이식당 only in this
tab, retaining their location/hours, and limits 두레미담 to self-corner dishes.
The legacy feed assigns priced order dishes to the self-corner unit; those are
suppressed without changing bundled/shared/map data. Explicit section metadata,
if provided by a later feed, takes precedence over that legacy fallback.

Ran: 60 unit tests, no failures/errors; debug and instrumentation APKs,
lintDebug (zero errors), release bundle. Native dining checks passed at
402dp/100%, 320dp/130%, and 390dp/100%; screenshots and logs are in
../../output/dining-ui-implementation-20261129/. Real October 30 bundle data
was injected in memory only for repeatable UI checks; no fake production menu
or date was added. See ../design-qa.md for the normalized visual comparison.

Resolved at integration: the independent dining check initially encountered the
removed visitReminders feature-path marker in the shared worktree. The integrated
metadata now records the retired alarm cleanup and explicit Android overrides;
source/resource/RPC checks pass. Original source pins remain unchanged.

# Latest iOS public app port — 2026-11-28

Source: `myunlee133-beep/charg_a_joe_app@b7cb1f4602893fdeb042783a6aa705349dfa3e93`.
Android base: `63a753e150b3b0dcaeb31d3930cdd4fd58a77c33`. Both remote main heads
were rechecked before publication. The explicit current request supersedes the
historical account-first/five-tab presentation: launch now opens the public map
and the bottom bar contains Home and Dining, as current iOS does. Existing
account storage, server identity and authenticated APIs remain intact.

Implemented native counterparts cover building/amenity/floor/lab/cafe navigation,
official photos and menu images, local tasks and reminders, timetable conflict
validation and weekly grid, Seoul-local free periods, nearby usable spaces,
schedule map/routing, nine treasures, proximity foxes, collection and optional
ARCore camera/world anchoring. Only the source's empty-reference-image discovery
mode is currently active; no landmark photo recognition is claimed. The same
39 media originals are pinned by source path and SHA-256, together with 157
reference files and the unchanged shared public Supabase/RPC contracts.

Ran: check_parity.py; 58 unit tests, zero failures/errors; assembleDebug;
assembleDebugAndroidTest; lintDebug (zero errors, 52 warnings); bundleRelease
and lintVitalRelease. ARM64 Kakao and both ARCore ELF libraries have 16384-byte
LOAD alignment. The existing registered development certificate was reused
(`LmzQvCVOO95bh3xBPCPA591gNIA=`). No new signing key was generated. The AAB
uses the existing version and is an unsigned verification artifact, not a newly
signed Play delivery.

Ran: API 36 Google APIs emulator with ARM64 native bridge, 402dp/100% text and
320dp/130% text. Eleven native groups passed in both configurations:
public two-tab entry and actual Kakao SDK readiness, short-brand search,
building/category/pharmacy navigation and intercepted ACTION_DIAL, native amenity
map groups, cafe/menu originals, professor/lab search and disclosure/back state,
task persistence, timetable/free periods, treasure filters and opening/reload,
and original dining controls. Task completion filters, reminder registration/edit cancellation, facility status,
nearby spaces, indoor information, official guide and the native schedule map
also passed. The final local crash buffer is empty; no ANR was reported.
Native UI actions are dispatched through Android views; no web mockup is used.

Ran: seven separate shuttle regression groups. Six captured records contain one
controlled confirmed-movement change; five unchanged vehicles remain hidden.
The moving SDK label retains identity through missing/outlier/error responses,
filter and lifecycle round trips, then moves only after confirmed coordinates,
expires at the original observation's 20-second age and recovers after movement
is confirmed again. Fourteen stop pins remain and the SDK route-line count is
zero. The 180-second parking rule has an additional unit regression. Test-only
replay data is kept in androidTest, never production fallback code.

Source visual evidence: iOS Actions run 45942942011 / artifact 15174540756
(`3550f80d65f39cc8c0ef3df3c1a537c2813331fb`). Git tree comparison confirms the
building, facility, cafe and campus-planner product files are unchanged between
that head and the current source. Those native originals were compared with
Android renders; matched media, header hierarchy, chips, menu/detail actions and
local planner states were reviewed. Current-head iOS reference run 46057852862
passed and captured Home, Dining, treasure dex and the AR fallback from the exact
b7cb1f4 source. Original PNGs and source-revision hashes are committed under
`screenshots/2026-11-28-parity/ios-current/`. Comparing these native renders led
to final locked-art padding, fox aspect ratio, clue border/color, capsule action,
source-sized sound icon and Home/Dining toolbar-icon refinements. The final production build, 58 tests,
lint and both local native viewport suites passed again after these refinements.

Cloud Android builds 46056008698, 46056664680, 46057619606 and 46057852336 passed.
Native cloud runs 46057516598 and 46057619497 also passed: eleven groups at each
viewport and seven shuttle regression groups on API 35. Their last production
base is 7054b1b; the final treasure paint refinements were separately rerun locally
on API 36. Compact cloud test transcripts and provenance are committed alongside
the screenshots.

Reference-build qualification: the unmodified upstream AR delegate fails at
LandmarkAR.swift:420 with an ambiguous-expression compiler error even after
regenerating its project.yml. The disposable Simulator job excludes only that
unreachable image-anchor delegate method on Simulator, retaining all SwiftUI
views, original assets and the genuine unsupported-device/fallback path. Its
empty target-image group supplies no reference images. No iOS repository or
pinned source snapshot is modified. The complete failed compiler log remains in
run 46057517331 and the successful capture workflow records the precise guard.
Evidence: `screenshots/2026-11-28-parity/` and `../design-qa.md`.

Final local captures include authenticated native basemap tiles, overlays and
the schedule-map preview. Cold-start captures initially lacked tiles; final
network availability does not certify all device/offline tile conditions.
ARCore world tracking, live camera alignment, actual GPS/proximity, notification
delivery while powered off/dozing and real weekday shuttle movement require
physical-device checks. Emulator AR captures exercise the genuine unsupported-
device gradient/chest path. System fonts, permission screens and platform icons
are Android equivalents, not copied Apple fonts or a pixel-identity guarantee.
The previously requested Android fresh-position/error protection is deliberately
retained even though current iOS clears its tracker on a transient request error.
No production accounts, authentication emails, quest/financial writes, database
migrations, iOS repository changes or Google Play publishing were performed.

---

# iOS main PR #14 integration — 2026-11-21 (verified scope)

iOS main f59bddc10b9cc19d060b6114a539c03b63b6a4c7 was reconciled into the
native implementation. Its entire tree equals PR #14 head 9351fb50a4ba; the
Swift/model/URL/validation/test/project/CI diff and existing Java port were
reviewed. The 53 imported references and public contract source SHA now match
applied.json. Shared Supabase settings, enriched catalog and other bundled data
are unchanged. PR #14's pin remains provenance; PRs #15/#16, the account overlay,
personal activity hub, separate Android Kakao key, five tabs, original app icon
and stops/vehicles without a shuttle route line remain preserved.

Native map layout now uses actual card bounds and confirmed SDK padding. Root,
header and card observers ignore unchanged bounds, avoiding repeated layout/posts.
The latest geometry is reconciled with bounded cancellable padding retries; the
300ms native camera animation remains. Whole-viewport building selection projects
coordinates consistently while retaining the 32dp AND 45m limit, precise POI/
label priority and the current filter. Compact controls avoid the selected pin.
Planner transport labels use 14sp with compact symmetric padding so all choices
fit on one line at 320dp with 130% text; the 48dp controls and route semantics stay.

Passed locally on the tested production code: all 49 unit tests (zero failures,
errors or skips); assembleDebug; assembleDebugAndroidTest; lintDebug (zero errors,
33 warnings); bundleRelease and lintVitalRelease. check_parity.py passed after
native verification and the applied marker advance: 53 source hashes, 52 RPCs,
shared Supabase/resources, 19 pinned account/quest RPCs and all map PR references.
The unsigned AAB at the existing version is a build check, not a newly signed
release bundle. No release version/key change or Play upload was performed.

The final native candidate was 583bd804f27e7e93af642ecca2b7d787145924d9:
- Android build passed: https://github.com/yeongseo03/chargajoe_android/actions/runs/44876032059
- Native map/shuttle QA passed: https://github.com/yeongseo03/chargajoe_android/actions/runs/44876032073

Both 402dp / 100% text and 320dp / 130% text passed all seven map groups: actual
SDK building touch/filter preservation, expanded-card geometry and control
non-overlap, facility search/details, intercepted ACTION_DIAL, museum notice,
planner endpoints/swap/transport, and actual visible Kakao web continuation plus
external-scheme blocking/error/retry/close. Both reached the official mobile
publicRoute page with the requested endpoints. PixelCopy also confirmed the
selected pin in the SDK SurfaceView; text-layout assertions confirmed all three
transport labels fit without wrapping/ellipsis and the selected option is current.
Captures wait for a committed Android window frame, preventing stale visual states.
Seven separate shuttle fixture groups passed, including stable identity, transient
error retention, genuine fixture coordinate movement, 20-second expiry/recovery
and absence of a route line. Fixtures remain in the separate androidTest APK.

Native runtime coverage is Google APIs API 35 x86_64 with the ARM native bridge,
804x1748 and 640x1748 pixels at density 320. CI warms/unlocks the disposable device
and disables system window animations; timing/transition identity is not certified.
The successful run's crash buffer is empty and boot diagnostics report no ANR.
The earlier API 36 run 44874323521 failed before any touch: both captures show a
System UI ANR and app focus=false. It is preserved as failed infrastructure,
not counted as app success. API 36 remains selectable in workflow_dispatch, but
successful API 36 runtime coverage is not claimed by this integration.

Reviewed native captures/protocols and report.json are under
sync/screenshots/2026-11-21-main-directions; the API 36 failed evidence is separate
inside that folder. Raw diagnostics stay ignored under .local/nov21-ci. The
2026-11-20 failed checkpoint/evidence is retained below as resolved history.

The iOS planner reference is from the exact merged product source, not a confirmed
App Store release. It supports comparison of information hierarchy and actions,
not whole-app pixel identity. The existing App Store baseline question remains
unanswered and was not repeated. Basemap tile/network completion, subsequent real
navigation/GPS, physical devices, other OS versions and weekday shuttle operation
remain field-test limits. No production account/email/quest/bank writes, SQL/data
changes, iOS repository modifications or credential publication were performed.

---

# Historical checkpoint — 2026-11-20 (resolved on 2026-11-21)

This section records the failed checkpoint before the verified integration above.
Its resume steps and unchanged-marker statements describe that earlier state.

Incoming iOS main is f59bddc10b9cc19d060b6114a539c03b63b6a4c7, merging PR #14.
Its full tree equals the pinned PR head 9351fb50a4ba; all nine PR #14 reference
hashes match exactly. Reviewed the actual Swift view/URL/validation/model/call-site,
preview, test, Xcode project and CI diff. Existing native directions/planner entry
points already implement these features. PRs #15/#16, the real account overlay,
personal activity hub, separate Android Kakao configuration and Android overrides
are preserved. No new shared UI framework or iOS changes were introduced.

tools/sync_ios.py imported 53 references and the contract source SHA into the
working tree. Shared Supabase configuration/data and the enriched building catalog
are unchanged. These imports remain pending; applied.json stays at 4ea2e739522b.
check_parity.py was executed and correctly rejected the applied/imported SHA
mismatch. That guard was not bypassed and is not reported as a pass.

Local Gradle checks passed on candidate 34fca4d: all 49 unit tests (zero failures,
errors or skips), assembleDebug, assembleDebugAndroidTest, lintDebug (zero errors,
33 warnings), bundleRelease and lintVitalRelease. The unsigned AAB at the existing
version is a verification artifact, not a newly signed distribution bundle.

Native QA has not passed. Local API 36/WHPX cold starts suffered a System UI ANR
and later boot stalls. Remote checkpoint eb5b600 passed the first real SDK building
tap/filter and expanded-card steps but failed the later facility-search card
transition. Its seven captured-fixture shuttle regression groups passed separately.
Checkpoint d06b726 failed the initial 402dp building tap despite a ready/resumed/
clickable map and correct target projection. Its 320dp invocation returned no
result for over eight minutes; the run was explicitly cancelled, and shuttle did
not run there. An empty crash buffer does not establish responsiveness.

The native candidates expose and address actual stale layout geometry: a posted
padding calculation can run before the new card is laid out. Card bounds are now
observed directly, while native viewport notifications no longer invalidate
already-correct padding and trigger repeated requests. Earlier eb5b600 diagnostics
contained 285 setVirtualViewport requests. The original 300ms camera animation,
bounded padding retry, exact-label/POI priority, 32dp AND 45m building selection,
filter retention and stops/vehicles without a route line remain. Touch and catalog
points are projected through the same SDK pixel space. Compact controls move away
from the centered pin on narrow screens. Root/header/card layout observers now
ignore unchanged bounds: Android View.layout can notify listeners for a required
layout even without a bounds change; unconditional child setLayoutParams calls
otherwise cause a repeated layout/post cycle. See the framework View.java
layout implementation at android.googlesource.com/platform/frameworks/base.

The instrumentation waits for SDK input, padding and camera completion, injects
real-duration touches, and asserts viewport/control/marker non-overlap. Native CI
now bounds each invocation to 180 seconds, resets the app between scenarios and
clears earlier screenshots. Failure still fails the job; timeouts are not passes.

Latest candidate: 34fca4dc17d1808bdabc69cb34d43761be54219a on
codex/ios-main-2026-11-20-layout. Final candidate Android build passed:
https://github.com/yeongseo03/chargajoe_android/actions/runs/44699854229
Its native QA completed with FAILURE, not a pending or successful result:
https://github.com/yeongseo03/chargajoe_android/actions/runs/44699854099

At 402dp, the real tap/filter, expanded building and facility-search/card viewport,
marker/control geometry, dial intent, museum notice and planner/swap/transport
assertions completed (six preliminary groups). It then failed at the visible
continue-without-install step: the mobile route was not reached within 15 seconds.
The failure capture remains on Kakao's landing page with the blocked external-app
message. Whether this is a moving DOM/tap target or actual navigation failure is
unresolved; do not weaken the allowlist or synthesize a bridge URL to pass it.

At 320dp / 130% font, the initial injected SDK tap did not select the building,
despite a ready/resumed/clickable map and target projection (320,768). None of the
later narrow-screen flows passed in this run. The seven independent shuttle
regression groups passed using captured test-only fixtures. The latest app crash
buffer is empty. The map checks now return results instead of hanging, but neither
whole map scenario passed. Some captures precede complete basemap/marker drawing;
the student-hall capture does not certify stable selected-marker rendering.

Earlier bounded run 44697719241 timed out in both map scenarios after initial
selection; shuttle passed. Its crash buffer held a google.android.as SIGABRT,
not an app crash trace. Superseded run 44698741165 was cancelled by CI concurrency
for the layout-guard revision and is not counted as success.

Downloaded raw diagnostics remain ignored under .local/nov20-ci. Selected failed
protocols, partial-flow captures and report.json are preserved under
sync/screenshots/2026-11-20-main-directions. Native candidate commits are on the
remote verification branch; imported references, contract metadata and these
verification notes remain local pending work. No main push or applied SHA advance
was performed. The last fetched Android main is dc22cf39ecec784585a36230391dc2e3fa0608a1.

Resume by inspecting actual SDK frame/touch readiness at 320dp and stable DOM/link
bounds in the directions browser. Record callbacks/current URL and confirm final
marker rendering; do not bypass real touch, synthesize selection, or count a
retry/coordinate assertion as complete rendered behavior. Preserve the pending
imports and overlays, rerun the full required checks after fixing the concrete
failures, and recheck both main heads before a non-force main push. Only then may
applied.json advance to f59bddc10b9c and check_parity.py pass for that baseline.

The actual App Store release/version remains unconfirmed. Pixel identity,
physical-device operation, real GPS and weekday shuttle/navigation operation are
not certified. No production account/email/quest/bank writes, signing-key changes,
iOS repository changes or Google Play upload were performed.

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


# Seoul city bus positions — 2026-11-29

Ran: parity checks; 69 unit tests; debug and instrumentation APK assembly;
lintDebug (zero errors, 51 warnings); bundleRelease and release shrinking.
Production source: 73b953a6b4dd. Cloud Android build 46166970545 passed.
Native API 35 run 46166971634 passed eleven existing map groups at 402dp/100%
and 320dp/130%, seven shuttle groups, and six city-bus groups at each size.
The city checks inspect actual green pixels at projected coordinates, including
after details and lifecycle recovery; reviewed final screenshots show all three
numbered markers above loaded map tiles. The crash buffer is empty.

Limits: the three official route responses were successful and empty overnight.
Native city-marker scenarios use test-only synthetic coordinates; daytime
movement and physical-device GPS were not field-tested. Local API 36 emulator
boot attempts were unsuccessful under host resource constraints; no local
API 36 native success is claimed. No Play release was uploaded.
See [CITY-BUSES.md](CITY-BUSES.md) and the screenshots/transcripts under
[screenshots/2026-11-29-city-buses](screenshots/2026-11-29-city-buses).
