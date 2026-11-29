# 찾아줘 퀘스트 v2 설계 — “오가는 길에, 작은 부탁”

> 상태: **설계 + 1단계 Android 구현 (2026-11-30)** · 아래 ‘구현 현황’ 참고. 서버 SQL·푸시 서버 배포·스토어 배포는 포함하지 않습니다.
> 목업 원본: [`mockups/index.html`](mockups/index.html) · 이미지: [`img/`](img/) · 스키마 초안: [`schema-draft.sql`](schema-draft.sql)

![퀘스트 v2 화면 한눈에 보기](img/00-overview.png)

---

## 0. 한 줄 요약

**누군가의 부탁(인쇄·전달·픽업·분실물)을, 원래 가던 길에 있는 학생이 들어주고 사례를 받는다.**
지도는 “어디서 → 어디로”를 보여주는 판이고, 시간표는 “누가 그 길을 지나가는지”를 알려주는 센서이며, 보물찾기·AR은 “전달 순간”을 즐겁게 만드는 연출입니다.

예시 시나리오 (이 문서 전체에서 사용):

> 14:30, 사회과학관 15:00 수업 직전. 의뢰인이 “관정관 6층 프린터에서 수업자료 12장 출력해서 16동 1층 로비로” 부탁을 사례 3,000원 + 인쇄비 실비로 올린다.
> 관정관에서 공부하다 같은 수업을 들으러 16동으로 갈 예정인 해결사의 폰이 “가는 길에 할 수 있는 부탁”으로 알림을 띄운다. 해결사는 수락 → 출력 → 이동 → 로비에서 의뢰인 화면의 코드를 비춰 전달을 확정하고, 감사 스탬프를 받는다. 사례는 기존 ‘직접 송금 + 송금 신고/입금 확인’ 흐름으로 정리된다.

---

## 구현 현황 — Android (2026-11-30)

이 설계의 1단계를 **현재 서버 계약(기존 quest RPC)만으로** Android에 구현했습니다. 서버 SQL·푸시 서버 없이 동작하도록 일부를 기기 쪽으로 옮겼고, 서버가 준비되면 교체할 지점을 표시했습니다.

| 항목 | 구현 | 코드 | 서버 준비 후 |
| --- | --- | --- | --- |
| 탭 | 홈 · **퀘스트** · 식당 3탭. 로그인 전에도 퀘스트 탭은 열리고 로그인 안내만 표시 | `MainActivity` | — |
| 지도 레이어 | 필터 칩 ‘퀘스트 n’ (전체 필터에는 섞지 않음), 금액 라벨 핀·묶음, 선택 시 픽업 **P** 핀, 하단 시트 “가는 길에 할 수 있는 부탁” | `HomeMap.questMarkers` | P→D 경로선 |
| 티켓 카드 | 색 헤더 없는 흰 카드: 템플릿·모드 / 제목 / P·D 경로 / 도보·마감 칩 / 사례 | `QuestScreen.card` | — |
| 정렬 | 내 위치 → 픽업 → 전달 → **다음 수업 건물**의 우회 시간(기기 안 계산) | `QuestModel.detourMinutes` | — |
| 등록 | 템플릿 1탭 → 한 화면 폼(픽업·전달 건물, 마감 칩 “다음 수업 전”, 추천 사례, 실비 상한). 금지 부탁 사전 차단 | `QuestScreen.compose` | `quest_create_v2` |
| 픽업·마감·실비 저장 | 서버 컨럼이 없어 `p_details` 맨 위 `[픽업] … #건물ID` / `[마감] ISO시각` / `[실비] 최대 n원` 헤더 줄로 저장 → 앱이 파싱해 숨김. iOS·이전 빌드에서도 읽을 수 있는 문장 | `QuestModel.compose/parse` | v2 컨럼이 있으면 자동 우선 |
| 진행 | 수락 → 픽업(기기 기록) → 전달했어요(`quest_submit`) → 의뢰인 ‘받았어요’(`quest_review`) 4단계 스테퍼, 탭 상단 진행 배너 | `QuestScreen.run` | `quest_progress` |
| 전달 확정 | 의뢰인이 한 번 탭(서버가 의뢰인 본인만 승인 가능). 4자리/QR 코드는 서버 검증 RPC가 생기면 추가 | `QuestScreen.confirmDelivery` | `quest_handoff_verify` |
| 완료 연출 | 보물찾기 상자(`ARChest`) + 감사 스탬프(기기 집계) + 송금 안내 → ‘나의 거래’ | `QuestScreen.complete` | `quest_stamps` |
| 알림 | 푸시 서버 대신 **15분 주기 JobScheduler**가 내 피드 변화를 비교. 근처 부탁은 **기본 꺼짐(opt-in)**, 하루 최대 3개·여러 개면 묶음, 23–08시와 내 수업 시간에는 울리지 않음. 진행 중엔 Android 16 ProgressStyle 알림 하나만 갱신 | `QuestAlerts` | FCM 구역 토픽 |
| 거래 | 기존 직접 송금·송금 신고·입금 확인·이의 제기 그대로 | `QuestScreen.transaction*` | — |

UI 피로도 원칙(이번 구현에서 지킨 것): 화면마다 주 버튼 1개 · 팝업 대신 전체 화면 시트 · 색은 카테고리 아이콘에만 · 축하 연출은 완료 순간 1회 · 근처 알림은 사용자가 켜야만.

남은 서버 작업(이 저장소에서 하지 않음): `quest_create_v2`/`quest_progress`/`quest_handoff_*` RPC, `push_devices` + Edge Function(FCM), 감사 스탬프 서버 집계. 초안은 [`schema-draft.sql`](schema-draft.sql).

---

