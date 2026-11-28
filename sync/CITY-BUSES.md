# Seoul city bus positions — 2026-11-29

This Android-only feature adds 5511, 5516 and 5513 alongside the campus shuttle.
All and Shuttle/Bus show a separate front layer of green, numbered markers.
Tapping a marker shows its route, plate, direction and observation age. The bus
sheet lists each route's independent loading, empty, delayed or error state.
The campus shuttle retains its blue markers and existing tracking rules.

Source: [Seoul's public bus map](https://bus.go.kr/app/). Its public HTTPS
`/sbus/bus/selectBusposByRtid.do` request takes `routeId` and `isLowBus=N`.
The official route search was checked for exact route numbers on 2026-11-29:

| Route | Seoul route ID |
| --- | --- |
| 5511 | 100100250 |
| 5516 | 100100253 |
| 5513 | 100100251 |

`ResponseVO.data.resultList` provides `rtId`, `vehId`, `posX`, `posY`, `dataTm`,
`isrunyn`, `plainNo` and `adirection`. The official map uses the same WGS84
`posY`/`posX` coordinates. `dataTm` and the response timestamp are parsed in
Asia/Seoul. The HTTP server clock and monotonic receipt clock avoid depending on
the phone's wall clock. No API key or additional backend deployment is required.
This is a public website endpoint; upstream response changes can interrupt city
bus positions without affecting the independent shuttle feed.

The three routes poll independently every 20 seconds while the map is active in
All/Bus. Other filters and lifecycle pauses cancel requests. Errors and brief
omissions retain still-fresh per-vehicle observations, while source timestamps
prevent replayed data from extending their life. Invalid coordinates, other
routes, inactive vehicles, malformed timestamps, oversized responses and implausible
jumps are rejected. Observations expire after 90 seconds, including time already
spent at the source. Marker labels keep stable route/vehicle identity; stationary
GPS does not acquire invented motion. No route lines or production fixtures are
introduced.

Custom map labels use SDK-supported zOrders 11000–13100, preserving campus,
treasure, shuttle and city-bus order above the basemap. The old 100–310 values
fell in Kakao's reserved internal 0–999 range, allowing loaded tiles to cover
markers. See the [Kakao label rendering guide](https://apis.map.kakao.com/android_v2/docs/api-guide/label/).

Ran: parity contract checks and 69 unit tests, including 11 city-bus regressions;
debug APK and separate instrumentation APK assembly, lintDebug (0 errors, 51
warnings), bundleRelease and release shrinking. Final production source: `73b953a6b4dd`.

Native scenario: `-e scenario city-buses` verifies all three green numbered SDK
markers, details, retained label identity, filter/lifecycle hiding and recovery,
error states and expiry. It also checks green pixels at each SDK-projected marker
position in the uncovered viewport, before and after details and lifecycle
recovery, so model existence alone cannot pass a hidden marker. It is included in the native map CI workflow at
402dp and 320dp with 130% text. The final [native run](https://github.com/yeongseo03/chargajoe_android/actions/runs/46166971634)
passed all six city-bus groups at both sizes, including actual rendered-pixel
checks before/after details and lifecycle recovery. Eleven existing map groups
at each size and seven shuttle groups also passed. The crash buffer is empty.
The [Android build run](https://github.com/yeongseo03/chargajoe_android/actions/runs/46166970545)
also passed. Reviewed screenshots, transcripts, source/artifact hashes and limits
are in [screenshots/2026-11-29-city-buses](screenshots/2026-11-29-city-buses).

Live-source limitation: all three official route responses were successful and
empty around 01:12 KST. The populated schema was independently verified against
the same official endpoint's active night-bus response. Night buses are never
configured in production. Native marker fixtures are exclusively in androidTest;
physical-device GPS and daytime movement on the three requested routes require
field verification. No release version, signing key or Play listing is changed.
