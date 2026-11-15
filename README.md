# 찾아줘 Android

iOS 기준 저장소 [charg_a_joe_app](https://github.com/myunlee133-beep/charg_a_joe_app)의 main을 따라가는 네이티브 Android 앱입니다. 기준 커밋은 sync/applied.json에 기록합니다. 사용자가 별도로 요청한 공통 계정·서버 퀘스트 이식은 iOS codex/login-ui-kakao-qr의 88857c6을 기준으로 하며 sync/account-feature.json에 별도로 추적합니다.

## 앱 구성

- 홈: 캠퍼스 건물 검색, 퀘스트 군집과 배율별 표시, 식당·분실물·교내순환 필터, 현재 위치·방향, 단계별 하단 시트.
- 퀘스트: 서버 목록·등록·내 퀘스트, 선착순 수락·결과 제출·승인·반려·취소, 거래 내역과 직접 송금 신고·입금 확인·이의 기록. 실제 보상은 이용자끼리 계좌송금하며 앱이 이체를 실행하거나 은행 입금 성공을 검증하지 않습니다. 시연 목록으로 대체하지 않습니다.
- 식당: iOS와 같은 데이터 URL·번들, 날짜·끼니·가격·운영 중·즐겨찾기 필터, 상세 식단과 지도 이동.
- 분실물: 공식 센터 안내, 회원 습득물·분실 의뢰, 비공개 소유권 확인 요청, 요청 승인·반려, 관련 제보, 본인 등록 상태 관리.
- 사랑방: 이메일 계정, 게시글·댓글, 익명·닉네임, 검색·태그·페이지 추가 로드, 추천·스크랩, 신고·차단, 기여 이력·운영진 처리.
- 계정: 실행 즉시 로그인·회원가입, 이메일·Google·카카오, 카카오 QR 선택 안내, 비밀번호 복구, 문서 원문·버전·해시를 확인한 필수 동의와 닉네임 설정. Apple 활성화는 보류했습니다. 로그인·필수 계정 설정 완료 후 홈·탭·위치 기능을 생성합니다.
- 내 정보: 닉네임·공통 계정 관리, 로그아웃·계정 삭제·나의 거래. 같은 auth.users.id가 커뮤니티·분실물·의뢰자·수행자·송금 당사자에 연결됩니다. 진행 중 의무가 있는 계정 삭제는 서버가 제한합니다.

탭 화면을 유지해 검색·스크롤 상태를 보존합니다. 홈이 보이지 않거나 앱이 백그라운드로 가면 위치 센서와 셔틀 조회를 중지합니다. 셔틀은 iOS와 같은 교내순환 41946만 요청하며 운행사 노선도 좌표를 검증된 도로 좌표에 대응시킨 추정 표시입니다. 실제 GPS·정확한 도착시간으로 안내하지 않습니다.

홈 지도에서 셔틀은 정류장과 차량을 표시하며 노선 선은 그리지 않습니다. 차량 ID별 마커와 추적 이력을 유지해 한 번의 누락·통신 오류·비정상 좌표로 깜빡이지 않습니다. 마지막 정상 위치는 갱신 지연으로 안내하고, 해당 좌표의 서버 조회 시점에서 20초가 지나면 만료시킵니다. 중복·역순 응답은 유효 시간을 연장하지 않으며, 정상 좌표가 같으면 움직임을 만들지 않습니다. 네트워크 요청은 하나씩 완료 후 약 5초 간격으로 재시도하고, 새 위치 보간은 최대 5초로 제한합니다.

같은 위치나 가까운 위치의 차량 아이콘이 겹치면 `3대`처럼 대수를 함께 표시합니다. 지도 확대나 차량 이동으로 간격이 벌어지면 개별 아이콘으로 돌아옵니다. 차량 좌표는 이동시키지 않으며, 화면 안 차량을 묶음의 대표로 우선합니다. 아이콘을 누르면 차량별 번호·다음 정류장·확인 시각을 볼 수 있습니다.

iOS PR #14~#16을 Android에 반영했습니다. 건물·건물 이름을 누르거나 검색하면 선택 마커와 상세 카드가 열립니다. 오프라인 목록 251개와 층별 시설 646건, 이용 안내·연락처·접근성 정보·출처 및 확인일을 제공하며 시설 이름과 영문 건물명으로도 검색할 수 있습니다. 건물 외곽선 대신 등록 좌표를 사용하며, 일반 지도 탭은 줌 15 이상에서 화면 32dp·실제 거리 45m 이내의 장소만 선택합니다.

홈의 길찾기에서 출발·도착 건물과 이동 수단을 고르고 서로 바꿀 수 있습니다. 건물·식당·셔틀 정류장 길찾기는 앱 내부 카카오 웹 화면으로 연결됩니다. 공식 연결 화면의 ‘설치없이 지도보기’를 눌러 계속할 수 있고, 뒤로 가기·새로고침·닫기·실패 시 재시도를 제공합니다. 외부 앱·스토어·유사 도메인 이동은 차단합니다. `sync/map-features.json`이 별도 PR 기준을 기록하므로 전체 iOS main 적용 리비전과 구분됩니다.

## 공통 설정과 자동 동기화

ios-defaults.properties와 앱의 ios-contract.json은 iOS Info.plist에서 생성합니다. Supabase는 iOS와 동일한 프로젝트이며 community_* / lf_* / account_* / quest_* RPC만 사용합니다. 이전 Android/web 프로젝트 계정과 데이터를 이관하지 않습니다. 앱에는 publishable 공개키만 포함합니다.

[동기화 절차](sync/README.md), [확인 결과와 남은 검증](sync/VERIFICATION.md)을 참고하세요. Codex의 매시간 자동화가 iOS main 변경을 감지해 네이티브 코드를 수정·검증하고 Android main에 반영합니다. 로컬 자동화이므로 PC와 Codex 앱이 켜져 있어야 합니다. GitHub Actions는 클라우드에서 빌드 검사와 upstream 변경 확인을 수행합니다.

## 빌드

JDK 17, Android SDK 36, Gradle wrapper를 사용합니다.

    python tools/check_parity.py
    ./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug bundleRelease

Windows에서는 gradlew.bat를 사용합니다. APK는 app/build/outputs/apk/debug/, AAB는 app/build/outputs/bundle/release/에 생성됩니다. 서명 환경 변수가 없으면 release AAB는 스토어 제출용 서명이 없습니다.

카카오 지도는 Android 전용 카카오 앱을 사용합니다. 키는 Git에 올리지 않는 루트 kakao.properties의 KAKAO_ANDROID_NATIVE_KEY 값, 같은 이름의 환경 변수 또는 Gradle 속성으로 설정합니다. 우선순위는 Gradle 속성 → 환경 변수 → 로컬 파일입니다. GitHub Actions는 저장소 Secret KAKAO_ANDROID_NATIVE_KEY를 사용합니다. iOS 동기화는 이 설정을 변경하지 않으며 Supabase만 iOS와 공유합니다.

Android 카카오 앱에 패키지 org.chargajoe.chajajwo와 서명 인증서 키 해시를 등록해야 합니다. 현재 개발/CI 디버그 키 해시는 LmzQvCVOO95bh3xBPCPA591gNIA=입니다. CI 디버그 인증서는 암호화 Secret에서 복원하며 키 저장소를 Git에 넣지 않습니다. 키가 없는 체크아웃은 빌드가 가능하지만 지도 대신 장소 목록을 표시합니다.

출시용 서명 환경 변수: SIGNING_STORE_FILE, SIGNING_STORE_PASSWORD, SIGNING_KEY_ALIAS, SIGNING_KEY_PASSWORD. Google Play에서 다시 서명하는 인증서의 카카오 키 해시도 별도로 등록해야 합니다.

## 공통 인증과 직접 송금

이메일·OAuth 세션 및 진행 중 PKCE 검증자는 Android Keystore AES-GCM으로 암호화해 앱 전용 파일에 저장합니다. 앱 복귀 URI는 org.chargajoe.chajajwo://auth/callback이며 scheme·host·path, PKCE·만료를 검증합니다. 토큰이나 사용자 ID를 입력받아 세션으로 저장하지 않습니다. 새 가입·비밀번호 복구 메일도 같은 PKCE 복귀를 사용합니다. 이 URI는 공유 Supabase 프로젝트에 이미 허용돼 있습니다.

카카오 QR 버튼은 안내·필수 동의 후 공식 카카오계정 화면을 prompt=login으로 열어 이용자가 ‘QR코드 로그인’을 선택하게 합니다. 직접 QR 화면 진입 API는 제공되지 않으며 메뉴는 환경에 따라 다를 수 있습니다. [공식 안내](https://devtalk.kakao.com/t/qr/148854). Android 전용 카카오 네이티브 키는 지도용으로 유지하며, 소셜 로그인은 공유 Supabase에 설정된 OAuth 제공자를 사용합니다.

계좌 안내는 별도 선택 동의 후 특정 거래에만 제공하며 제공자 철회·서버 보관 기간을 따릅니다. 앱은 보상액이나 당사자 user_id를 임의로 지정하지 않습니다. account-policies.json은 로그인 전 읽을 수 있는 원문이며, 서버 원문 해시를 확인해야 동의 제출이 활성화됩니다. 이식 작업에서 운영 SQL·기존 사용자 이관·메일 발송·금전 지급·Play 배포를 실행하지 않습니다.

DEBUG 전용 preview_content 인텐트는 미인증 공개 화면 검토용입니다. 세션·서버 권한을 생성하지 않고 private RPC와 거래 접근은 여전히 로그인으로 돌아갑니다. Release에서는 무시합니다. tools/smoke_android.py는 로그인·동의·정책·QR 안내·콜백 거절과 이 경계를 읽기 전용으로 검사합니다.
