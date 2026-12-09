# BirrFlow Supabase Backend

This is the dedicated backend for BirrFlow. It is separate from NEGUS Digital.

- Project name: BirrFlow
- Project ref: `wfrznthoiuwtdsrujohq`
- Region: `ap-south-1`
- Project URL: `https://wfrznthoiuwtdsrujohq.supabase.co`
- Status: `ACTIVE_HEALTHY`

## Client configuration

Use only the Supabase **publishable** key in iOS and Android clients. Never put a secret key or service-role key in a mobile app, repository, or client-side configuration.

Publishable key: `sb_publishable_fxt8-6JffUpNvUY0IJhGYw_tPb3wYaW`

## Applied migrations

The following migration sources are stored in `BirrFlow-Admin/supabase/migrations/` and have been applied to this project:

1. `20261203173203_birrflow_admin_foundation.sql` — profiles, staff roles, announcements, audit logs and initial admin RPCs.
2. `20261203173312_platform_control_and_security_hardening.sql` — Android/iOS device registrations, release inventory, remote configuration, campaigns and client event tables.
3. `20261203173412_rls_policy_and_rpc_hardening.sql` — RLS policy consolidation, platform targeting checks and function grants.
4. `20261203173444_profile_privilege_cleanup.sql` — least-privilege profile writes.
5. `20261203174009_consumer_financial_schema.sql` — transactions, categories, budgets, merchant rules, goals, account type and cloud-synced preferences.
6. `20261203174022_financial_schema_trigger_fix_and_default_categories.sql` — transaction-specific sync version trigger and 16 seeded Android default categories.
7. `20261203174200_release_campaign_activation_guard.sql` — HTTPS-only campaign links and draft-only release/campaign creation until delivery and signed-store integrations are ready.

**Verified database state:** 17 public tables; all 17 have RLS enabled. The 16 seeded categories match the Android default catalogue. No production users or personal financial records have been added yet.

## Android data model mapped

The inspected Android Room schema (version 1) contains `txns`, `categories`, `budgets`, `merchant_rules` and `goals`. The cloud schema maps the financial fields and adds stable client UUIDs, legacy local-ID mapping, soft deletes and sync versioning.

Amounts are stored as integer minor units (ETB santim), not floating-point values. The raw SMS message body is intentionally excluded from cloud storage. The local six-digit PIN salt/hash is also excluded; Supabase Auth must use a new cloud credential and account-recovery flow.

## Security

- Financial tables are private to `auth.uid()`; no admin client has direct access to individual transaction rows.
- Profile updates are column-restricted: users can edit display name/phone, not account status or account type.
- Privileged admin RPCs perform server-side role checks and write audit records.
- The Supabase advisor reports 11 warnings for authenticated execution of SECURITY DEFINER functions. These are the role-checked admin RPCs and helper functions intentionally called by signed-in staff; they must remain under review and be tested against ordinary, support, analyst, admin and owner accounts.
- Never expose the service-role/secret key.

## Platform control

- Shared account identity and financial records are intended for Android and iOS.
- Platform-targeted announcements, release inventory, remote configuration and campaign records are represented in the database.
- Release records can currently be saved as drafts only. Native binary updates still require signed releases through Google Play / an authorized Android distribution channel or Apple App Store / TestFlight. Database settings cannot silently replace native code.
- Campaigns can currently be saved as drafts only. Serving is blocked until consent/opt-out, frequency enforcement, a real serving provider and event validation are implemented.
- Push delivery is not active until a push provider and platform credentials are configured.

## Next integration gates

1. Connect the consumer Android app to Supabase Auth.
2. Add stable sync UUIDs and Room migrations while preserving all existing local data.
3. Implement idempotent upload/download, offline outbox, retries, soft-delete propagation and conflict resolution.
4. Connect the iOS client to the same Auth identity and tables.
5. Test cross-device sync and RLS isolation with at least two ordinary accounts.
6. Complete macOS/Xcode build, Apple signing, TestFlight and device tests.
7. Finish Admin campaigns, remote config, release operations, push provider, persistent encrypted sessions and activity logs.

iOS cannot read the entire SMS inbox like Android. It must use manual entry and user-initiated import/share flows where supported.
