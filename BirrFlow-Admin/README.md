# BirrFlow Admin

Separate Android administrator application for BirrFlow (NEGUS).

## Android app
- Kotlin + Jetpack Compose, dark/emerald/gold UI.
- Native AndroidX BiometricPrompt gate using strong biometrics with device-credential fallback.
- Overview, Users, Activity and Settings tabs.
- Search and category filters are UI-ready; platform data is deliberately not fabricated.
- Settings currently control the current UI session. Persistent settings require secure preference/backend wiring.

## Build
Requires JDK 17 and Android SDK 35.
```bash
gradle :app:assembleDebug
```

## Backend foundation (Supabase)
The SQL migration at `supabase/migrations/202611200001_birrflow_admin.sql` creates:
- profiles linked to Supabase Auth identities;
- server-side admin roles;
- announcements;
- append-only-by-client audit/event visibility;
- RLS policies and a role-checked admin overview RPC.

Apply the migration to a Supabase project. Create the first Auth user, then promote that exact UUID to owner using the bootstrap SQL comment in the migration. Keep the service-role key server-side only.

## Integration status and required next phase
This repository's existing BirrFlow Android app currently stores account and transaction data locally. The new admin schema is a secure backend foundation, **not a completed live migration**. Before real users appear:
1. Create a Supabase project and apply the migration.
2. Configure the main BirrFlow app with Supabase Auth and migrate/opt-in existing accounts.
3. Configure the admin app with the project URL and anon key (these are public client config, not service-role secrets).
4. Implement authenticated Supabase client calls for overview, users, announcements and events; enforce all role checks through RLS/RPC.
5. Add server-side audited account status changes and announcement publishing.
6. Test with non-admin, support, analyst and owner accounts.

The current UI clearly marks data as unavailable until that integration is complete. It does not expose private financial records to administrators by default.
