# Android UI review — 2026-12-16

Reviewed the public Home, Dining and Game tabs and the building photo hub,
study-room directory, timetable, route planner and treasure collection.
The previous APK was also rendered at 320dp with 200% system text.

| Priority | Observed in the previous APK | Change |
| --- | --- | --- |
| P1 | Dining clipped the café label and ran filter buttons past the right edge at 320dp/200%. | The café button grows with its label. All four filters can wrap to the next row. The orange meal selection and white menu comparison remain. |
| P1 | Fixed-height bottom tabs clipped large labels. | Tab labels can grow vertically, and the bar leaves space for the search keyboard while it is open. |
| P2 | Shortcut cards and recommendations occupied much of the Game viewport, including while searching. | Two compact shortcuts and the toolbar request action keep actions available. A search shows filters and results. Quest cards use a consistent white surface and separate title, location and reward. |
| P2 | The reservation action followed the study-room introduction and operating hours. | The action sits under the selected library and its access status. Operating details follow it. |
| P2 | The building photo sheet could only be expanded by dragging its header. | A labelled toolbar control expands or collapses the sheet. The three building tabs keep their order and scroll position when switched. |
| P3 | Home's trailing shortcuts were past the wide filter row. Three columns squeezed treasure clues at 320dp. | An always-visible map menu lists filters and shortcuts. Treasure clues wrap in two columns on narrow screens or at larger sizes. |

Native screenshots and verification are recorded in [sync/VERIFICATION.md](sync/VERIFICATION.md).

---

# Integrated campus UI — 2026-11-29

Final native 402dp/100% and 320dp/130% screens were inspected after merging all
four tasks. Building taps open the original photo hub directly. Three equal-width
hub tabs keep Facilities, a two-line retail/amenities label and Guide visible
without horizontal scrolling, including enlarged text. Retired tasks/notifications/
recommendations remain absent. Retail contains convenience, pharmacy and ATM filters.

Dining retains the selected first white menu-comparison concept, readable wrapped
rows, orange selection, summary/detail and menu exclusions. Study-room entry is
available from Home/search and relevant library Facilities/status; authenticated
sources are clearly separated from public calendars and unknown availability.
Green numbered city-bus markers visibly render above basemap tiles; blue campus
shuttle/stops retain their independent layer and freshness behavior.

Nine integrated native runs passed; 75 unit tests passed; final crash buffer empty.
Screenshots of real bundle dates and test-only bus coordinates are labeled as
such. No school credentials/reservations or physical bus/GPS/AR field tests.
See sync/screenshots/2026-11-29-integration/ and sync/VERIFICATION.md.

---

# Dining menu-comparison redesign — 2026-11-29

final result: passed

The user selected the first generated menu-comparison concept and requested
tab-scoped menu exclusions. This Android feedback supersedes the older iOS
DiningView presentation. Historical verification below is preserved.

Visual target: ../output/dining-ui-concepts-20261129/01-menu-comparison.png.
Comparison: ../output/dining-ui-implementation-20261129/design-comparison.png.
Final native capture: ../output/dining-ui-implementation-20261129/390dp-reference/01-menu-comparison.png.
The source is 852×1846 pixels. The reference viewport capture is 780×1784;
excluding its 48px top and bottom OS areas gives 780×1688, or 390×844dp at
density 2. Both app-content regions were normalized to 390×844 in one comparison.
The mock's illustrative November 30 menu differs intentionally from the real
October 30 bundled menu used only by instrumentation. Production defaults to
the current Seoul date and keeps the original endpoint/cache.

| Fidelity surface | Review |
| --- | --- |
| Typography | Native Korean sans-serif, strong heading/restaurant hierarchy, readable menu names, bold tabular disclosed prices; 130% text wraps without fixed row heights. |
| Layout | White grouped surface, neutral separators, combined date/meal controls, search and one scrolling filter row, two-item previews, full-menu disclosure. Compact/large-text controls stack; all content scrolls above bottom navigation. |
| Colors | White/neutral canvas and orange selection; selected fill and search hint were darkened for text contrast. Home retains teal; Dining uses orange. |
| Assets | Existing native vector icons; stars preserve the app's favorite semantics. No screenshot-as-UI, generated food photographs or replacement logo. |
| Copy/content | Real source restaurant names, prices and missing-price states. Three restaurants keep location/hours but expose no menus in the tab or its detail/search. Dure order-menu prices are excluded while self-corner dishes remain. |

Fixed during QA: punctuation-only feed entries could render a colon as a menu;
they now become a normal empty-menu state. Hint/selected text contrast was
strengthened. The extra preview count and 48dp controls intentionally use more
space than the illustrative mock. No remaining P0/P1/P2 visual findings.

