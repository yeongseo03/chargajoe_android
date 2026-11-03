# 찾아줘 Android

iOS 기준 저장소 [charg_a_joe_app](https://github.com/myunlee133-beep/charg_a_joe_app)의 main을 따라가는 네이티브 Android 앱입니다. 기준 커밋은 sync/applied.json에 기록합니다.

## 앱 구성

- 홈: 캠퍼스 건물 검색, 퀘스트 군집과 배율별 표시, 식당·분실물·교내순환 필터, 현재 위치·방향, 단계별 하단 시트.
- 퀘스트: 종류·보상 방식 필터, 검색·정렬, 등록·상세·내 퀘스트, 선착순 수락·결과 제출. iOS와 같이 앱 프로세스 실행 중의 시연 상태이며 다른 사용자와 매칭하거나 보상을 지급하지 않습니다.
- 식당: iOS와 같은 데이터 URL·번들, 날짜·끼니·가격·운영 중·즐겨찾기 필터, 상세 식단과 지도 이동.
- 분실물: 공식 센터 안내, 회원 습득물·분실 의뢰, 비공개 소유권 확인 요청, 요청 승인·반려, 관련 제보, 본인 등록 상태 관리.
- 사랑방: 이메일 계정, 게시글·댓글, 익명·닉네임, 검색·태그·페이지 추가 로드, 추천·스크랩, 신고·차단, 기여 이력·운영진 처리.
- 내 정보: iOS와 같은 캠퍼스 안내·분실물·사랑방 이동. 닉네임 변경, 로그아웃·계정 삭제는 사랑방 프로필의 계정 관리에서 이용합니다.

탭 화면을 유지해 검색·스크롤 상태를 보존합니다. 홈이 보이지 않거나 앱이 백그라운드로 가면 위치 센서와 셔틀 조회를 중지합니다. 셔틀은 iOS와 같은 교내순환 41946만 요청하며 운행사 노선도 좌표를 검증된 도로 좌표에 대응시킨 추정 표시입니다. 실제 GPS·정확한 도착시간으로 안내하지 않습니다.

## 공통 설정과 자동 동기화

ios-defaults.properties와 앱의 ios-contract.json은 iOS Info.plist에서 생성합니다. Supabase는 iOS와 동일한 프로젝트이며 최신 community_* / lf_* RPC만 사용합니다. 이전 Android/web 프로젝트 계정과 데이터를 이관하지 않습니다. 앱에는 publishable 공개키만 포함합니다.

[동기화 절차](sync/README.md), [확인 결과와 남은 검증](sync/VERIFICATION.md)을 참고하세요. Codex의 매시간 자동화가 iOS main 변경을 감지해 네이티브 코드를 수정·검증하고 Android main에 반영합니다. 로컬 자동화이므로 PC와 Codex 앱이 켜져 있어야 합니다. GitHub Actions는 클라우드에서 빌드 검사와 upstream 변경 확인을 수행합니다.

## 빌드

JDK 17, Android SDK 36, Gradle wrapper를 사용합니다.

    python tools/check_parity.py
    ./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug bundleRelease

Windows에서는 gradlew.bat를 사용합니다. APK는 app/build/outputs/apk/debug/, AAB는 app/build/outputs/bundle/release/에 생성됩니다. 서명 환경 변수가 없으면 release AAB는 스토어 제출용 서명이 없습니다.

카카오 지도는 Android 전용 카카오 앱을 사용합니다. 키는 Git에 올리지 않는 루트 kakao.properties의 KAKAO_ANDROID_NATIVE_KEY 값, 같은 이름의 환경 변수 또는 Gradle 속성으로 설정합니다. 우선순위는 Gradle 속성 → 환경 변수 → 로컬 파일입니다. GitHub Actions는 저장소 Secret KAKAO_ANDROID_NATIVE_KEY를 사용합니다. iOS 동기화는 이 설정을 변경하지 않으며 Supabase만 iOS와 공유합니다.

Android 카카오 앱에 패키지 org.chargajoe.chajajwo와 서명 인증서 키 해시를 등록해야 합니다. 현재 개발/CI 디버그 키 해시는 LmzQvCVOO95bh3xBPCPA591gNIA=입니다. CI 디버그 인증서는 암호화 Secret에서 복원하며 키 저장소를 Git에 넣지 않습니다. 키가 없는 체크아웃은 빌드가 가능하지만 지도 대신 장소 목록을 표시합니다.

출시용 서명 환경 변수: SIGNING_STORE_FILE, SIGNING_STORE_PASSWORD, SIGNING_KEY_ALIAS, SIGNING_KEY_PASSWORD. Google Play에서 다시 서명하는 인증서의 카카오 키 해시도 별도로 등록해야 합니다.
