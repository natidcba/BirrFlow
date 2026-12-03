# BirrFlow platform completion requirements

This is the acceptance specification for the complete Android + iOS + Admin release. A UI preview or demo with fabricated metrics is not an acceptable completion.

## Products
- Android consumer app: preserve the existing Android experience and local data while adding secure account migration and shared sync.
- iOS consumer app: native iOS app with equivalent supported consumer workflows and the same authenticated identity and cloud records.
- Admin app: separate private Android app for the platform owner and explicitly authorized staff. Do not merge admin screens into the consumer app.

## Admin capabilities
1. Secure admin sign-in, strong biometric/device credential re-authentication, role-based access (owner, admin, support, analyst), session expiry and recovery.
2. Overview: total registered users, new users, active users, suspended/restricted users, DAU/WAU/MAU, retention, device/platform split (Android/iOS), app versions, sign-in activity, transaction counts, income/expense aggregates, currency distribution, and service health. Every metric must be computed from real, timestamped data with clear date filters; show unavailable metrics as unavailable, never fabricate.
3. User management: searchable/paginated directory, profile and account metadata, platform/device history, last active, registration date, account status, support notes, suspend/restrict/reactivate, and audited admin actions. Do not reveal passwords, PINs, authentication tokens, or private transaction descriptions by default.
4. Platform analytics: daily/weekly/monthly trends, cohorts and retention, onboarding completion, active devices, transaction volume and aggregate financial totals, provider/currency/category aggregates where the product data supports them, and exportable reports with access logging.
5. Activity and security: sign-in/security events, account changes, admin audit trail, suspicious activity indicators, session/revocation controls where supported, and filters.
6. Communications: draft, schedule if supported, publish, archive announcements and in-app notices; record delivery/read status only when clients report it.
7. Operations: feature flags/maintenance notices, minimum supported app versions, platform release/version inventory, backend health and error summaries, support queue/status if implemented.
8. Admin settings: staff roles and permissions, notification preferences, audit retention, owner-controlled security settings, and an explicit confirmation for destructive or high-impact actions.

## Security and privacy
- Use Supabase Auth identities shared by Android and iOS; enforce RLS for every exposed table.
- Privileged operations must be server-side functions/RPCs with role checks and append-only audit records.
- Never place service-role secrets in apps or GitHub. Mobile apps use only publishable/anon client configuration.
- Keep admin access least-privilege. Support/analyst roles must not receive owner powers.
- Default admin analytics to aggregates and limited account metadata; financial transaction details require a justified support workflow and audited access.
- No raw PIN/password storage. Design migration from existing local six-digit PIN profiles without silently uploading PIN hashes as authentication credentials.
- Add rate limits, account recovery, session handling, and security tests.

## Release acceptance gates
- Inventory every existing Android feature from source and document its iOS equivalent or a platform-specific limitation (notably iOS cannot scan the entire SMS inbox).
- Migrate/sync existing Android local records without data loss and support offline behavior/conflict resolution.
- Verify Android and iOS see the same account data after sign-in on multiple devices.
- Test RLS isolation with two ordinary users, staff roles, and owner; verify unauthorized access is denied.
- Test admin actions and audit logs end-to-end against real backend data.
- Run Android build/tests and iOS build/tests on supported toolchains; perform device-level smoke tests on both platforms.
- No placeholder dashboard values, fake users, nonfunctional controls, or claims of completion before tests pass.

## Current implementation status
The Supabase project exists and is healthy. The existing admin SQL migration is a foundation only. The consumer Android app currently has local-only account and Room database behavior. The iOS branch is a starter implementation. This specification does not imply these integrations or release gates have been completed.
