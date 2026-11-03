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

Pending: capture and compare the remaining four native iOS tab references with
workflow ios-reference.yml, and refresh evidence after final logo/name fix.
final result: blocked
