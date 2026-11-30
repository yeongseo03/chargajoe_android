# iOS main → Android

The explicit 2026-11-30 analytics overlay is tracked in analytics-feature.json
and ANALYTICS.md. Preserve its consent/settings, encrypted identity-isolated
queue, QA/production separation and atomic optional withdrawal contract.


The 2026-11-29 user feedback is an explicit Android override: no task/reminder,
upcoming-task, space-recommendation or visit-time-recommendation UI. Building taps
open the photo hub directly. Its tabs are 시설정보 (default), 식당·카페·편의시설,
이용 안내. Preserve this override during future syncs; see AGENTS.md and the latest
VERIFICATION.md entry. Keep existing timetable/favorites and retire old alarms.

The explicit 2026-11-28 request targets current iOS main, including its public
home/dining two-tab presentation, building/amenity/cafe surfaces, local planner
and nine treasures. That request replaces historical account-first/five-tab
presentation requirements. Preserve stored account data and private API guards.
See PARITY-2026-11-28.md and the latest VERIFICATION.md entry. Native UI QA uses
`-e scenario parity` (the previous `maps` selector is an alias), then the separate
shuttle regression. iOS reference capture reads the imported upstream lock so
that reference images can be prepared without prematurely advancing applied.json.

The source of product behavior is myunlee133-beep/charg_a_joe_app:main.
upstream/ is a pinned reference snapshot, not executable Android code.
upstream-lock.json records imported source hashes; applied.json records the
revision implemented in native Android. The two must agree before publication.

## A synchronization run

1. Fetch Android origin/main. Preserve unrelated edits. Use an isolated branch
   or worktree when needed.
2. Fetch the latest iOS main into a temporary clone outside tracked source.
   Compare its SHA with sync/applied.json. If equal, stop without a commit.
3. Read the actual Swift/source diff. Run python tools/sync_ios.py --source PATH.
   It imports public client settings, meals/buildings/route assets, verified-center
   and quest demo data, and source references. Importing alone does not implement
   new native behaviors.
4. Port all applicable UI, business-rule, API, accessibility, and test changes into
   Java. Share iOS's Supabase URL/publishable key and RPCs; preserve session-only
   demos. Reconcile changed resources and remove obsolete references.
   Android uses a separate Kakao app by explicit user request. Preserve the
   KAKAO_ANDROID_NATIVE_KEY repository Secret and ignored kakao.properties;
   never restore iOS's key as an Android default. Supabase stays shared with iOS.
   Compare actual native iOS screenshots with rendered Android screens for UI
   changes. Match the same state and normalize device density/safe areas. RPC
   name coverage and copied Swift files alone do not certify visual parity.
5. Finish the native implementation and run Gradle testDebugUnitTest assembleDebug
   assembleDebugAndroidTest lintDebug bundleRelease plus the relevant native flows.
   After these checks pass, advance sync/applied.json and run python tools/check_parity.py
   against the imported references. Preserve the previous marker if verification
   fails. Record checked scope and limits in sync/VERIFICATION.md.
6. Recheck both remote main heads before committing. Integrate concurrent Android
   changes and rebuild as necessary. Push the verified Android update to main
   without force. Do not modify the iOS source or deploy to Google Play.

## Automatic execution

A Codex scheduled task checks iOS main daily at 15:00 Asia/Seoul and executes the workflow above.
This is agent-assisted native porting, not a Swift-to-Java transpiler. The computer
and Codex desktop app must remain running, the project must remain available, and
GitHub write authentication must work. The schedule belongs to the Codex app and
is not activated merely by cloning this repository.

GitHub Actions independently builds, tests and checks every pushed Android
revision. It also checks for upstream drift every hour and reports the upstream
SHA when native synchronization is pending. Drift detection itself does not
claim that Android has already implemented a new iOS feature.

The workflow makes no production database changes. Using the same Supabase
project makes new sign-ins/data shared; it does not migrate accounts from the
previous Android/web Supabase project.

For native visual references, dispatch Native iOS visual reference in the Android
repository. It checks out the SHA in applied.json and captures all six logged-out
iOS tabs on a macOS simulator. Product views and the iOS repository are unchanged;
only temporary debug tab-selection arguments are added. Download the artifact,
compare it with matched Android renders, and record evidence in design-qa.md.

## User-requested account overlay (2026-11-04)

The user explicitly requested the iOS login/account/quest feature from
codex/login-ui-kakao-qr (88857c6357154ff52103d38fb1c133fb8e1ef7b8).
It is a native Java port, not an advance of the overall main baseline.
sync/account-feature.json pins the source references under upstream-features/account,
five policy bodies, replacement of community_delete_account with account_delete,
and 19 account/quest RPCs. check_parity.py verifies both contracts.

Do not remove this implemented behavior merely because the automatically followed
iOS main still has a demo quest session. Once main includes the feature, reconcile
the native implementation, then consolidate the marker after the full checks.

## User-requested map PR overlay (2026-11-15)

PRs #14 (9351fb50a4ba), #15 (47346a61d85f) and #16 (72cdd708dad1) were
explicitly requested before they merged into iOS main. Their native Android port
is pinned in map-features.json and upstream-features/maps. iOS main f59bddc10b9c
now includes PR #14 unchanged. Its native directions implementation passed
baseline-integration checks on 2026-11-21, recorded in VERIFICATION.md; the PR #14
references remain historical evidence.
PRs #15 and #16 remain explicit overlays, and the account overlay stays separate.
Importing PR references alone never advances the implemented main baseline.

The combined behavior uses PR #15's bounded selection, filter preservation and
visible map viewport, PR #16's offline catalog/details, and PR #14's common
in-app directions browser and route planner. Android-specific shuttle fixes and
five-tab navigation remain intact. tools/import_map_features.py reproduces the
source pins from local ios-pr-14/15/16 checkouts at those exact commits.

The enriched campus_buildings.json overrides the main-baseline resource only.
check_parity.py verifies its pinned bytes and all PR reference hashes. The main
importer preserves that override and stops for reconciliation if a new upstream
catalog changes building coordinates/IDs or enriched details. Once iOS main
contains these features, reconcile the native behavior before consolidating the
overlay and replacing its resource override.

Run the normal Gradle checks plus assembleDebugAndroidTest. The existing native
runner accepts `-e scenario maps` for the building/directions scenarios; without
that argument it runs the shuttle regression. Native rendering and field-test
limits are recorded in VERIFICATION.md, not inferred from source hashes.

Native map CI defaults to a Google APIs API 35 emulator with the registered
development certificate; workflow_dispatch can select API 36. Fresh API 36 boots
have shown System UI ANRs, which are recorded as failed infrastructure checks.
Do not count those runs as app verification. Current QA includes actual SDK marker
pixels, stable physical touch targets, committed UI captures and transport-label
fit at 320dp with 130% text, while preserving network/device limits in VERIFICATION.md.
