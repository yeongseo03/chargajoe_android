# Google Play 출시 확인 사항

2026-10-24 기준. 정책은 제출 시점에 다시 확인하세요.

1. **동작과 표시**: iOS 자료의 보관 거점·셔틀 분 정보는 시연용입니다. 실제 보관소 위치·운영 주체·셔틀 도착 데이터를 검증하거나 해당 기능을 제거해야 합니다. 현재 로컬 저장 신고는 다른 기기나 운영팀과 공유되지 않습니다. 실제 서비스로 홍보하려면 서버, 운영 프로세스, 접근 통제, 사용자 삭제 흐름을 구현해야 합니다.
2. **빌드**: `compileSdk`/`targetSdk` 36. Play의 2026-08-31 이후 신규 앱 기준을 충족하도록 설정했습니다. Android 16 실기기에서 가장자리 UI와 뒤로 가기를 확인하세요. AAB는 서명 후 제출합니다.
3. **카카오 지도**: Android 패키지명과 디버그/업로드/Play 앱 서명 키 해시를 카카오 개발자 콘솔에 등록하세요. 지도 로고가 가려지지 않는지 모든 화면 크기에서 확인하세요. Kakao Maps SDK 2.15.2를 사용합니다.
4. **16 KB 페이지 크기**: 카카오 SDK는 네이티브 라이브러리를 포함할 수 있습니다. 출시 AAB의 `lib/*.so` ELF 정렬과 bundletool의 `PAGE_ALIGNMENT_16K`를 확인하고 16 KB 환경에서 실행하세요. SDK 릴리스 노트에 지원 문구가 있어도 최종 AAB 확인은 필요합니다.
5. **개인정보/데이터 보안**: 계정이 없어 계정 삭제 흐름은 해당하지 않습니다. 앱은 위치·카메라·미디어 전체 접근 권한을 요청하지 않습니다. 사진, 연락처, 신고, 요청은 기기 내부에만 저장하고 앱 내에서 삭제할 수 있습니다. 하지만 카카오 지도 SDK와 식단 API의 실제 송수신 데이터, IP·기기 식별자 처리, 제3자 제공 여부를 확인해 Play Console 데이터 보안 양식과 최종 개인정보처리방침에 정확히 반영하세요. `PRIVACY_DRAFT.md`는 공개 전 검토용입니다.
6. **스토어 자료**: 공개 URL의 개인정보처리방침, 개발자 연락처, 콘텐츠 등급, 앱 접근 정보, 광고 여부, 데이터 보안 양식, 스토어 설명·스크린샷을 실제 기능과 일치하게 입력하세요. 앱의 로컬 기능을 실시간 공유 서비스처럼 설명하지 마세요.
7. **테스트**: 신규 개인 개발자 계정(2023-11-13 이후 생성)에 해당하면 최소 12명의 테스터가 14일 연속 참여하는 비공개 테스트와 운영 접근 신청이 필요합니다. Play Console에서 계정별 요구사항을 확인하세요.

참고: [대상 API](https://support.google.com/googleplay/android-developer/answer/11926878), [데이터 보안](https://support.google.com/googleplay/android-developer/answer/10787469), [16 KB](https://developer.android.com/guide/practices/page-sizes), [개인 계정 테스트](https://support.google.com/googleplay/android-developer/answer/14151465), [카카오 Android 시작하기](https://apis.map.kakao.com/android_v2/docs/getting-started/quickstart/).