## 1. 이전 버전 진단 — 왜 “안 예뻐나”

이전 퀘스트 화면(`sync/screenshots/2026-11-03/compare-quests.png`)과 `QuestScreen.java`를 기준으로 본 문제:

| 문제 | 증상 | v2 해법 |
| --- | --- | --- |
| 정보 위계 | 카드의 절반이 카테고리 색 헤더. 정작 중요한 **경로·마감·보상**은 작음 | 픽업→전달 경로가 주인공인 **티켓 카드** (②) |
| 지도와 분리 | 퀘스트가 별도 탭 리스트. 지도엔 점만 있음 | 지도 필터 칩 ‘퀘스트’ + **금액 라벨 핀** + 선택 시 P→D 경로 (①) |
| 장소가 하나뿐 | `place/building` 한 지점만 저장 → “어디서 받아서 어디로”가 안 보임 | 데이터 모델을 **pickup / dropoff** 두 지점으로 분리 (§7) |
| 다이얼로그 남발 | 상세·결과·거래·등록이 전부 `AlertDialog` | 상세는 풀스크린 시트, 등록은 4단계 위저드, 진행은 전용 화면 |
| 진행 상태 부재 | 수락 이후 무엇을 해야 하는지 화면이 없음 | 수락→픽업→이동→전달 **4단계 스테퍼** + 진행 알림 (⑤⑥) |
| 감정 곡선 없음 | 완료해도 토스트 한 줄 | 보물찾기 자산(여우·상자)으로 **전달 인증·완료 연출** (⑦⑧) |
| 거리 기준 | “학생회관 기준 거리”로 고정 | 내 위치·**다음 수업 동선 기준 우회 비용**으로 정렬 |

디자인 원칙:

1. **틸·화이트 카드 언어는 그대로.** 일상 화면(지도·상세·등록·설정)은 기존 `UiActivity` 팔레트(`TEAL #0F7F74`, `BG #F2F2F7`, 라운드 20~22dp)만 씁니다.
2. **재미는 순간에만.** 전달 인증·완료처럼 감정이 큰 순간에만 보물찾기 팔레트(`FOREST/CREAM/CORAL/GOLD`)와 여우를 씁니다. 계속 보이면 장난감처럼 보입니다.
3. **돈은 냉정하게.** 축하 화면 안에서도 사례/실비/송금 상태는 표처럼 정확하게 표기합니다.
4. **숫자는 정직하게.** 도보 시간은 추정치임을, 셔틀 위치는 노선도 기반 추정임을 표시합니다(기존 원칙 유지).

---

## 2. 레퍼런스에서 가져온 것

