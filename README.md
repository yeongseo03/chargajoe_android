# 찾아줘 Android

[최신 iOS main](https://github.com/myunlee133-beep/charg_a_joe_app)의 공개 앱을 네이티브 Java Android로 이식합니다. 이번 기준은 `b7cb1f4602893fdeb042783a6aa705349dfa3e93`이며, 검증 완료 리비전은 `sync/applied.json`에 기록합니다. 2026-11-29 사용자 요청에 따른 건물 화면·기능 제외, 식당 UI·메뉴 정책, 시내버스와 스터디룸 연결은 iOS와 별도로 유지합니다.

## 설치용 APK

[2026-11-29 통합 APK 다운로드](https://github.com/yeongseo03/chargajoe_android/releases/download/android-integrated-20261129/chargajoe-android-integrated-20261129.apk) · Android 8.0 이상, ARM64/ARMv7, 기존 등록 개발 서명.
비공개 저장소이므로 GitHub에서 이 저장소에 접근 가능한 계정으로 로그인해야 내려받을 수 있습니다.
건물 피드백·식당 UI·시내버스·스터디룸 작업을 함께 포함합니다. 75개 단위 테스트와 9개 로컬 실행 검증, GitHub 빌드·통합 기기 검증을 통과했습니다. [검증 기록과 제한](sync/VERIFICATION.md)을 확인하세요.

## 현재 앱

- **스터디룸 예약 시간표**: 홈·검색·도서관 건물 상세에서 공식 시간표로 연결합니다. 관정관은 학교 로그인용 브라우저 탭에서 호실별 시간을 확인하고(앱 자체 방별 자동 집계는 미지원), 치의학은 공개 신청 캘린더를 표시합니다. 수의학의 시간표 미확인과 농학의 전화 문의는 별도로 안내합니다. [연결 방식과 출처·제한](docs/study-rooms.md)을 참고하세요.
- **퀘스트 v2 (2026-11-30, Android 전용)**: 홈 · 퀘스트 · 식당 3탭. “관정관에서 출력해 16동으로” 같은 부탁을 픽업→전달 티켓 카드로 보여주고, 내 다음 수업 동선과 가까운 순으로 정렬합니다. 지도는 ‘퀘스트’ 필터에서만 금액 핀을 띄웁니다. 등록은 템플릿 1탭 + 한 화면 폼(시간표 기반 마감 제안·추천 사례), 진행은 수락→픽업→전달→의뢰인 확인 4단계, 완료 시 보물찾기 상자 연출과 감사 스탬프. 사례는 기존처럼 이용자끼리 직접 송금합니다. 근처 부탁 알림은 직접 켜야 하며 하루 3개·수업 중/밤에는 울리지 않습니다. [설계 문서와 서버 남은 작업](docs/quest/README.md)을 참고하세요.
- **공개 진입**: 홈·식당·퀘스트 탭은 로그인 없이 열립니다(퀘스트 참여·등록은 로그인 필요). 기존 계정과 개인 활동 데이터·인증 코드는 보존합니다.
- **지도**: 전체·퀘스트·식당·편의시설·셔틀, 건물/시설 검색, 내 위치·방향, 확대·축소, 단계별 장소 시트. CU처럼 짧은 브랜드가 무관한 영문 건물명에 걸리지 않습니다.
- **건물**: 251개 건물, 층별 시설 646건, 공식 사진·층·호실·연구실·지도교수·연구분야, 시설 운영시간·연락처·품목·공식 출처. 건물을 누르면 사진이 있는 화면이 바로 열리며, 시설정보(기본) → 식당·카페·편의시설 → 이용 안내의 세 탭으로 구성합니다. 편의점·약국·은행/ATM을 두 번째 탭에서 볼 수 있고 검색/뒤로가기 상태를 유지합니다.
- **식당·카페**: 선택한 1안의 메뉴 비교 목록·요약·전체 보기 UI를 적용했습니다. 버거운버거·220동식당·공대간이식당은 이 탭에서 메뉴를 숨기고 위치·운영시간을 유지하며 두레미담은 셀프코너만 표시합니다. 같은 식단 URL과 오프라인 번들, 날짜·끼니·가격·운영 중·즐겨찾기 필터. 교내 카페 7곳의 메뉴/사진/설명/출처를 원본과 연결합니다. 공개되지 않은 가격·혼잡도·좌석은 만들어 표시하지 않습니다.
- **시간표·건물 즐겨찾기**: 기기에 저장하는 수업과 건물 즐겨찾기, 시간 겹침 검사, 주간 시간표와 다음 수업 동선을 유지합니다. 할 일·방문 알림·다가오는 할 일·공간/방문 시간 추천은 사용자 요청으로 제거했습니다. 업데이트 후 첫 실행에서 기존 방문 알림을 취소합니다.
- **보물 찾기**: 원본 보물 9종, 50m 안에서만 나타나는 지도 여우, 단서·등급 필터·미발견 실루엣, 보물 열기와 기기 내 수집 기록. 지원 기기에서는 ARCore 카메라와 실제 공간 앵커를 사용하고, 미지원 기기는 iOS와 같은 그라데이션/상자 화면을 사용합니다. 현재 iOS의 대상 사진 그룹은 비어 있으므로 두 플랫폼 모두 사진 인식 전용 단계는 활성화하지 않습니다.
- **셔틀·시내버스**: 전체 지도와 셔틀·버스 필터에서 교내순환 41946(파란색)과 서울 시내버스 **5511·5516·5513(초록색·노선번호 표시)**을 함께 봅니다. 시내버스는 서울시 공식 웹 지도에서 제공하는 실제 좌표를 20초마다 조회하고, 마커를 누르면 차량번호·진행방향·관측 나이를 표시합니다. 노선별 오류는 독립 처리하고 90초 지난 위치는 숨깁니다. 교내순환은 기존 운행사 노선도 기반 추정 위치, 이동 확인·3분 정차 숨김·20초 원본 만료를 유지합니다. 노선 선과 임의 이동은 만들지 않습니다.
- **길찾기**: 건물·식당·시설·정류장 및 다음 수업 경로를 앱 안의 공식 카카오 지도 웹 화면으로 연결합니다. 출발/도착 교환과 도보/대중교통/자동차를 지원하며 외부 앱·스토어·유사 도메인을 차단합니다. 전화는 `ACTION_DIAL`만 엽니다.

## 대응 코드

| iOS 원본 | Android 구현 |
| --- | --- |
| ChajajwoApp / HomeView / KakaoMapView | MainActivity / HomeMap |
| CampusBuildings / PlaceDirectory / CampusAmenities | BuildingCatalog / PlaceDirectory |
| BuildingHub / Explorer / Services / CafeViews | BuildingActivity / AssetImages / FlowRow |
| CampusPlanner / Store / Views | CampusPlanner / PlannerActivity / ScheduleMap (시간표만 유지) |
| Landmarks / LandmarkAR | TreasureStore / TreasureActivity / ArTreasureCamera |
| CircularShuttle / Service | CircularTracker / ShuttleState / ShuttleFeed |
| DiningView / DirectionsView | DiningScreen / DirectionsActivity / DirectionsPlannerActivity |

`upstream/`은 비교용 원본이며 Android 실행 코드가 아닙니다. 기존 계정·지도 PR 원본 핀은 이력을 위해 보존하고, 최신 건물 리소스는 iOS main과 일치하도록 통합했습니다.

## 빌드와 검증

JDK 17, Android SDK 36, Gradle wrapper를 사용합니다. 최소 Android API는 26입니다. Kakao Maps의 ARM 라이브러리와 ARCore가 같은 ABI로 설치되도록 ARM64/ARMv7을 사용합니다.

```sh
python tools/check_parity.py
./gradlew --no-daemon testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug bundleRelease
adb shell am instrument -w -e scenario studyrooms org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
adb shell am instrument -w -e scenario parity org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
adb shell am instrument -w -e scenario dining org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
adb shell am instrument -w -e scenario studyrooms org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
adb shell am instrument -w org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
adb shell am instrument -w -e scenario city-buses org.chargajoe.chajajwo.test/org.chargajoe.chajajwo.ShuttleMapTestRunner
```

Windows에서는 `gradlew.bat`를 사용합니다. APK는 `app/build/outputs/apk/debug/`, AAB는 `app/build/outputs/bundle/release/`에 생성됩니다. 서명 환경 변수가 없는 AAB는 검증용이며 Play 제출용 서명 번들이 아닙니다. 이번 작업에서 릴리스 버전/업로드 키를 교체하거나 Play에 게시하지 않습니다.

Android 전용 Kakao 앱을 유지합니다. 키는 Git에 올리지 않는 `kakao.properties`의 `KAKAO_ANDROID_NATIVE_KEY`, 같은 이름의 환경 변수 또는 Gradle 속성으로 공급합니다. iOS 키로 대체하지 마세요. 기존 등록 개발 인증서를 사용해야 지도 인증이 유지됩니다. Supabase 공개 설정은 iOS와 공유하고 개인 서버 키는 포함하지 않습니다.

[동기화 절차](sync/README.md), [1:1 대응 작업 범위](sync/PARITY-2026-11-28.md), [실제 검증과 제한](sync/VERIFICATION.md), [화면 비교 기록](design-qa.md)을 참고하세요. 시스템 글꼴·OS 권한 화면·플랫폼 아이콘과 현장 센서 동작까지 픽셀 동일함을 의미하지는 않습니다. 서버 SQL 변경·기존 사용자 이관·인증 메일 발송·금전 지급·스토어 배포는 수행하지 않습니다.
