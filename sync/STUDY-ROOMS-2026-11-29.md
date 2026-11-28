# Study-room schedule verification — 2026-11-29 KST

Baseline: Android main `83b0799911c1c60ea326c7d3cb5bbb820916b189`.
Feature: `codex/study-room-status-20261129`.
The iOS baseline and synchronization markers are unchanged.

## Ran — passed

- `python tools/check_parity.py`: 157 source hashes, 52 public RPC contracts,
  account overlay and all three map overlay pins pass.
- `testDebugUnitTest`: **62 tests, zero failures/errors**, including source
  routing, building mapping, school browser routing and hostile URL tests.
- `assembleDebug`, `assembleDebugAndroidTest`, `lintDebug`, `bundleRelease`.
  Lint: zero errors and zero findings in the new study-room classes. The release
  bundle is a validation artifact; release signing/Play submission is separate.
- Native `scenario studyrooms` on API 36, x86_64 with ARM native bridge:
  **402dp / font 1.0** and **320dp / font 1.3** both passed.
  - Home entry and four library access states.
  - Operating hours remain distinct from actual bookings.
  - Public Dentistry calendar loaded over the network in the app.
  - Blocking WebView network requests displays unknown availability, never free
    rooms; browser fallback launches the official HTTPS link.
  - Kwanjeong launches a browser Custom Tab intent for its official HTTPS URL.
    The external browser action is intercepted in the automated test, without
    submitting credentials or reservation forms.
  - Kwanjeong building's initial detail page and home search both expose the
    study-room timetable action.
- Final QA run added no application crash-buffer entries. Display size, density
  and font settings were restored after testing.
- Visually inspected native normal-size, large-font and building entry captures.
  The directory scrolls and the source chips scroll horizontally at narrow widths.

Sanitized native screenshots, instrumentation results and report are under
`screenshots/2026-11-29-study-rooms/`. Calendar screenshots/exports and raw browser
logs are deliberately not published, to avoid republishing attendee text or SSO
request data.

## Source and authentication limits

This feature displays **official timetables**, not an independent native API
aggregation. No working anonymous Kwanjeong room-availability endpoint was found.
The official facility HTML endpoint returns guidance and booking links only.

An embedded-browser trial exposed an HTTP SSO form action in the official
`SSOService.do` response. Kwanjeong therefore uses standard browser Custom Tabs,
sharing the browser's school session, rather than weakening the app WebView's
HTTPS policy or modifying authentication messages. See `../docs/study-rooms.md`.

**Not verified:** a real school login, the authenticated room/date selector,
reservation creation/cancellation, physical-device SSO interoperability or live
native room aggregation. No school account or authenticated reservation was
available for those checks. A supported library read API or separately authorized,
tested session integration is required for a native per-room availability table.

Veterinary's published guide returned no timetable content during investigation;
Agriculture publishes a telephone contact only. Both remain explicitly unknown,
with inquiry routes. Empty calendars do not establish room availability.

No production accounts, emails, reservations, database migrations, secrets,
release keys or store releases were created or changed.
