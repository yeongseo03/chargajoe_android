-- =====================================================================
-- 찾아줘 퀘스트 v2 — 스키마/RPC 설계 초안 (DESIGN DRAFT, NOT A MIGRATION)
-- 2026-11-30
--
-- * 이 파일은 docs/quest/README.md §7 설명용입니다. 실행하지 않았고, 실행하지 마세요.
-- * 실제 기존 테이블/컨럼명은 운영 Supabase 스키마를 확인한 뒤 맞춰야 합니다.
-- * 기존 RPC(quest_feed, quest_create, quest_accept, quest_submit, quest_review,
--   quest_cancel, quest_results, quest_my_transactions, quest_transfer_*,
--   quest_dispute)의 이름·응답 필드는 유지하는 것을 전제로 합니다.
-- =====================================================================

-- 1) quests: 픽업/전달 두 지점 + 템플릿 + 마감 -------------------------
alter table public.quests
  add column if not exists template            text check (template in
      ('printDelivery','itemDelivery','storePickup','lost','lend','custom')),
  add column if not exists pickup_building_id  text,          -- 예: 'snu-62-1'
  add column if not exists pickup_detail       text check (char_length(pickup_detail) <= 80),
  add column if not exists pickup_point        geography(Point, 4326),
  add column if not exists dropoff_building_id text,          -- 예: 'snu-16'
  add column if not exists dropoff_detail      text check (char_length(dropoff_detail) <= 80),
  add column if not exists dropoff_point       geography(Point, 4326),
  add column if not exists deadline_at         timestamptz,
  add column if not exists expense_cap         integer check (expense_cap between 0 and 10000),
  add column if not exists handoff_method      text not null default 'code'
      check (handoff_method in ('code','drop_photo','result')),
  add column if not exists pickup_zone         text,          -- 서버가 건물→구역으로 계산
  add column if not exists dropoff_zone        text,
  add column if not exists progress            text not null default 'none'
      check (progress in ('none','accepted','picked_up','arriving','delivered'));
-- 하위 호환: 기존 place/building/coordinate 는 픽업 값으로 채운다.

-- 2) 진행 단계 로그 ---------------------------------------------------
create table if not exists public.quest_steps (
  id         bigserial primary key,
  quest_id   uuid not null references public.quests(id) on delete cascade,
  step       text not null check (step in
               ('accepted','picked_up','arriving','delivered','withdrawn','cancelled','expired')),
  actor_id   uuid references auth.users(id),
  meta       jsonb not null default '{}'::jsonb,   -- 영수증 사진 storage key 등 (좌표 저장 금지)
  created_at timestamptz not null default now()
);
create unique index if not exists quest_steps_arriving_once
  on public.quest_steps(quest_id) where step = 'arriving';

-- 3) 전달 코드 secret (의뢰인만 조회, 해결사는 verify RPC로만 접근) ---------
create table if not exists public.quest_handoff_secrets (
  quest_id    uuid primary key references public.quests(id) on delete cascade,
  secret      bytea not null default gen_random_bytes(32),
  attempts    smallint not null default 0,
  locked_at   timestamptz,
  verified_at timestamptz
);
alter table public.quest_handoff_secrets enable row level security;
-- RLS: 직접 select 불가. security definer RPC만 사용.

-- 4) 푸시 파이프라인 이벤트 (Database Webhook → Edge Function quest-push) ----
create table if not exists public.quest_events (
  id                bigserial primary key,
  kind              text not null check (kind in
                      ('quest_created','quest_unclaimed_reminder','quest_progress',
                       'deal_created','transfer_reported','transfer_received','disputed','expired')),
  quest_id          uuid not null references public.quests(id) on delete cascade,
  recipient_user_id uuid references auth.users(id),   -- 개인 알림
  zones             text[],                             -- 근처 부탁(토픽) 알림
  payload           jsonb not null default '{}'::jsonb, -- 제목·닉네임·좌표 넣지 않음
  created_at        timestamptz not null default now(),
  check ((recipient_user_id is null) <> (zones is null))
);

-- 5) 기기 토큰 --------------------------------------------------------
create table if not exists public.push_devices (
  user_id     uuid not null references auth.users(id) on delete cascade,
  fcm_token   text not null,
  platform    text not null check (platform in ('android','ios')),
  app_version text,
  updated_at  timestamptz not null default now(),
  primary key (user_id, fcm_token)
);
alter table public.push_devices enable row level security;

-- 6) 감사 스탬프 (3단계) ----------------------------------------------
create table if not exists public.quest_stamps (
  quest_id     uuid primary key references public.quests(id) on delete cascade,
  runner_id    uuid not null references auth.users(id),
  requester_id uuid not null references auth.users(id),
  comment_chip text check (comment_chip in ('on_time','kind','careful','fast')),
  created_at   timestamptz not null default now()
);

-- =====================================================================
-- RPC 시그니처 초안 (본문 생략)
-- =====================================================================

-- 등록: 금지어 검사, 레이트 리밋(quest_rate_limit), 구역 계산, quest_events('quest_created') insert
-- create function public.quest_create_v2(
--   p_template text, p_title text, p_details text, p_mode text, p_reward int,
--   p_pickup_building_id text, p_pickup_detail text, p_pickup_lat float8, p_pickup_lng float8,
--   p_dropoff_building_id text, p_dropoff_detail text, p_dropoff_lat float8, p_dropoff_lng float8,
--   p_deadline_at timestamptz, p_expense_cap int, p_handoff_method text
-- ) returns uuid language plpgsql security definer ...;

-- 진행: p_step in ('picked_up','arriving'); 해결사 본인만; arriving 은 1회
-- create function public.quest_progress(p_quest_id uuid, p_step text) returns void ...;

-- 전달 코드 secret: 의뢰인만, 진행 중(accepted 이후)일 때만 반환
-- create function public.quest_handoff_secret(p_quest_id uuid) returns text /* base64 */ ...;

-- 전달 검증: code = to4digits(hmac_sha256(secret, floor(epoch/60))) 현재·직전 창 비교
--   실패 5회 → locked_at; 성공 → progress='delivered', quest_steps, 기존 거래 약정 생성,
--   quest_events('deal_created') 양측 insert
-- create function public.quest_handoff_verify(p_quest_id uuid, p_code text) returns void ...;

-- 해결사 포기: 사유 10자 이상, progress='none', status='open' 복귀
-- create function public.quest_withdraw(p_quest_id uuid, p_reason text) returns void ...;

-- 기기 토큰
-- create function public.push_register(p_token text, p_platform text, p_app_version text) returns void ...;
-- create function public.push_unregister(p_token text) returns void ...;

-- 스탬프 (3단계): 거래 received 이후 의뢰인 1회
-- create function public.quest_stamp(p_quest_id uuid, p_chip text) returns void ...;