Ran: 60 unit tests (0 failures/errors/skips), assembleDebug,
assembleDebugAndroidTest, lintDebug (0 errors; 55 existing project warnings,
none in DiningScreen/DiningMenuPolicy), bundleRelease; git diff --check.
Native dining scenarios passed at 402dp/100%, 320dp/130%, and the final
390dp/100% reference viewport on the isolated API 36 ARM-bridge emulator.
Covered list/detail exclusions, Dure self-only, hidden-dish search, favorites,
disclosed-price filtering, meals, date picker and open-filter reset.
The final two-viewport run's crash buffer was empty.

Limit: check_parity.py was run and reaches a pre-existing visitReminders
assertion because a separate authorized local change removes that feature.
This UI task does not restore reminders or advance sync/applied.json.
No physical-device/GPS, store publishing or account/server writes were performed.

# Latest iOS app correspondence — 2026-11-28

The user's current request targets iOS main `b7cb1f460289`, including its public
Home/Dining two-tab build. Previous account-first and five-tab screenshots below
are historical, not the target for this port.

Native source building/pharmacy/cafe captures come from iOS run 45942942011 at
`3550f80d65f3`; their relevant product files match latest main. Original images
are bundled byte-for-byte (39 source-path/hash pins). Android captures use the
actual installed native app at 402dp and 320dp/130% text, with OS safe areas kept
visible. The source screenshots and candidate captures are in
`sync/screenshots/2026-11-28-parity/`.

Corrections made during comparison: public navigation and absence of the old quest
peek; 44dp map chips and facility groups; short-brand search; building photo crop;
source-colored wrapping amenity badges; building hub tabs and compact map card;
side-by-side directions/dial actions; complete-card cafe menu touch target;
source lab topics/disclosure and preserved back/search state; pending/completed
local tasks with fixed add action; timetable/free periods; nine original locked
silhouettes and clue/grade hierarchy; original AR badge/fox/chest and reveal.

Current source b7cb1f4 was also rendered natively by iOS reference run
46057852862. Its Home, Dining, dex and AR fallback originals are in
`sync/screenshots/2026-11-28-parity/ios-current/`. The final comparison corrected
locked-art inset, the fox's natural aspect ratio, clue gold/cream treatment,
capsule action border and the 52dp sound icon. Home treasure/directions and Dining
cafe controls now also use icons matching the source roles. Compact headers keep
these labels on one line at 320dp/130% text. Both local viewport suites passed
after these visual refinements. Safe areas remain visible in the originals:
iOS reserves 62pt above its content and Android reserves 24dp on the test device.
The iOS capture has a Simulator-only guard around the upstream uncompilable,
unreachable image-anchor delegate; source views/assets/fallback stay unchanged.
See sync/VERIFICATION.md for the exact scope of that reference-build adaptation.

Cloud native run 46057619497 passed all eleven flow groups at both widths and
seven independent shuttle regressions on API 35; local API 36 checks independently
passed. Their transcripts/provenance accompany the captures. Physical camera
tracking, GPS proximity and doze-time alarm delivery still require device checks.

The map SDK's building-level amenity pin anchors its round icon at the building
coordinate, shows its count and displays the name at zoom 17+, hiding below zoom
14. Proximity foxes use a separate layer and the source's small fantasy wandering
animation; this is completely separate from shuttle tracking. Bus positions never
acquire invented movement.

Native tests cover view navigation and persistence; visual inspection is separate
from resource/RPC checks. The final captures include native map tiles; physical AR/GPS remain outside this
visual certification. Android text rendering, icons and OS permission UI differ
from iOS. See sync/VERIFICATION.md for complete evidence and limits.

---

# Native directions/map checks — 2026-11-21

Incoming iOS main f59bddc10b9c is the exact PR #14 product source previously pinned
for the native directions feature. Reviewed the native card/planner hierarchy and
actions against the pinned iOS reference, including offline building selection,
endpoint swap and transport choices. This is functional/source comparison; actual
App Store release pixel identity remains unconfirmed and is not claimed.

Candidate 583bd80 passed both seven-group map flows at 402dp / 100% text and
320dp / 130% text, plus all seven independent shuttle fixture groups. The final
320dp planner capture shows all transport labels on one line and the selected
traffic option. The previous clipped label is fixed with compact 14sp button text.
SDK SurfaceView pixels confirm the selected building pin, and geometry assertions
keep it between the header/card without control overlap. Compact controls move
left when needed. Captures wait for a committed UI frame after Java view updates.

Actual finger taps followed the visible Kakao continue link after its page/layout
stabilized; both sizes reached the official mobile route inside the app. External
app schemes stayed blocked; error/retry/close were exercised. Selected-marker,
expanded-card, route-planner and mobile-route captures were visually reviewed.
Native five-tab navigation, branding, personal account features and the stops-only
shuttle map remain; this integration does not certify unrelated screens against
an unidentified App Store release.

