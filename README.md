# 찾아줘 Android

iOS `chajajwo-ios-main.zip`의 화면 흐름을 Android 네이티브 앱으로 옮긴 프로젝트입니다. 홈, 습득물, 셔틀, 분실 신고, 내 정보의 다섯 탭을 제공합니다. 식단은 `https://chajajwo-web-mu.vercel.app/api/meals`를 10분 간격으로 확인하고 실패하면 마지막 저장본 또는 앱에 포함한 `meals.json`을 씁니다.

## 현재 데이터 범위

- 식당 및 식단: 번들 + 웹 API. 날짜가 다른 식단으로 대체하지 않습니다.
- 운영팀이 승인해 공개한 습득물은 기존 Supabase 서버에서 불러옵니다. 로그인한 사용자의 분실 신고는 서버에 접수하고 본인과 운영 권한자가 볼 수 있습니다. 수령 요청은 서버에 등록된 공개 습득물에 대해서만 접수되며, 기존 서버 정책에 따라 **본인 확인이 완료된 계정**이어야 합니다.
- 앱에서 직접 등록한 체험용 습득물, 이전 버전의 기기 저장 신고·요청·연락처·사진은 기기에 남습니다. 이전 신고는 사용자가 명시적으로 선택한 경우에만 서버에 접수합니다. 이전 기기 저장 수령 요청은 서버 습득물 ID가 없어 자동 제출하지 않습니다.
- iOS 예시 분실물 5개는 실제 등록물로 오인되지 않도록 포함하지 않았습니다. 거점 위치는 iOS에서 온 시연 자료입니다. 셔틀 탭은 운행사 공개 노선도의 차량 좌표를 조회하며, GPS나 실제 도착시간으로 홍보하면 안 됩니다.
- 사진 선택은 Android 문서 선택기를 사용하므로 저장소 전체 접근 권한이 필요하지 않습니다. 앱은 위치 권한을 요청하지 않습니다.

## 개발 환경

- JDK 17, Android SDK 36, Android Studio, Gradle wrapper 8.13
- Android Gradle Plugin 8.13.0, Kakao Maps SDK 2.15.2
- `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`)

## 서버 및 정책 페이지 설정

기존 `app/`과 **같은 Supabase 프로젝트**의 URL과 클라이언트용 publishable key를 `gradle.properties`에 설정했습니다. 이 키는 공개 클라이언트 키이며 접근 제어는 Supabase RLS가 담당합니다. `service_role` 키나 데이터베이스 비밀번호는 절대 넣지 마세요. 정책 링크는 기존 웹 주소를 가리킵니다. 웹 페이지가 실제 배포되고 운영 절차를 확인한 뒤에만 회원가입을 활성화하세요.

```powershell
.\gradlew.bat assembleDebug
# 공개 정책과 운영 절차를 확인한 뒤 회원가입을 포함해 빌드할 때:
.\gradlew.bat assembleDebug -PENABLE_SIGNUP=true
```

기본 빌드는 기존 계정 로그인만 제공하고 신규 회원가입 버튼을 숨깁니다. 정책 URL이 HTTPS에서 실제 열리고 개인정보 처리 내용이 운영 설정과 일치할 때 `-PENABLE_SIGNUP=true`를 설정하세요. 서버 URL 또는 publishable key가 없으면 서버 기능을 사용할 수 없습니다. `chajajwo-web/android-delete-account.html`을 웹에 배포하고, Google Play 계정 삭제 URL에 해당 주소를 등록하세요. 서버의 본인 확인 제공자가 실제로 동작하고 운영 기관의 공개 습득물이 있어야 수령 요청을 끝까지 검증할 수 있습니다.

## 카카오 지도 설정

카카오 개발자 콘솔에서 Android 플랫폼에 `org.chargajoe.chajajwo`와 **디버그 및 Play 앱 서명 키 해시**를 각각 등록하세요. 앱 키를 저장소에 넣지 말고 빌드 시 `KAKAO_NATIVE_KEY` Gradle 속성으로 전달합니다. 예:

```bash
./gradlew assembleDebug -PKAKAO_NATIVE_KEY=YOUR_KAKAO_NATIVE_APP_KEY
```

키를 제공하지 않거나 지도 인증에 실패해도 지도 영역에서 필터 가능한 장소 목록을 선택할 수 있습니다. 카카오 개발자 콘솔의 키 해시는 서명 인증서마다 다릅니다. Play App Signing을 사용할 경우 Play Console의 앱 서명 인증서로 계산한 해시도 등록해야 합니다.

## 화면 동작과 확인 결과

- 셔틀 탭은 네 노선 중 하나를 선택해 약 5초마다 차량 위치를 조회합니다. 운행사 자료의 x/y는 지도 위경도가 아닌 노선도 좌표이므로, 앱도 같은 노선도 좌표계에 표시합니다. 차량 ID를 유지하며 가장 가까운 노선 구간에 매칭하고, 뒤로 튀는 좌표·노선 밖 좌표·불가능한 순간 이동을 버립니다. 새 좌표가 확인되면 이전 위치와 새 위치 사이만 1.2초 동안 보간합니다. 좌표가 변하지 않으면 마커를 앞으로 움직이지 않고 마지막 이동 확인 시각을 표시합니다. 따라서 실시간 GPS의 미터 단위 정확도를 주장하지 않습니다.
- 셔틀 API가 실패하거나 최신 조회가 20초를 넘으면 이전 마커를 현재 위치처럼 보이지 않게 숨깁니다. 운행 차량이 없는 시간에는 빈 상태를 안내합니다. 서버의 `checkedAt`은 운영사의 위치 갱신 시각이 아니라 서버 조회 시각입니다.

- 탭 화면은 짧은 페이드·슬라이드 전환을 사용하고, 장소 필터를 바꿀 때 지도 화면은 다시 만들지 않습니다. 상세 카드는 높이 변화를 애니메이션으로 처리합니다.
- Android 16 에뮬레이터에서 연속 탭 이동, 홈 복귀, 상세 카드 뒤로 가기, 필터 및 지도 대체 장소 목록을 확인했습니다.
- 실제 지도 렌더링은 프로젝트의 카카오 Android 앱 키와 서명 키 해시가 등록된 뒤 검증해야 합니다.
- 공개 서비스 전에 거점·셔틀 정보의 실측 검증, Supabase 설정 및 운영 절차가 필요합니다. 서버에 접수된 신고·수령 요청과 기기 저장 체험 기록은 화면에 구분해 표시합니다.

## 릴리스 번들

업로드 키 저장소 경로와 비밀번호를 다음 환경 변수로 설정한 후 `./gradlew bundleRelease -PKAKAO_NATIVE_KEY=...`를 실행합니다. 키 저장소와 비밀번호는 Git에 올리지 마세요.

```
SIGNING_STORE_FILE
SIGNING_STORE_PASSWORD
SIGNING_KEY_ALIAS
SIGNING_KEY_PASSWORD
```

출력 AAB는 `app/build/outputs/bundle/release/`에 생성됩니다. Play Console의 비공개 테스트에 올려 16 KB 페이지 크기 호환성, 실제 카카오 지도 인증, UI, 권한, 데이터 보안 신고를 검증한 뒤 정식 출시하세요.

## 파일

- `app/src/main/java/org/chargajoe/chajajwo/AppData.java`: iOS 식단/로컬 저장 모델
- `app/src/main/java/org/chargajoe/chajajwo/MainActivity.java`: 네 탭과 지도·상세·폼
- `app/src/main/assets/meals.json`: iOS 앱의 오프라인 식단 스냅샷
- `PLAY_RELEASE.md`: 배포 전 필수 확인
