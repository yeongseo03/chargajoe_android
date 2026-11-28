# Study room schedules

## What is implemented

- Home's **스터디룸** action and study-room search results open a native directory.
- Central Library (#62/#62-1), Veterinary Library (#81), and Agriculture (#200)
  building details and facility status link to the corresponding directory entry.
- Kwanjeong opens the **official authenticated reservation website in a browser Custom Tab**.
  The user signs in at SNU and uses its room/date selector and reservation timetable.
- Dentistry opens the official public weekly calendar, with Seoul time selected.
- Veterinary's official status link and Agriculture's telephone-only access are
  explicitly marked as unverified/unavailable schedules.
- Hours are labelled as operating guidance, never as free/booked time slots.
- Public embedded schedules use uncached website loads. The refresh button reloads
  the current page. Kwanjeong uses the browser’s own live page and reload control. No automatic polling reloads a login or reservation form.
- Connection errors are displayed as unknown availability with retry and browser
  fallback. No generated room list, empty schedule, or fake availability is used.

This is a live **official timetable viewer**, not an independently aggregated
native room availability API. The app neither reads the timetable DOM nor
extracts credentials, cookies, tokens, or reservation records. School SSO uses AndroidX Browser Custom Tabs (falling back to the default browser).
This keeps authentication in a compatible browser and can use the user’s existing
school browser session. Public embedded pages also offer **브라우저로 열기**.

## Source investigation — 2026-11-29 (Asia/Seoul)

1. [SNU Library facilities](https://lib.snu.ac.kr/using/places-carrel/places/)
   issues an anonymous GET to
   `https://lib.snu.ac.kr/using/facility/?libcode=&type=F002`.
   HTTP 200 returns four group-study facility entries and their operating hours,
   rules, contacts, booking and status links. It does **not** return individual
   rooms' bookings. This HTML endpoint supplies guidance, not live availability.
2. Kwanjeong's booking link is
   `https://k-rsv.snu.ac.kr/NEW_SNU_BOOKING/LibLogin1.jsp`.
   The anonymous response initiates SNU SSO; `/NEW_SNU_BOOKING/pc` returns a login
   form. No working anonymous Kwanjeong room schedule API was identified.
   No credentials, invented sessions, or authentication bypass were attempted.
   Runtime inspection found that `SSOService.do` generates a form with an
   `http://nsso.snu.ac.kr/sso/usr/login/link` action, incompatible with the app’s
   HTTPS-only embedded browser. School booking therefore opens in a standard
   browser tab; the app does not rewrite SSO messages or weaken WebView policy.
   The authenticated room selector/SSO completion cannot be certified without a
   school user's login. Native aggregation would require a supported read API
   from the library, or a separately authorized and tested user-session contract.
3. Dentistry's **신청현황보기** points to public Google Calendar ID
   `jqae22130lgsuifl9mj552usvo@group.calendar.google.com`.
   Its public iCalendar endpoint also returned HTTP 200. Use the official calendar
   viewer to retain calendar semantics and avoid duplicating attendee text.
4. Veterinary's **신청 현황 보기** points to
   `https://libguide.snu.ac.kr/c.php?g=473443&p=4490399`.
   HTTP 200 returned a guide shell with no timetable content during inspection;
   therefore the native directory does not claim a working public schedule.
5. Agriculture lists **이용 문의 880-9040**, without a reservation timetable URL.

Only booking/status links and non-personal guidance are included in source. No
calendar export, attendee details, login state, or account data are bundled.

## Browser behavior

The native host is non-exported. Public WebView top-level navigation accepts HTTPS SNU origins
and the Google Calendar `/calendar/` path only. Userinfo, nonstandard ports,
cleartext, file/content/intent/JavaScript URLs and lookalike hosts are rejected.
TLS errors are cancelled; file/content access, mixed content, downloads and web
permissions are disabled. There is no JavaScript/native bridge or DOM injection.
School booking/login links leave the public WebView for Custom Tabs. The initial
URL is validated; subsequent browser navigation and session security belong to
the browser. The app does not copy browser sessions to its backend. Directions' browser policy is unchanged.

## Verification

See `sync/STUDY-ROOMS-2026-11-29.md` for executed checks and remaining limits.