| 레퍼런스 | 관찰 | 찾아줘에 적용 |
| --- | --- | --- |
| [해주세요](https://apps.apple.com/us/app/1567338376) / [공유](https://apps.apple.com/us/app/%EA%B3%B5%EC%9C%A0-%EB%B6%80%ED%83%81%ED%95%98%EB%A9%B4-%ED%95%B4%EA%B2%B0-%EB%8F%84%EC%99%80%EC%A3%BC%EB%A9%B4-%EC%88%98%EC%9D%B5-%EC%8B%AC%EB%B6%80%EB%A6%84-n%EC%9E%A1/id6472150350) | 국내 위치 기반 심부름. 카테고리 선택형 요청, 이전 매칭 파트너 지정, 신원 검증·리뷰 | **템플릿 등록**(③), 학교 인증, 감사 스탬프로 신뢰 표시. 단, 우리는 교내·도보·소액에 집중 |
| [Airtasker Pay](https://support.airtasker.com/hc/en-ie/articles/205832680) | 수락 시 결제를 에스크로로 보관 → 완료 후 의뢰인이 “지급” | 우리는 돈을 보관하지 않음(전자금융 규제 회피). 대신 **완료 → 송금 대기 → 송금 신고 → 입금 확인** 상태를 같은 명료함으로 보여줌 |
| [DoorDash PIN 전달](https://help.doordash.com/en-ca/dashers/article/doordash-pin-deliveries-or-tasks) | 고객이 받은 4자리 PIN을 배달원이 입력해야 완료 | **전달 코드**(QR + 4자리, 60초 회전)로 “전달됨”을 양측 합의 없이 확정 (⑦) |
| [Android 16 Live Updates / ProgressStyle](https://developer.android.com/about/versions/16/features/progress-centric-notifications) | 배달·차량호출용 진행 알림. 점·세그먼트로 단계 표현 | 진행 중 퀘스트를 **알림 하나**로 계속 갱신 (⑥). 앱은 이미 compile/target SDK 36 |
| [당근 키워드 알림](https://ppss.kr/archives/234248) / 당근알바 | 키워드·동네 단위 알림, “걸어서 10분” 생활권 | **구역 토픽 + 기기 내 필터**, 최소 사례·하루 상한 같은 사용자 조절 (⑨) |
| [Pokémon GO Campfire Flare](https://pokemongo.com/news/dev-diaries-introducing-campfire) | 지도 위 실시간 ‘비콘’, 누가 알림 받을지 사용자가 선택 | 지도 위 **금액 라벨 핀**이 비콘 역할. 알림 대상/범위를 사용자가 정함 |
| [Supabase + FCM](https://supabase.com/docs/guides/functions/examples/push-notifications?platform=fcm) | 테이블 insert → Database Webhook → Edge Function → FCM | 기존 Supabase 프로젝트에 **quest_events → Edge Function → FCM HTTP v1** 파이프라인 (§6) |
| [Android Geofencing 가이드](https://developer.android.com/training/location/geofencing) | 앱당 100개 제한, 백그라운드에선 반응 약 2분, 반경 100m 이상 권장 | 지오펜스 대신 **진행 중에만 켜지는 위치 FGS**로 ‘곧 도착’ 감지 (§6.4) |

---

## 3. 전체 그림 — 기존 기능과의 연결

```mermaid
flowchart LR
  subgraph 지금 있는 것
    MAP[홈 지도<br/>Kakao Map·핀·시트]
    BLD[건물 허브<br/>251개 건물·646 시설]
    TT[시간표<br/>다음 수업 동선]
    BUS[셔틀·시내버스<br/>실시간 위치]
    DIN[식당·카페<br/>메뉴·운영시간]
    TRE[보물찾기<br/>여우·ARCore·도감]
    ACC[계정·거래<br/>Supabase RPC·직접송금]
  end
  subgraph 퀘스트 v2
    Q((부탁 퀘스트))
    N[알림 엔진]
    H[전달 인증]
  end
  MAP -- 퀘스트 레이어·P→D 경로 --> Q
  BLD -- 여기서/이 건물로 부탁 --> Q
  DIN -- 카페 픽업 템플릿 --> Q
  TT -- 마감 제안·동선 매칭·수업중 무음 --> N
  BUS -- 타면 더 빠름 --> Q
  Q --> N
  Q --> H
  TRE -- 여우·상자·AR 카메라 --> H
  H -- 감사 스탬프 → 퀘스트 보물 --> TRE
  ACC -- 인증·약정·송금 신고 --> Q
```

### 3.1 기능별 연결 표

| 기존 기능 | 퀘스트와의 연결 | 화면 | 단계 |
| --- | --- | --- | --- |
| **홈 지도** (`HomeMap`) | 필터 칩 ‘퀘스트(n)’, 금액 라벨 핀(기존 `questPin` 확장), 선택 시 P→D 점선, 하단 시트 “가는 길에 할 수 있는 부탁” | ① | MVP |
| **검색** | 검색 결과에 ‘퀘스트’ 섹션 추가 (제목·건물명) | ① | MVP |
| **건물 허브** (`BuildingActivity`) | 사진 아래 접이식 카드 1장: “이 건물에서 시작하는 부탁 n개” + ‘여기서 부탁하기 / 이 건물로 부탁하기’(픽업·전달 자동 입력). **3개 탭 순서는 변경하지 않음** | ⑩ | 2단계 |
| **시설 목록** (편의점·카페·약국 등) | 시설 행의 보조 액션 “여기서 픽업 부탁”. 단 약국은 의약품 대리구매 금지로 제외 | — | 2단계 |
| **식당·카페** (`DiningScreen`) | 교내 카페 상세에 “픽업 부탁” → 카페 픽업 템플릿. 학식 배식은 제외(위생·반출 규정) | — | 2단계 |
| **시간표** (`CampusPlanner`) | ① 마감 칩 “3교시 전 14:50” 제안 ② 동선 매칭(기기 안에서만) ③ 수업 중 알림 묶음 | ④⑥⑨ | 2단계 |
| **셔틀·버스** (`ShuttleState`, `CityBusState`) | 진행 화면에서 “41946 2분 후 도착 · 타면 약 2분 빠름”. 추정 표기 유지 | ⑤ | 2단계 |
| **길찾기** (`DirectionsPlannerActivity`) | 진행 화면 “길 안내” → 기존 인앱 카카오 길찾기(P→D 도보) | ⑤ | MVP |
| **스터디룸** | 연결하지 않음. 좌석/스터디룸 대리 예약·맡기기는 **금지 부탁**. “스터디룸에 두고 온 물건”은 분실물 템플릿으로 | ③ | — |
| **보물찾기·AR** (`TreasureActivity`, `ArTreasureCamera`) | 전달 인증 카메라, 완료 상자 연출, 감사 스탬프로 여는 ‘퀘스트 보물’, 이벤트 퀘스트 | ⑦⑧ | 3단계 |
| **계정·거래** (`SupabaseApi`, `QuestScreen.transactions`) | 학교 인증 계정만 등록·수락. 완료 시 기존 거래(직접 송금 약정) 자동 생성 | ②⑧ | MVP |

### 3.2 탭 구조 제안

현재 공개 빌드는 **홈 · 식당** 두 탭입니다. v2는 **홈 · 퀘스트 · 식당** 세 탭을 제안합니다.

- **홈**: 지도에 퀘스트 레이어. 둘러보기·발견의 주 무대.
- **퀘스트 탭**: ① 목록 보드(지도 시트와 같은 티켓 카드) ② 내 활동(내가 올린 부탁 / 수행 중 / 거래) ③ 감사 스탬프. 기존 `ActivityHub` 역할 분리 규칙을 재사용.
- 진행 중인 퀘스트가 있으면 모든 탭 상단에 얇은 **진행 배너**(“16동까지 4분 · 3,000원”)를 띄웁니다.

> 저장소 규칙 메모: `AGENTS.md`는 현재 “새 공개 런치에 이전 계정/퀘스트 화면을 넣지 말 것”, “퀘스트는 iOS가 바꾸기 전까지 세션 데모”라고 적고 있습니다. v2를 구현할 때는 이번 요청을 근거로 **Android 전용 오버라이드 항목을 AGENTS.md에 추가**하고, 식당·건물·시내버스 오버라이드와 같은 방식으로 iOS 동기화 시 보존하도록 해야 합니다.

---

## 4. 퀘스트 종류 (템플릿)

등록은 템플릿에서 시작합니다(③). 템플릿이 **어떤 칸을 물을지, 어떤 완료 방식을 쓸지**를 결정합니다.

| 템플릿 | 예시 | 모드 | 필수 입력 | 완료 방식 | 실비 |
| --- | --- | --- | --- | --- | --- |
| 🖨 **인쇄·전달** | 관정관 프린터 출력 → 16동 로비 | 선착순 1명 | 픽업, 전달, 마감, 파일(선택), 매수·옵션 | 전달 코드 | 인쇄비 (상한 1만원) |
| 📦 **물건 전달** | 학생회관에서 받은 택배 → 301동 | 선착순 1명 | 픽업, 전달, 물건 설명, 크기 | 전달 코드 | 없음 |
| ☕ **카페·편의점 픽업** | 교내 카페 아메리카노 → 83동 | 선착순 1명 | 매장(시설 카탈로그), 품목, 전달 | 전달 코드 | 구매액 (상한 1만원) |
| 🔭 **분실물 찾기** | 중도 근처 에어팟 케이스 | 결과 보상 | 잃어버린 곳(지도 반경), 특징 | 결과 제출 → 의뢰인 승인 (기존 흐름) | 없음 |
| ☂ **잠깐 빌려주기** | 우산·충전기·공학용 계산기 | 선착순 1명 | 전달 위치, 반납 방법 | 전달 코드 + 반납 확인 | 없음 |
| ✏️ **직접 쓰기** | 위에 없는 부탁 | 선택 | 자유 | 선택 | 선택 |

**금지 부탁** (등록 화면에서 미리 안내, 서버 키워드 필터 + 신고):
대리출석·대리시험·과제 대행 / 좌석·스터디룸 맡기기·대리 예약 / 학생증·계정 대여 / 의약품·주류·담배 대리구매 / 현금·상품권 전달 / 고가품(5만원 초과 추정) 운반 / 22시~07시 대면 전달.

> 프린터 위치는 현재 건물 카탈로그(`campus_buildings.json` 시설 646건)에 없습니다. MVP는 “건물 + 자유 입력(예: 6층 프린터)”으로 받고, 3단계 ‘정보 제보 퀘스트’로 인쇄 가능 장소를 모아 검증 후 카탈로그에 넣습니다.

---

## 5. 사용자 흐름

### 5.1 상태 머신

기존 서버 상태(`open`, 참여 `accepted/submitted/approved`, 거래 `awaiting_transfer → transfer_reported → received / disputed`)를 깨지 않고 **배달형 단계만 추가**합니다.

```mermaid
stateDiagram-v2
  [*] --> open: 등록
  open --> accepted: 수락 (선착순)
  open --> expired: 마감까지 수락 없음
  open --> cancelled: 의뢰인 취소
  accepted --> open: 해결사 포기 (사유 기록)
  accepted --> picked_up: 픽업 완료 (해결사)
  picked_up --> arriving: 전달지 150m 이내 (기기 자동 · 1회)
  arriving --> delivered: 전달 코드 인증
  picked_up --> delivered: 전달 코드 인증
  accepted --> cancelled: 의뢰인 취소 (해결사 동의 필요)
  delivered --> awaiting_transfer: 거래 약정 자동 생성
  awaiting_transfer --> transfer_reported: 송금했다고 기록 (의뢰인)
  transfer_reported --> received: 실제 입금 확인 (해결사)
  awaiting_transfer --> disputed: 이의 제기
  transfer_reported --> disputed: 이의 제기
  received --> [*]
```

- 분실물(결과 보상)은 기존 `submitted → approved` 흐름을 그대로 쓰고, `approved` 시점에 같은 거래 약정을 만듭니다.
- `delivered`는 **전달 코드가 서버에서 검증될 때만** 됩니다. 해결사가 혼자 “완료”를 누를 수 없습니다.
- 의뢰인이 현장에 없을 때(비대면): 템플릿에서 “두고 가기”를 고르면 해결사가 **사진 + 전달지 반경 확인**을 제출하고, 의뢰인이 확인합니다. 24시간 무응답이면 운영 검토로 넘깁니다(돈이 걸린 상태를 자동 확정하지 않음).

### 5.2 해결사(수행자) 흐름 — 화면 ①②⑤⑦⑧

| 단계 | 사용자가 보는 것 | 시스템 동작 |
| --- | --- | --- |
| 발견 | 지도 핀·시트 “가는 길에 할 수 있는 부탁”, 또는 근처 부탁 알림 | 우회 비용 계산(기기), 동선 일치 배지 |
| 확인 | 티켓 상세: 경로, 도보·거리·마감, 사례/실비, 의뢰인 신뢰 | — |
| 수락 | “가는 길에 할게요” | `quest_accept` → 의뢰인에 알림. 진행 FGS 시작, 파일 열람 권한 부여 |
| 픽업 | “픽업했어요” (인쇄비 영수증 사진 선택) | `quest_progress('picked_up')` → 의뢰인 알림 |
| 이동 | 스테퍼·남은 시간, 셔틀 제안, 길 안내 | 전달지 150m 진입 시 `arriving` 1회 → 의뢰인 “곧 도착” |
| 전달 | “도착했어요 · 전달 인증” → 카메라 또는 4자리 입력 | `quest_handoff_verify` 성공 → `delivered`, 거래 약정 생성 |
| 완료 | 상자 연출, 감사 스탬프, 송금 대기 | FGS 종료, 진행 알림 → 완료 알림으로 교체 |

### 5.3 의뢰인 흐름 — 화면 ③④⑥

1. 템플릿 선택 → 2. 픽업·전달·마감·사례 (시간표 기반 마감 제안, 추천 사례 범위) → 3. 상세·파일 첨부 → 4. 확인(금지 항목 체크, 거래 안내 동의 — 기존 `transactionConsent` 재사용) → 게시.
2. 대기 중: 마감 50% 경과 시 “아직 수락한 사람이 없어요 · 사례를 500원 올릴까요?” 제안(1회).
3. 진행 중: 잠금화면 진행 알림(⑥). 전달 시점엔 **‘전달 코드 보기’**(QR + 4자리)를 엽니다.
4. 완료: 감사 한마디(칩 선택형) → 기존 거래 화면에서 직접 송금 후 ‘송금했다고 기록’.

### 5.4 추천 사례 계산 (화면 ④)

```
도보거리 d = 직선거리(P→D) × 1.3      // 캠퍼스 경사·우회 보정, 추정치로 표기
기본      = 1,500원
거리      = max(0, d − 200m) × 3원      // 100m당 300원
긴급      = 마감 30분 이내면 +1,000원
추천 중앙값 = round500(기본 + 거리 + 긴급), 범위 = 중앙값 ± 500원
```

관정관→16동 예시: 직선 약 500m → 도보 약 650m → 1,500 + 1,350 = 2,850 → **2,500~3,500원**. 실제 수락 시간 데이터가 쌓이면 계수를 조정합니다. 실비는 사례와 항상 분리 표기합니다.

---

## 6. 구동 방식 — 알림·위치·실시간

### 6.1 알림 종류

| 채널 ID | 이름 | 받는 사람 | 트리거 | 전송 방식 | 중요도 | 사용자 끄기 |
| --- | --- | --- | --- | --- | --- | --- |
| `quest_nearby` | 근처 부탁 | 잠재 해결사 | 새 퀘스트 등록, 마감 15분 전 미수락 1회 | **구역 토픽 data 메시지 → 기기 필터 → 로컬 알림** | 기본 | ✅ |
| `quest_progress` | 진행 상황 | 의뢰인·해결사 | 수락·픽업·곧 도착·전달 | 사용자 토큰 직접 + Live Update 갱신 | 높음(ongoing) | ❌ (거래 중 필수) |
| `quest_deal` | 사례·거래 | 양측 | 거래 약정 생성·송금 신고·입금 확인·이의 | 사용자 토큰 직접 | 높음 | ❌ |
| `quest_requester` | 내 부탁 관리 | 의뢰인 | 마감 50% 미수락 제안, 만료 | 사용자 토큰 직접 | 기본 | ✅ |
| `quest_digest` | 요약 | 해결사 | 수업 종료 시 묶음 | 기기 로컬(WorkManager) | 낮음 | ✅ |

딥링크: `chargajoe://quest/{uuid}` (기존 인증 콜백 intent 처리와 분기). 알림 액션: “지도에서 보기”, “전달 코드 보기”, “채팅”.

### 6.2 “가는 길에” 매칭 — 서버는 시간표를 모른다

핵심 차별점이자 프라이버시 설계입니다. **위치·시간표는 기기 밖으로 나가지 않습니다.**

```mermaid
sequenceDiagram
  autonumber
  participant R as 의뢰인 앱
  participant DB as Supabase DB
  participant EF as Edge Function (quest-push)
  participant FCM as FCM
  participant H as 해결사 앱 (기기 필터)
  R->>DB: quest_create_v2 (pickup 62-1동, dropoff 16동)
  DB->>DB: quest_events insert (type=created, zones=[kwanjeong, social])
  DB-->>EF: Database Webhook (INSERT)
  EF->>FCM: data 메시지 → topic quest-zone-kwanjeong, quest-zone-social
  FCM-->>H: {quest_id, template, reward, pickup_bid, dropoff_bid, deadline}
  H->>H: 로컬 판단: 구독 이유? 다음 수업 동선? 최소 사례? 수업 중? 하루 상한?
  alt 조건 충족
    H->>H: 로컬 알림 표시 (quest_nearby)
  else 수업 중
    H->>H: 로컬 보관 → 수업 끝나면 요약 (quest_digest)
  else 미충족
    H->>H: 조용히 폐기
  end
```

**구역(zone)**: 캠퍼스를 10~14개 구역으로 나눌 정적 파일(`assets/quest_zones.json`, 건물 번호 → 구역). 예: `kwanjeong`(62·62-1·63 일대), `social`(16·83 일대), `humanities`, `natural`, `engineering-upper`, `engineering-lower`, `dorm` …

**기기가 구독하는 토픽**
- 사용자가 고른 관심 구역 (⑨)
- “시간표 동선 자동 반영”이 켜져 있으면: 오늘 남은 수업 건물의 구역 + 현재 위치 구역(앱 사용 중에만 갱신). 하루 1회 + 앱 실행 시 재계산, 지난 구역은 구독 해지.

**기기 필터 (모두 로컬)**
```
show = prefs.nearbyOn
    && reward ≥ prefs.minReward
    && !quietHours(now) && todayCount < prefs.dailyCap
    && (inPickupZoneNow || detourMinutes(me→P→D→nextClass) ≤ 6)
    && deadline − now ≥ eta(me→P→D) + 3분
if (inClass(now)) → digest 큐에 넣고 수업 종료 시각에 WorkManager로 요약 1건
```
`detourMinutes`는 기존 건물 좌표와 도보 계수로 계산하는 추정치이며, 시트의 “동선순” 정렬과 같은 함수를 씁니다.

> 운영 메모: 새 부탁 data 메시지는 **normal priority**로 보냅니다(사용자에게 보이지 않을 수도 있는 메시지에 high priority를 쓰면 FCM이 우선순위를 낮출 수 있음). 진행·거래 알림은 사용자 토큰으로 직접, 알림 표시를 전제로 high priority.

### 6.3 진행 알림 (Live Update) — 화면 ⑥

- Android 16(API 36)+: `Notification.ProgressStyle`로 4개 세그먼트(수락·픽업·이동·전달)와 현재 지점을 표시, 가능하면 promoted ongoing으로 요청. ([Android 문서](https://developer.android.com/about/versions/16/features/progress-centric-notifications))
- API 26~35: `NotificationCompat` ongoing + 진행 막대 + 같은 액션 버튼.
- **의뢰인 쪽**: `quest_progress` data 메시지를 받을 때마다 같은 notification ID를 갱신.
- **해결사 쪽**: 아래 진행 FGS의 포그라운드 알림이 곧 이 진행 알림입니다(알림 하나로 통일).
- 완료/취소/마감+30분이면 진행 알림을 닫고 결과 알림으로 교체.

### 6.4 ‘곧 도착’ 감지 — 지오펜스 대신 진행 FGS

| 선택지 | 장점 | 단점 | 결정 |
| --- | --- | --- | --- |
| Geofencing API | 배터리 효율 | Android 10+에서 ‘항상 허용’ 백그라운드 위치 필요, 백그라운드 반응 약 2분, 반경 100m 이상 권장 | ✗ |
| **진행 중 위치 FGS** (`foregroundServiceType="location"`) | ‘앱 사용 중 허용’만으로 동작(수락 버튼을 누른 포그라운드에서 시작), 진행 알림과 하나로 합침 | 진행 중 배터리 사용 | ✅ |
| 수동 버튼만 | 권한 불필요 | ‘곧 도착’ 알림 불가 | 위치 거부 시 폴백 |

- 수락 시 시작, `PRIORITY_BALANCED_POWER_ACCURACY`, 20~30초 간격.
- 전달지까지 150m 이내가 되면 `quest_progress('arriving')`을 **1회만** 서버에 보냄. **좌표 자체는 보내지 않음.**
- 전달·취소·마감+30분·수동 중지 시 즉시 종료. 의뢰인에게 해결사의 실시간 위치는 보여주지 않습니다(⑤ 문구).

### 6.5 앱이 열려 있을 때

진행 상세 화면을 보고 있으면 Supabase Realtime으로 해당 퀘스트 행 변경을 구독해 즉시 갱신하고, 화면을 떠나면 구독을 해제합니다. 목록/지도는 기존처럼 30초 캐시 + 당겨서 새로고침.

### 6.6 알림 피로도 기본값

| 항목 | 기본값 | 근거 |
| --- | --- | --- |
| 근처 부탁 알림 | **꺼짐 — 퀘스트 탭의 안내 카드에서 직접 켬** | UI·알림 피로도 최소화. 관련성 없는 알림이 가장 큰 이탈 원인 |
| 최소 사례 | 2,000원 | 너무 작은 부탁이 알림을 잠식하지 않도록 |
| 하루 최대 | 3개 (여러 개면 1건으로 묶음) | 첫 2주 알림 끔 비율 보고 조정 |
| 수업 중 | 모아서 쉬는 시간에 1건 요약 | 시간표가 있는 앱만 할 수 있는 배려 |
| 방해 금지 | 23:00–08:00 | 대면 전달 금지 시간과 맞춤 |
| 같은 퀘스트 재알림 | 최대 1회 (마감 15분 전) | — |

---

## 7. 데이터·API 변경 (초안)

전체 초안은 [`schema-draft.sql`](schema-draft.sql). **설계 참고용이며 실행하지 않았습니다.** 기존 RPC 이름과 응답 필드는 유지하고 v2 필드를 추가하는 방향입니다.

### 7.1 테이블

| 테이블 | 변경 | 주요 필드 |
| --- | --- | --- |
| `quests` | 컨럼 추가 | `template`, `pickup_building_id`, `pickup_detail`, `pickup_point`, `dropoff_building_id`, `dropoff_detail`, `dropoff_point`, `deadline_at`, `expense_cap`, `handoff_method('code'|'drop_photo'|'result')`, `pickup_zone`, `dropoff_zone`. 기존 `place/building/coordinate`는 픽업 값으로 채워 하위 호환 |
| `quest_steps` | 신규 | `quest_id`, `step('accepted'|'picked_up'|'arriving'|'delivered'|…)`, `actor`, `at`, `meta`(영수증 사진 키 등) |
| `quest_handoff_secrets` | 신규 | `quest_id`, `secret`(의뢰인에게만 RPC로 1회 전달), `verified_at`, `attempts` |
| `quest_events` | 신규 | 푸시 파이프라인용 append-only 이벤트 (`type`, `quest_id`, `recipient_user_id` 또는 `zones[]`) |
| `push_devices` | 신규 | `user_id`, `fcm_token`, `platform`, `app_version`, `updated_at` (로그아웃·탈퇴 시 삭제) |
| `quest_files` | 신규(2단계) | Storage 객체 키, 수락한 해결사만 서명 URL 발급, 완료 24시간 뒤 삭제 |
| `quest_stamps` | 신규(3단계) | 완료 거래 1건당 1개, `comment_chip` |

### 7.2 RPC

| RPC | 신규/변경 | 설명 |
| --- | --- | --- |
| `quest_feed` | 변경 | v2 필드 포함. `p_bbox`(지도 영역), `p_template` 필터 |
| `quest_create_v2` | 신규 | 템플릿·픽업·전달·마감·실비 상한·인계 방식. 서버가 구역 계산, 금지어 검사, 레이트 리밋(기존 `quest_rate_limit`) |
| `quest_accept` | 유지 | 성공 시 `quest_steps('accepted')`, `quest_events` |
| `quest_progress` | 신규 | `p_step ∈ {picked_up, arriving}`. `arriving`은 퀘스트당 1회 |
| `quest_handoff_secret` | 신규 | 의뢰인만 호출. 회전 코드용 secret 반환(앱이 오프라인에서도 코드 표시) |
| `quest_handoff_verify` | 신규 | 해결사가 `p_code` 제출. 서버가 secret으로 현재·직전 60초 창의 코드를 계산해 비교. 5회 실패 시 잠금. 성공 → `delivered` + 기존 거래 약정 생성 |
| `quest_withdraw` | 신규 | 해결사 포기(사유 필수) → `open` 복귀 |
| `push_register` / `push_unregister` | 신규 | 기기 토큰 등록·해제 |
| `quest_stamp` | 신규(3단계) | 완료 후 의뢰인이 감사 칩 선택 |

**전달 코드 형식**: QR 내용 = `chargajoe:handoff:{quest_id}:{code}`, `code = HMAC-SHA256(secret, floor(unix/60))`를 4자리 숫자로 축약. 화면에는 QR과 4자리를 함께 표시합니다.

### 7.3 Android 코드 배치 (구현 시)

| 새 클래스 | 책임 |
| --- | --- |
| `QuestModel` / `QuestStore` 확장 | v2 정규화(pickup/dropoff), 우회 비용·추천 사례 순수 함수 → 단위 테스트 |
| `QuestBoardScreen` | 퀘스트 탭(보드·내 활동·스탬프) — 기존 `QuestScreen` 대체 |
| `QuestDetailActivity` | 티켓 상세 (②) |
| `QuestComposeActivity` | 4단계 등록 (③④) |
| `QuestRunActivity` + `QuestRunService` | 진행 화면·진행 FGS·Live Update (⑤⑥) |
| `QuestHandoffActivity` | QR 표시(의뢰인) / 스캔·코드 입력(해결사), 상자 연출 재사용 (⑦⑧) |
| `QuestPush` (`FirebaseMessagingService`) | 토픽 구독 관리, 기기 필터, 채널 생성, digest 예약 |
| `QuestZones` | `quest_zones.json` 로드, 건물→구역 |

`HomeMap`에는 레이어 토글·라벨 핀·P→D 오버레이만 추가합니다. P→D 선은 **선택한 퀘스트에만** 그리는 별도 오버레이로, 사용자 요청으로 제거한 셔틀 노선 선을 되살리는 것이 아닙니다.

---

## 8. AR·재미 요소 (화면 ⑦⑧)

| 요소 | 무엇 | 재사용 자산 | 폴백 | 단계 |
| --- | --- | --- | --- | --- |
| **AR 핸드셰이크** | 해결사가 의뢰인 화면의 QR을 카메라로 비추면 여우가 반응하고 상자가 열리며 전달 확정 | `ArTreasureCamera`(ARCore), `ARFox`, `ARChest`, Reticle, 효과음 토글 | ARCore 미지원: 일반 카메라 스캔 / 카메라 거부: 4자리 입력 | 3단계 (MVP는 4자리만) |
| **완료 상자 연출** | 보물 열기와 같은 애니메이션 + “감사 스탬프 +1” | `TreasureActivity.openTreasure` 연출 | 접근성: 애니메이션 줄이기 설정 시 즉시 표시 | MVP |
| **퀘스트 보물** | 스탬프 누적으로 도감 전용 보물 해금 (예: 5개 ‘배달부 여우’, 20개 ‘전설의 우체통’) + 건물 배지(같은 건물에서 3회 ‘관정관 단골’) | `TreasureStore` 도감·등급 UI | — | 3단계 |
| **이벤트 퀘스트** | 축제·오리엔테이션 기간 공식 계정이 여는 무보상 미션(“자하연 여우 찾고 학생회관 부스 방문”) → 한정 보물 | 보물 50m 반경 로직 | — | 3단계 |
| **정보 제보 퀘스트** | “관정관 프린터 위치 확인”, “카페 운영시간 확인” 같은 무보상 제보 → 스탬프. **독립 제보 2건 또는 운영 검토 후에만** 카탈로그 반영 | 시설 카탈로그 | — | 3단계 |
| **AR 길잡이(실험)** | 전달지 50m 안에서 여우가 대략적인 방향을 가리킴 | AR 카메라 | 나침반 화살표 | 실험 |

QR 스캔은 CameraX + ML Kit 바코드 스캐닝을 우선 검토합니다(새 의존성 추가 → 라이선스·APK 크기 확인 필요). ARCore 세션은 이미 보물찾기에 있으므로 같은 카메라 화면 위에 오버레이만 바꿉니다.

---

## 9. 신뢰·안전·법

| 영역 | 설계 |
| --- | --- |
| **돈** | 앱은 돈을 보관·이체하지 않습니다(기존 원칙). 완료 → 직접 송금 약정 → 송금 신고 → 입금 확인 → 이의 제기. 실비는 상한(1만원) + 영수증 사진 권장. 사례 상한은 기존 서버 검증(1~1,000,000원)보다 낮은 **5만원**으로 v2 템플릿에서 제한 제안 |
| **신원** | 학교 이메일 인증 계정만 등록·수락. 프로필엔 닉네임·학교 인증·감사 스탬프·약속 지킴 비율만 노출 |
| **만남 안전** | 전달 지점은 건물 **로비·정문 등 공용 공간 프리셋**에서 고르기를 기본값으로. 22시~07시 대면 전달 금지. 연락은 인앱 채팅(전화번호 비노출) |
| **악용 방지** | 동시 진행: 해결사 1건, 의뢰인 3건. 무단 포기·노쇼 누적 시 제한. 금지어 필터 + 신고·차단. 기존 레이트 리밋 유지 |
| **파일** | 수락자에게만 서명 URL, 완료 24시간 뒤 자동 삭제, 스크린샷 경고 문구 |
| **위치** | 서버에 개인 좌표를 저장하지 않음(구역 토픽·기기 필터·도착 이벤트만). 그래도 앱이 위치를 쓰므로 **출시 전 위치기반서비스사업 신고 필요 여부 확인**. 신고 없이 운영 시 처벌 조항이 있습니다([디지털데일리, 2026-09](https://www.ddaily.co.kr/page/view/2026091622192234618)) |
| **개인정보 고지** | 알림 권한·위치(사용 중)·카메라(선택) 목적을 각 기능 첫 사용 시점에 설명. `PRIVACY_DRAFT.md`에 퀘스트 항목 추가 필요 |

> 법률 자문이 아닙니다. 위치정보법·전자금융·청소년 이용 여부는 출시 전에 담당 부서/전문가 확인이 필요합니다.

---

## 10. 단계별 로드맵

| 단계 | 범위 | 화면 | 완료 기준 |
| --- | --- | --- | --- |
| **1. MVP** | 퀘스트 탭, 지도 레이어·라벨 핀·P→D, 티켓 상세, 템플릿 등록(인쇄·전달/물건 전달/분실물), 4단계 진행, **4자리 전달 코드**, 진행·거래 푸시(사용자 토큰), 완료 연출, 기존 거래 재사용 | ①②③④⑤⑧ | 사내(팀) 테스트에서 등록→완료→송금 확인 10건 무오류 |
| **2. 동선** | 구역 토픽 + 기기 필터 매칭, 수업 중 묶음, 알림 설정, Live Update, 진행 FGS ‘곧 도착’, 셔틀 제안, 건물 허브 카드, 카페 픽업, 파일 첨부 | ⑥⑨⑩ | 근처 알림 → 열람률, 주간 알림 끔 비율 측정 시작 |
| **3. 재미** | AR 핸드셰이크 QR, 감사 스탬프·퀘스트 보물·배지, 이벤트 퀘스트, 정보 제보 퀘스트 | ⑦ | 이벤트 1회 운영 |
| iOS 정합 | 같은 RPC·딥링크. iOS는 Live Activities로 진행 알림 | — | iOS 저장소 별도 작업 (이 저장소에서 수정하지 않음) |

### 성공 지표

- 첫 수락까지 걸린 시간 중앙값 (목표: 10분 이내)
- 등록 대비 전달 완료율, 완료 대비 입금 확인율
- 근처 부탁 알림 → 상세 열람률, 주간 알림 끔 비율
- 이의 제기 / 완료 100건

---

## 11. 남은 결정 사항

1. 탭 구성: **홈·퀘스트·식당** 3탭으로 갈지, 퀘스트를 홈 지도 + ‘내 활동’에만 둘지
2. 사례 상한(5만원)·실비 상한(1만원) 수치
3. 해결사 자격: 학교 인증만 / 추가로 휴대폰 본인확인
4. 전달 실패(의뢰인 부재) 시 사례 일부 보상 규칙
5. 정보 제보 퀘스트의 검증 주체(운영자 vs 독립 제보 2건)

---

## 부록 A. 화면 목업

| | |
| --- | --- |
| ![홈 지도](img/01-home-map.png) | ![상세 티켓](img/02-detail-ticket.png) |
| **① 홈 지도 · 퀘스트 레이어** — 금액 라벨 핀, 선택 시 P→D 경로, 동선순 시트 | **② 퀘스트 상세** — 티켓 카드, 사례/실비 분리, 의뢰인 신뢰 요약 |
| ![템플릿](img/03-create-template.png) | ![경로·마감](img/04-create-route.png) |
| **③ 등록: 템플릿** — 금지 부탁 사전 안내 | **④ 등록: 경로·마감·사례** — 시간표 기반 마감, 추천 사례 범위 |
| ![진행](img/05-in-progress.png) | ![알림](img/06-notifications.png) |
| **⑤ 진행 중** — 4단계 스테퍼, 셔틀 제안, 위치 비공유 | **⑥ 알림** — Live Update, 동선 일치 알림, 수업 중 요약 |
| ![AR 인증](img/07-ar-handoff.png) | ![완료](img/08-complete.png) |
| **⑦ 전달 인증** — 여우·상자 자산 재사용, 4자리 폴백 | **⑧ 완료** — 감사 스탬프, 송금 상태, 퀘스트 보물 진행 |
| ![알림 설정](img/09-notification-settings.png) | ![건물 허브](img/10-building-hub.png) |
| **⑨ 알림 설정** — 기기 내 매칭 안내, 보수적 기본값 | **⑩ 건물 허브** — 3탭 유지, 카드 1장 추가 |

목업의 지도는 설명용 일러스트이며 실제 화면은 Kakao Map 위에 그립니다. 이미지는 `python docs/quest/mockups/render.py`(Playwright·Pillow 필요)로 `img/`에 생성합니다. 목업을 고치면 다시 실행하세요.

## 부록 B. 푸시 페이로드 예시

```jsonc
// topic: quest-zone-kwanjeong (data only, normal priority)
{ "kind": "quest_created", "quest_id": "6f1c…", "template": "printDelivery",
  "reward": "3000", "pickup_bid": "snu-62-1", "dropoff_bid": "snu-16",
  "deadline": "2026-11-30T14:50:00+09:00", "v": "2" }

// token: 의뢰인 기기 (high priority, 앱이 진행 알림을 갱신)
{ "kind": "quest_progress", "quest_id": "6f1c…", "step": "arriving",
  "eta_min": "4", "v": "2" }
```

페이로드에는 제목·상세 내용·닉네임·좌표를 넣지 않습니다. 앱이 `quest_feed`로 다시 조회해 표시합니다(잠금화면 노출 최소화, 삭제된 퀘스트 노출 방지).
