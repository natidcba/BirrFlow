# BirrFlow Supabase Backend

This project is the dedicated backend for BirrFlow. It is separate from NEGUS Digital.

- Project name: BirrFlow
- Project ref: wfrznthoiuwtdsrujohq
- Region: ap-south-1
- Project URL: https://wfrznthoiuwtdsrujohq.supabase.co
- Status: ACTIVE_HEALTHY

## Client configuration

Use the Supabase **publishable** key for iOS and Android clients. Never put a secret key or service-role key in a mobile app, repository, or client-side configuration.

Publishable key:
`sb_publishable_fxt8-6JffUpNvUY0IJhGYw_tPb3wYaW`

## Data model and migration status

The new project is currently empty. Do not connect production clients yet.

Before creating tables, map the Android Room entities and migration behavior from the existing Android source. Then implement the shared schema with row-level security so each signed-in user can access only their own records.

The Android app currently has local profile/database behavior. A safe migration must preserve existing local data and must not silently replace the current sign-in flow. Authentication and PIN handling need an explicit migration design; never store a raw PIN in the database.

## Platform parity notes

- Android and iOS must use the same authenticated user identity and shared financial records.
- Keep offline/local behavior where practical and define conflict handling before enabling sync.
- iOS cannot read the entire SMS inbox like Android. Provide manual entry and user-initiated import paths where supported; do not promise automatic inbox scanning on iOS.
- Enable RLS on every exposed table and test cross-user isolation before production use.

## Current state

Backend project created and verified healthy. No tables, policies, migrations, or production data have been added yet.
