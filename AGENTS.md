# Android follows iOS main

## Explicit AR game and campus quests (2026-12-15)

Keep the public Game tab and connect the original treasure game with quest
requests, solutions and map pins. Use the existing account-gated quest RPCs for
requests, participation, result review and transactions. Keep the optional AR
visit separate from explicit result submission and treasure discovery. Use local
timetable data to estimate quest detours between adjacent classes. Preserve the
previous task/reminder removal and do not send timetable data to the server.
Run `quest-game` instrumentation and the original `parity` treasure checks after
changes to this flow.

## Explicit dining-screen feedback (2026-11-29)

The user selected the first menu-comparison concept: white grouped lists,
compact date/meal controls, aligned prices and two-menu previews that open the
complete menu. Preserve search, account-scoped favorites, price/open filters,
cafe access and map/directions. Use a darker orange for accessible selected text.
In the dining tab (including its menu search and detail), suppress menus for
버거운버거, 220동식당 and 공대간이식당; keep their location/hours available.
For 두레미담 expose only 셀프코너, excluding the incorrectly classified priced
주문식 rows in the legacy feed. DiningMenuPolicy owns this presentation rule.
Do not remove the shared catalog or change other map/building surfaces.

## Explicit building-screen feedback (2026-11-29)

The user's latest feedback overrides the corresponding iOS planner/building UI.
Remove tasks, visit notifications, upcoming-task previews, space recommendations
and visit-time recommendations. Cancel legacy alarms/notifications on upgrade;
preserve timetable classes and building favorites. Do not reintroduce these
removed features during iOS synchronization.

Building taps and building search results open the photo hub directly, with no
intermediate compact card or "건물 상세" button. The hub has three tabs in this
order: 시설정보 (default), 식당·카페·편의시설, 이용 안내. The second tab includes
convenience stores, pharmacies and banks/ATMs alongside restaurants and cafes.
Keep timetable editing, normal directions, indoor directory and factual operating
information. This is an Android-only product change; do not edit the iOS repository.

## Explicit city bus positions (2026-11-29)

The user requested live Seoul city buses 5511, 5516 and 5513 alongside the campus
shuttle. Preserve CityBusFeed/CityBusState and the separate green numbered vehicle
layer in All and Shuttle/Bus views during future iOS synchronization. City buses
use the official Seoul public map HTTPS feed and actual WGS84 coordinates, never
the shuttle schematic projection. Source vehicle timestamps are in Asia/Seoul;
replayed data must not renew observations. Keep per-route cancellation, independent
failure handling and 90-second source expiry. Empty
or failed sources must never generate synthetic production positions. The shuttle
retains its own blue markers and existing freshness/movement rules. Native QA
fixtures belong exclusively in androidTest; run the city-buses instrumentation
scenario as well as existing shuttle regression after map changes.

The 2026-12-15 iOS alignment uses a 10-second city bus poll and the original
18 by 27 vehicle art at zoom 15 and above. City bus numbers stay upright in
separate badges at zoom 17 and above. Keep one native label per vehicle and
update it in place. The official iOS path asset may interpolate its displayed
position between accepted observations, while the raw coordinates and source
freshness stay in CityBusState. Keep errors, filter and zoom changes from
discarding fresh observations. Location fixes update the position arrow and
nearby treasures without rebuilding map chips and stop markers.

## Integrated study-room sources (2026-11-29)

The user requested one APK combining building feedback, selected dining UI,
city buses and study-room timetables after the parallel tasks complete. Preserve
all four Android overrides on future iOS syncs. Study-room entry remains in the
Home filter/search and applicable library building Facilities/status pages.
Kwanjeong opens the official SSO timetable in a browser tab; native room-by-room
automatic aggregation and private authenticated content were not implemented or
verified. Dental has a public calendar; unavailable/telephone-only sources must
remain explicit and must never be reported as vacant. Do not submit bookings or
credentials as part of tests. Run parity, dining, studyrooms, city-buses and default
shuttle instrumentation for integrated changes, at normal and enlarged text.

## Current explicit 1:1 request (2026-11-28)

The user requested a complete port of latest iOS main into Android and pushing
the result. Latest main is the public home/dining two-tab build. That explicit
request supersedes the historical account-first and five-tab presentation below;
keep private account APIs and stored user data, but do not insert old account or
quest screens into the new public launch, except for the explicit public Game tab
added on 2026-12-15. The catalog now lives in Core/Resources.
The PR #16 resource override is reconciled into current main. Preserve the separate
Android Kakao key and the shuttle source-age/outlier protections. Follow current
iOS's confirmed-movement and 180-second parked-vehicle visibility rules.

The user explicitly authorizes keeping this repository updated from
https://github.com/myunlee133-beep/charg_a_joe_app main, including committing
and pushing tested Android source changes. Do not change the iOS repository.

Read sync/README.md before a synchronization. SwiftUI and Android Java require
semantic porting; copying Swift files or updating a revision is never sufficient
for a native feature change. Preserve source behavior, Korean copy, validation,
navigation, accessibility, location lifecycle, and offline fallback. The public
iOS demo and the existing Android account quest RPCs have different behavior.
Follow the 2026-12-15 Android override for the Game tab.

