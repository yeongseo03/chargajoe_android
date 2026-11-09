# iOS main → Android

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
5. Update sync/applied.json to the imported revision after implementing the port.
   Run python tools/check_parity.py and Gradle testDebugUnitTest assembleDebug
   lintDebug bundleRelease. Revert the applied marker if checks fail. Smoke-test
   changed screens and record limits in sync/VERIFICATION.md.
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
