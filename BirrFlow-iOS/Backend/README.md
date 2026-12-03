# BirrFlow Supabase Backend

This is the dedicated backend for BirrFlow and is separate from NEGUS Digital.

- Project name: BirrFlow
- Project ref: wfrznthoiuwtdsrujohq
- Region: ap-south-1
- Project URL: https://wfrznthoiuwtdsrujohq.supabase.co
- Status: ACTIVE_HEALTHY

## Client configuration

Use the Supabase **publishable** key for iOS and Android clients. Never put a secret key or service-role key in a mobile app, repository, or client-side configuration.

Publishable key:
`sb_publishable_fxt8-6JffUpNvUY0IJhGYw_tPb3wYaW`

## Deployed database foundation

The following migrations have been applied to the dedicated project and their SQL sources are stored in `BirrFlow-Admin/supabase/migrations/`:

1. `20261203173203_birrflow_admin_foundation.sql` — profiles, staff roles, announcements, audit logs, role checks and initial admin RPCs.
2. `20261203173312_platform_control_and_security_hardening.sql` — Android/iOS device registrations, release inventory, remote configuration, campaigns and client event tables.
3. `20261203173412_rls_policy_and_rpc_hardening.sql` — consolidated row policies, platform targeting checks and function grants.
4. `20261203173444_profile_privilege_cleanup.sql` — removes unnecessary profile write privileges.

All current tables have RLS enabled. The database has no production users or financial ledger data yet. Admin RPCs are protected by role checks; the Supabase security advisor still flags authenticated access to SECURITY DEFINER RPCs because these endpoints are intentionally callable by signed-in staff and enforce owner/admin checks internally. Those findings must be rechecked after the final server/API design.

## Authentication and data migration

The Android app currently stores local profiles and uses a six-digit local PIN. That PIN hash is not a cloud password and must not be uploaded or reused as a Supabase Auth credential.

The next implementation step is to connect Supabase Auth to the Admin app and consumer clients. Existing Android Room entities and migration behavior must be inventoried before financial tables are designed. Preserve local records and only enable sync after ownership, duplicate handling, offline queueing and conflict resolution are tested.

## Platform control

- Android and iOS share the same cloud identity and per-user financial data.
- Admin release records, minimum/recommended versions, platform-targeted announcements, remote configuration and campaign records are now represented in the database.
- Native binary updates still require signed releases distributed through Google Play / an authorized Android channel or Apple App Store / TestFlight. Admin database changes cannot silently replace native code.
- Campaign delivery and metrics remain inactive until an approved ad-serving provider, user consent/opt-out handling, frequency enforcement and real client event reporting are implemented.
- Push delivery remains inactive until an actual push provider and platform credentials are configured.

## Privacy and platform differences

- Android and iOS must use the same authenticated user identity and shared financial records.
- iOS cannot read the entire SMS inbox like Android. Use manual entry and user-initiated import paths where supported; do not promise automatic inbox scanning on iOS.
- Never expose financial transaction descriptions to the admin dashboard by default. Start with aggregate metrics and audited access.
- Never expose the service-role/secret key in either mobile app or GitHub.
