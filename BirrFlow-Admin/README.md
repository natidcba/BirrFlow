# BirrFlow Admin

A separate private Android administrator app for the BirrFlow consumer apps. It is not part of the consumer app and does not use the NEGUS Digital backend.

## Android app

- Kotlin + Jetpack Compose, dark/emerald/gold UI.
- AndroidX BiometricPrompt gate with device-credential fallback.
- Supabase Auth email/password sign-in and account registration screen.
- Role lookup against `public.admin_roles`; accounts without an assigned staff role are denied access.
- Live platform overview through the role-checked `admin_platform_overview()` RPC.
- User directory through `admin_list_users()`.
- Activate/restrict/suspend controls through the audited `admin_set_user_status()` RPC.
- Platform-targeted announcement publishing through `admin_publish_announcement()`.
- Uses only the Supabase publishable key. No service-role or secret key is embedded.
- Auth session is currently held in memory; persistent encrypted session storage and explicit session revocation are still pending.

## Build

Requires JDK 17 and Android SDK 35.

```bash
gradle :app:assembleDebug
```

The GitHub Actions workflow `.github/workflows/build-admin.yml` builds, verifies and uploads a debug APK artifact on Admin source changes.

## Backend

BirrFlow has a dedicated Supabase project. It is separate from NEGUS Digital.

- Project ref: `wfrznthoiuwtdsrujohq`
- Project URL: `https://wfrznthoiuwtdsrujohq.supabase.co`

Applied migration sources are stored in `supabase/migrations/`:

1. `20261203173203_birrflow_admin_foundation.sql`
2. `20261203173312_platform_control_and_security_hardening.sql`
3. `20261203173412_rls_policy_and_rpc_hardening.sql`
4. `20261203173444_profile_privilege_cleanup.sql`
5. `20261203174009_consumer_financial_schema.sql`
6. `20261203174022_financial_schema_trigger_fix_and_default_categories.sql`
7. `20261203174200_release_campaign_activation_guard.sql`

The schema includes profiles, staff roles, audit logs, platform/device registrations, app release inventory, remote configuration, announcements, campaigns, transactions, categories, budgets, merchant rules, goals and cloud preferences. All 17 public tables have RLS enabled. The 16 standard Android categories are seeded. Admin mutations run through role-checked RPCs and are audited.

## First owner account

1. Open the Admin app and choose **Create a new account**.
2. Register using the email and password that should own the BirrFlow platform.
3. Complete email verification if Supabase Auth requests it.
4. The account does not automatically become an administrator. After registration, the project owner must assign the exact Auth user UUID the `owner` role in the Supabase SQL Editor. Never grant owner access based only on a display name or a client-side claim.

Example SQL, to run only after confirming the intended account's exact email:

```sql
insert into public.admin_roles (user_id, role)
select id, 'owner'
from auth.users
where email = 'YOUR_CONFIRMED_ADMIN_EMAIL'
on conflict (user_id) do update set role = 'owner';
```

Do not share the account password or any secret key in chat.

## Current integration status

The Admin app now has live authentication, overview, user-directory, account-status and announcement RPC wiring in source. It still needs a successful CI build and a real owner account to exercise these paths against the backend.

Not yet implemented or verified:
- consumer Android/iOS Supabase authentication and financial-data sync;
- full Android Room entity inventory and lossless migration;
- campaign creation UI, ad serving, consent/frequency enforcement and provider analytics;
- push-notification provider setup and delivery;
- release automation with Google Play / Apple App Store signing and credentials;
- encrypted persistent Admin session storage and session revocation;
- complete activity/security log screens and full staff-role management.

Never claim these as live until the real end-to-end tests pass. Admin metrics must remain unavailable rather than fabricated when their source data is not yet connected.