Evidence: sync/screenshots/2026-11-21-main-directions/report.json and its native
captures/protocols. CI run 44876032073 passed on API 35; system window animations
were disabled, so animation timing is outside this check. Earlier API 36 captures
show a System UI ANR blocking input and remain failed infrastructure evidence.
Basemap tile/network timing, physical devices and actual GPS/navigation/weekday
shuttle operation remain verification limits. See sync/VERIFICATION.md for details.

---

# Historical checkpoint — 2026-11-20 (resolved on 2026-11-21)

The following failure state is retained as history; current checks are above.

iOS main f59bddc10b9c merges the exact PR #14 source already used by the native
planner. The pinned iOS planner reference is from the same product source, not
an actual App Store release. No whole-App-Store UI match is claimed.

Latest candidate 34fca4d observes actual card bounds, ignores unchanged layout
notifications and reconciles actual SDK padding without viewport-reset feedback.
It retains the camera animation, bounded touch selection, filter preservation,
compact controls, five tabs and stops-only shuttle map. Local tests/builds and
remote Android build passed. Native run 44699854099 completed with FAILURE:

- 402dp: Six preliminary groups completed, including actual building touch,
  facility search, both expanded-card viewport/control assertions, phone intent,
  museum notice and planner controls. The actual visible web-continue step failed;
  the capture remains on Kakao's landing page with an external-app blocked message.
- 320dp / 130% font: The first SDK building touch failed. Later narrow-screen card,
  planner and web flows were not verified by this candidate.
- Shuttle: All seven independent captured-fixture groups passed. Real GPS and
  weekday operation are not certified.

The native map checks now return results instead of the earlier layout-loop
hangs, but neither full map scenario passed. Some captures precede final SDK
basemap/marker rendering; the student-hall capture alone does not establish a
stable selected pin. Do not equate geometry checks with complete rendered parity.

Selected protocols and reviewed partial/failure captures are in
sync/screenshots/2026-11-20-main-directions; report.json marks each scope explicitly.
See sync/VERIFICATION.md for the CI links, source comparison and concrete resume
steps. Android main and applied.json remain unchanged while fixes are unverified.
The existing unconfirmed App Store reference question has not been repeated.

---

# Requested Android fixes — 2026-11-09

Scope: shuttle visibility/movement, login caption/footer alignment, the app logo,
and temporarily hiding the community bottom tab. This is an explicit Android
change, not certification against the actual App Store release UI. That release
reference remains unconfirmed. The 2026-11-03 result below is historical only.

Native evidence is in sync/screenshots/2026-11-09-fixes/:

- 01-login.png: canonical magnifying-glass logo and centered social captions.
- 02-login-320dp-font130.png: all three captions align at 320dp width with 130%
  system text; policy links and the direct-payment note remain within the screen.
- 03-home-five-tabs.png: original branding, map tiles, vehicle-count entry and
  five bottom tabs without community. My Info's personal post activity is kept.
- 04-shuttle-live.png and 05-shuttle-moving.png: front-layer vehicle icons and
  live operator-coordinate movement; the whole route fits between the header
  and sheet. The route action precedes the scrollable vehicle summary.
- 06-shuttle-after-filter-switch.png: vehicle tracking after All/Shuttle changes.
- 07-system-app-icon.png: the actual installed package's Android system icon.
- report.json: native flow results, provider-caption bounds and moving IDs.

Environment: API 36, light theme, Korean app copy, 402dp default / font 1.0,
320dp responsive check / font 1.3. Backend writes and real account flows are not
submitted. The public operator feed has coarse schematic coordinates; repeated
positions are intentionally stationary and are not real GPS or arrival estimates.
No physical Play-installed-device or universal device/theme/font-size coverage
is claimed. The separate Play listing icon still requires a store listing update.

---

# Native UI comparison — 2026-11-03

Source: iOS main 4ea2e739522bdb434859b2720e772e4e9980e4a8, native-home-preview
artifact from Actions run 41582183681. Local full source captures:
.local/ios-main-native/home.png and quests.png.
Implementation: .local/final-ui-smoke/01-home.png and 02-quests.png;
other four tabs are also captured in that smoke folder.

Viewport: iOS 402 × 874pt at 3x and Android 402 × 874dp at 3x (1206 × 2622px).
The app content comparison removes iOS's 62pt and Android's 24dp OS status area;
the different OS navigation/safe areas are not app-layout defects.
State: Korean, light, logged out, default quest demos, home filter all and
collapsed sheet. Map tiles need to finish loading before map comparisons.

