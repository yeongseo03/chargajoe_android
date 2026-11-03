# Android 출시 전 확인

이 저장소의 업데이트는 iOS main과의 기능·서버 규격 통일 작업이며 Google Play 정식 배포는 별도입니다.

1. sync/VERIFICATION.md의 미검증 항목을 완료합니다. 지도 인증·실기기 위치/방향·로그인 후 두 계정의 데이터 공유·분실물 소유권 확인·운영진 동작을 검증합니다.
2. Android 전용 카카오 앱에 패키지 org.chargajoe.chajajwo, 디버그 인증서 및 Play 앱 서명 인증서의 키 해시를 등록합니다. iOS 카카오 앱과는 별도입니다. 지도 키와 CI 디버그 인증서는 저장소 Secret에서 읽습니다.
3. targetSdk/compileSdk 36, minSdk 26입니다. Android 16의 뒤로 가기·가장자리 UI와 큰 화면 동작을 확인합니다. release AAB의 카카오 네이티브 라이브러리는 16KB 페이지 정렬과 해당 환경 실행을 확인합니다.
4. 서명 환경 변수를 설정해 출시 AAB를 만들고 Play App Signing·버전 코드를 확인합니다. 저장소에는 출시용 개인 키를 올리지 않습니다.
5. 실제 데이터 처리와 일치하는 개인정보처리방침·이용약관·웹 계정 삭제 요청 경로·데이터 보안 양식·운영 연락처를 준비합니다. 위치는 홈 화면에서만 사용하고 서버로 전송하거나 저장하지 않습니다. SDK의 별도 통신은 확인해야 합니다.
6. 회원 게시물의 신고·차단·운영자 처리 절차, 계정 삭제에 연결된 서버/로컬 데이터 범위를 검증합니다. 개인정보·소유권 확인 문구가 제3자에게 노출되지 않는지 A/B 계정으로 확인합니다.
7. 설명·스크린샷·콘텐츠 등급·광고 여부·심사용 계정을 실제 앱에 맞춰 등록합니다. 퀘스트를 다중 사용자 거래/결제 서비스로 설명하지 않습니다.
8. 신규 개인 개발자 계정에 해당하면 최소 12명·14일 연속 비공개 테스트와 운영 접근 신청을 준비합니다. 제출 시점의 Play Console 요구사항을 다시 확인합니다.

공식 안내: [대상 API](https://support.google.com/googleplay/android-developer/answer/11926878), [16KB 페이지](https://developer.android.com/guide/practices/page-sizes), [계정 삭제](https://support.google.com/googleplay/android-developer/answer/13327111), [테스트](https://support.google.com/googleplay/android-developer/answer/14151465).