Use only iOS's public Supabase configuration and RPC contracts. Do not run SQL
migrations, transfer existing production users/data, deploy a release to Google
Play, or commit credentials. Those are outside this synchronization task.

Required checks: python tools/check_parity.py, Gradle testDebugUnitTest,
assembleDebug, lintDebug, and bundleRelease. For screen changes, launch the
app on an emulator, inspect screenshots, check relevant user flows and logcat.
Only advance sync/applied.json after the native port is implemented and checked.
Record remaining verification limits honestly in sync/VERIFICATION.md.

The user explicitly chose a separate Android Kakao Developers app. Preserve
KAKAO_ANDROID_NATIVE_KEY (repository Secret or ignored kakao.properties), and
never replace it with the iOS native key during synchronization. Supabase remains
the same iOS project. Compare native source screenshots and Android renders for
UI changes; do not equate RPC coverage or copied resources with visual fidelity.

Do not overwrite unrelated user edits or force-push. If main advances, integrate
it and rerun affected checks. Push only the files for this task. If a check or
permission blocks progress, preserve work and report the concrete failure.

## Explicit account feature overlay

The user separately requested porting codex/login-ui-kakao-qr from iOS into this
Android repository. sync/account-feature.json and upstream-features/account pin
that authorized feature while applied.json remains the baseline iOS main revision.
Preserve the account-first entry, shared identity, consent and real quest RPC
behavior during future main synchronization even when upstream main has not yet
merged that feature. Never restore local demo acceptance or direct client user keys.
Replace the overlay marker only after the corresponding upstream behavior has been
semantically reconciled and verified. The read-only smoke script must never submit
production accounts, authentication email requests, quest changes or bank records.

## Explicit personal activity hub (2026-11-05)

The user requested My Info as a personal activity hub. Preserve ActivityHub and
HubRules, role-separated quests, own lost/found records, sent/received claims,
own/saved posts, and account-scoped local dining favorites during future syncs.
Do not replace personal lists with unfiltered public tabs or mix another account's
favorites. Existing RPC pagination/visibility limits and local-only favorites
are documented in sync/VERIFICATION.md.

## Explicit Android fixes (2026-11-09)

The user temporarily removed the community (사랑방) bottom tab. Preserve the
five-tab navigation during automatic iOS-main sync; do not restore that tab
without a new user request. Keep existing personal post activity/account APIs.
Use the pinned iOS app icon for launcher, splash and in-app branding. Keep the
centered, equal-width social login captions. Shuttle vehicles use a separate
front layer and a visible status entry; All/Shuttle filter changes retain the
same tracking session. A transient request error must not clear still-fresh
positions, and unchanged operator coordinates must never create fake movement.
Version code 2 has already been uploaded to Google Play. Reuse the existing local
upload key for release artifacts; never create another key or commit key material.
The latest locally prepared signed bundle is 1.1.2 (version code 5), created on
2026-11-15. Bundle generation does not imply Play upload; use a higher version
code for the next separately prepared release.

## Explicit shuttle stability and stops-only map (2026-11-15)

The user removed the shuttle route line from the home map; preserve the stop pins
and vehicle layer without restoring a route overlay during future iOS syncs.
ShuttleFeed validates source timestamps and owns each cancellable connection;
ShuttleState rejects replayed/out-of-order snapshots; CircularTracker retains
per-vehicle last good positions through brief omissions/outliers. Preserve those
boundaries and the 20-second source-age expiry. Do not renew stale observations
from repeated responses, invent motion for unchanged coordinates, or describe
schematic estimates as GPS. Captured replay data belongs only in androidTest,
never in production fallback code. Keep the existing registered development
certificate when testing Kakao Maps; a newly generated debug certificate is not
automatically authorized by the Android Kakao app.

## Explicit iOS map PR overlay (2026-11-15)

The user requested native Android equivalents of iOS PRs #14, #15 and #16 and
merging them into Android main. sync/map-features.json pins those separate PR
heads and their references under upstream-features/maps; applied.json remains
the independently followed iOS main baseline. Keep the offline enriched catalog,
facility/English search, bounded building/POI selection, filter preservation,
visible building viewport and compact controls. Preserve the shared in-app map
directions browser and building-to-building planner, including endpoint swapping,
transport choices and blocked external-app/store navigation. Phone actions open
ACTION_DIAL, never place calls. No JavaScript/native bridge is exposed.

check_parity.py verifies the explicit resource override. sync_ios.py preserves it
and requires reconciliation if upstream changes building identity/coordinates or
the enriched details. Consolidate the overlay only after the corresponding iOS
main behavior has been reconciled and checked. Do not restore external directions,
the community tab, or the shuttle route line while merging later iOS changes.

PR #14 was merged unchanged into iOS main f59bddc10b9c on 2026-11-20. Its
baseline integration passed native/contract checks on 2026-11-21, recorded in
sync/VERIFICATION.md; retain
the PR #14 pin as provenance. PRs #15 and #16 and the account feature remain
independent overlays. A main merge of one PR does not authorize dropping the others.
