# App analytics overlay — 2026-11-30

This user-authorized feature is additive to the existing iOS baseline and Android
product overrides. It does not advance applied.json or change the public tabs.

- First launch asks optional consent. Home brand and dining settings stay reachable.
- No event/visitor ID before consent. Opt-out clears encrypted outbox and visitor ID.
- Foreground monotonic duration, 30-second heartbeat, 60-second cap, 30-minute session gap.
- Home, dining/detail, search, facilities, cafe/detail, buildings, directions,
  study rooms, treasure, account and settings use fixed screen codes. No content,
  GPS, search query, fingerprint, free text, password or administrator keys are sent.
- 200-event encrypted SessionVault outbox, 50 per batch, stable retry IDs, 24-hour
  expiry, exponential retry, authenticated owner checks before/after refresh.
- Account changes discard old queues and rotate identifiers. Server uses auth.uid().
- Debug sends environment qa; release sends production. Dashboard defaults to
  production, with a separate 연결 테스트 filter for native QA.
- analytics_account_delete stores optional enumerated reason and delegates to
  the existing account_delete transaction. Failure rolls back both. Existing
  delete trigger removes identifying activity and keeps anonymous reason totals.
- Supabase migration 202611300003_native_analytics.sql is deployed in the operations
  project. Raw events retain for 90 days, with existing daily pruning.

Validation: AnalyticsStateTest covers consent, foreground/background, session gap,
identity changes, delayed ACK, retry persistence/expiry and timer cap. Native
`-e scenario analytics` exercises actual consent UI, home/dining/search, background,
Supabase QA delivery, reachable settings and opt-out on a disposable emulator.
Run parity/dining/studyrooms/city-buses/shuttle regression at the established sizes.
A built artifact is not a Google Play upload; installed older versions need an update.