Comparison history:
- Initial P0: iOS Kakao key denied Android authentication. Fixed by separate
  Android key, verified HTTP 200 and actual SDK map rendering.
- Initial P1: large teal stock buttons, missing home brand capsule, wrong search
  copy, absent filter icons, full-width sheet grip/close instead of visible
  all-quests action, plain quest cards. Replaced with source-sized controls,
  original map pin assets and tinted category card headers.
- Initial P2: Android default min-width/elevation and uncentered button text,
  expanded dining price buttons, concatenated menu/price text. Fixed explicit
  button geometry/gravity, source price thresholds/menu and two-column dishes.
- Runtime regression: compact SVG arc flags were unsupported by Android's
  VectorDrawable parser. All library icons were converted to normalized cubic
  paths. Fresh emulator launch and all-tab interaction checks passed afterward.
- Post-fix combined comparisons: .local/compare-final-home.png and
  .local/compare-final-quests.png. Full native source and implementation are
  presented together, rather than judged from code alone.

Fidelity surfaces:
- Typography: source sizes/hierarchy retained; Android system Korean/Roboto
  rendering differs from Apple's system fonts. No Apple font copied.
- Spacing/layout: capsule geometry, navigation, 20dp quest margins, 22dp cards,
  54dp category icon containers, segmented modes and compact summary/sort rows.
- Colors: source teal 0F7F74, grouped background F2F2F7, category colors and
  9% tinted headers; dining orange and separate prices.
- Assets: original restaurant/stop PNGs are shared byte-for-byte. Standard SF
  symbols use licensed Lucide vector counterparts on Android; no Unicode-glyph
  replacement icons. Platform icon contours are an expected difference.
- Copy/content: source home search, demo quest titles/modes/rewards, dining
  prices (6,000/8,000 thresholds), lost-found and community introduction.

Primary flows: all six tabs, session quest acceptance and result submission,
dining list, lost-found and community authentication boundaries, system back.
No real production login, account deletion, moderator action or GPS field test.

Second reference pass: Android-repository workflow run 41586992777 succeeded,
producing all six native iOS tabs in artifact 13209175031 from the same main SHA.
The only temporary source instrumentation selects the initial tab in DEBUG;
product view source and the upstream repository were unchanged.

Additional P1/P2 findings from this pass:
- Lost-found and profile used inline titles instead of the native large title.
- Lost-found report labels had unnecessary forced line breaks.
- Community fields were 50dp capsules instead of 34dp bordered fields, and its
  disabled login action had an extra opacity treatment absent from the source.
- Dining compared restaurant names lexicographically (301 before 75-1), lacked
  the source's 12dp menu-row rhythm, and used the wrong closed-status wording.
- The profile exposed extra account/legal groups instead of the source's two
  sections. Account operations were retained under the community profile.

These were corrected. Standard icon intrinsic sizes were also made explicit,
and restaurant labels now apply the source's common-unit-prefix rule. Final
post-fix visual evidence and focused regions are stored in
sync/screenshots/2026-11-03/ after the last emulator capture.
Map placement follow-up: the runtime adapter now converts physical pixels to
logical dp before applying the shared layout algorithm, avoids restaurant
footprints only, and uses the same full-map viewport/food anchor as iOS. The
previous adapter included unrelated stops/centers and mixed pixel/point units.
Final map rendering and detail-to-map preview passed after the correction;
post-fix crash buffer contained no fatal exceptions or native fatal signals.

Final evidence (all combined source + implementation inputs reviewed):
- sync/screenshots/2026-11-03/compare-home.png
- sync/screenshots/2026-11-03/compare-quests.png
- sync/screenshots/2026-11-03/compare-dining.png
- sync/screenshots/2026-11-03/compare-lostFound.png
- sync/screenshots/2026-11-03/compare-community.png
- sync/screenshots/2026-11-03/compare-me.png
Focused card typography/assets and header controls:
focus-quests.png and focus-home.png in the same directory. Earlier P1/P2
comparisons are retained as before-home.png and iteration-2-*.png.
The density/crop parameters and source SHA256s are in evidence.json; Android
font scale was verified as 1.0. All six final captures use 1206 × 2622px.

Accepted native-platform differences / P3 follow-up:
Apple system fonts/SF symbols are represented by Android system fonts/licensed
Lucide counterparts, so glyph contours, font metrics, wrapping and shadows vary.
The source public content, palette, control hierarchy and native behaviors are
preserved. The Android OS system bars reserve different space; live bus positions
and vendor map labels also differ by platform/capture time. This pass does not
certify literal pixel identity or authenticated/editor/moderator states. Those
remain outside the six logged-out visual targets reviewed here.

No actionable P0/P1/P2 remains in this reviewed scope. All original high-impact
findings have post-fix visual evidence and runtime checks.
final result: passed
