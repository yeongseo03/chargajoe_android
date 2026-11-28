> Integrated and verified with the dining, city-bus and study-room tasks.
> See VERIFICATION.md and screenshots/2026-11-29-integration/ for the final
> 75-unit-test / nine-native-run evidence. The candidate hash below is historical.

# Building feedback, 2026-11-29

User override: remove tasks, visit reminders, upcoming tasks, space and visit-time
recommendations. Open building photo/facility hub directly from map and search.
Tabs: 시설정보 (default), 식당·카페·편의시설, 이용 안내. Retail includes restaurants,
cafes, convenience stores, pharmacies and banks/ATMs. Timetable, favorites,
indoor information, operating hours and ordinary directions remain.

Code includes one-time legacy alarm/notification retirement preserving classes
and favorites. Both size suites passed before the last two-line tab-label finish;
the final code compiled with 55 unit tests passing, zero lint errors (54 warnings),
APK/test APK and release bundle. Seven shuttle groups passed. Final tab visibility
was rechecked on the integrated build with all three tabs fully visible; early shared-emulator runs were rejected
because System UI or another task's APK interrupted the run.

The user then requested waiting for the dining, city-bus and study-room tasks and
receiving one integrated APK. This patch was saved separately and then included in the final
integration and APK delivery. Retain all removed-feature overrides while merging.

Immutable local candidate APK SHA-256:
7e0e889c5bfd11eb6e00686c91d23fb8716401a587a6de266021f7c9d517fa3b.
