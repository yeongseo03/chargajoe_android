# 찾아줘 Android

iOS `chajajwo-ios-main.zip`의 화면 흐름을 Android 네이티브 앱으로 옮긴 프로젝트입니다. 홈(카카오 지도·식당·거점·셔틀), 분실물 발견, 내 분실 신고, 내 정보의 네 탭을 제공합니다. 식단은 iOS와 같은 `https://chajajwo-web-mu.vercel.app/api/meals`를 10분 간격으로 확인하고 실패하면 마지막 저장본 또는 앱에 포함한 `meals.json`을 씁니다.

## 현재 데이터 범위

- 식당 및 식단: 번들 + 웹 API. 날짜가 다른 식단으로 대체하지 않습니다.
- 습득물, 분실 신고, 수령 요청, 연락처, 사진: **이 기기에만 저장**. 계정이나 서버 동기화는 없습니다. 그래서 운영팀에 자동 전달되거나 다른 사용자에게 보이지 않습니다.
- iOS 예시 분실물 5개는 실제 등록물로 오인되지 않도록 포함하지 않았습니다. 거점 위치와 셔틀 시간은 iOS에서 온 시연 자료이므로 화면에 참고·예시로 표시합니다. 운영 검증 전 실제 수령 및 실시간 도착 정보로 홍보하지 마세요.
- 사진 선택은 Android 문서 선택기를 사용하므로 저장소 전체 접근 권한이 필요하지 않습니다. 앱은 위치 권한을 요청하지 않습니다.

## 개발 환경

- JDK 17, Android SDK 36, Android Studio, Gradle wrapper 8.13
- Android Gradle Plugin 8.13.0, Kakao Maps SDK 2.15.2
- `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`)

## 카카오 지도 설정

카카오 개발자 콘솔에서 Android 플랫폼에 `org.chargajoe.chajajwo`와 **디버그 및 Play 앱 서명 키 해시**를 각각 등록하세요. 앱 키를 저장소에 넣지 말고 빌드 시 `KAKAO_NATIVE_KEY` Gradle 속성으로 전달합니다. 예:

```bash
./gradlew assembleDebug -PKAKAO_NATIVE_KEY=YOUR_KAKAO_NATIVE_APP_KEY
```

키를 제공하지 않거나 지도 인증에 실패해도 지도 영역에서 필터 가능한 장소 목록을 선택할 수 있습니다. 카카오 개발자 콘솔의 키 해시는 서명 인증서마다 다릅니다. Play App Signing을 사용할 경우 Play Console의 앱 서명 인증서로 계산한 해시도 등록해야 합니다.

## 화면 동작과 확인 결과

- 탭 화면은 짧은 페이드·슬라이드 전환을 사용하고, 장소 필터를 바꿀 때 지도 화면은 다시 만들지 않습니다. 상세 카드는 높이 변화를 애니메이션으로 처리합니다.
- Android 16 에뮬레이터에서 연속 탭 이동, 홈 복귀, 상세 카드 뒤로 가기, 필터 및 지도 대체 장소 목록을 확인했습니다.
- 실제 지도 렌더링은 프로젝트의 카카오 Android 앱 키와 서명 키 해시가 등록된 뒤 검증해야 합니다.
- 공개 서비스 전에 거점·셔틀 정보의 실측 검증과 신고/습득물 공유용 서버 및 운영 절차가 필요합니다. 현재 신고와 수령 요청은 이 기기에만 저장됩니다.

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
