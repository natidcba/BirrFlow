# BirrFlow iOS feature-parity plan

The iPhone app is intended to be a full BirrFlow client, not a reduced companion. The Android app remains the reference implementation. Do not mark a feature complete until its iOS behavior, data rules, and tests match Android.

## Confirmed Android capabilities from the repository's account and overlay sources

| Area | Android behavior verified in source | iOS implementation requirement |
|---|---|---|
| Identity | Local profiles with name, email/phone, account type, six-digit PIN; register, login, return-account unlock, logout; multiple profiles | Secure sign-in and account switching. Never reuse Android's local PIN hash as a cloud credential. Use a proper account recovery flow. |
| Account types | Business Owner, Student, Employee, Personal User | Preserve the same choices and profile metadata. |
| Ledger isolation | Each local profile has its own Room database; first profile inherits legacy `birrflow.db` | Scope every cloud record to the authenticated user; do not expose one profile's records to another. |
| SMS transaction intake | Android receives/parses supported bank and wallet SMS messages | iOS cannot read the full SMS inbox. Provide manual entry and user-initiated import/share options where available; clearly explain this platform difference. |
| Provider analytics | Income, expense, net and transaction counts by bank/e-money provider for a selected period | Match Android calculations and provider labels once the full bank/provider enum is ported. |
| Date analytics | Preset periods, custom start/end dates, Ethiopian calendar year handling | Match period boundaries, local timezone (EAT), custom date selection and Ethiopian-calendar behavior. |
| Localization and display | English/Amharic labels and amount-visibility setting are present in Android overlay sources | Provide equivalent language and privacy controls with accessible iOS controls. |
| Security and appearance | Biometric lock, theme and cinematic appearance settings are referenced in Android source | Use Face ID / device passcode with equivalent lock behavior; match supported appearance preferences. |

## Not yet verified

The zipped Android application source contains the full feature implementation, but this repository inspection has so far only exposed the build archive and the overlay source. Do not assume budgets, recurring transactions, exports, category editing, or any other uninspected feature exists. Extract and inventory the complete Android source before closing the parity checklist.

## Shared-data architecture gate

The currently connected Supabase project is named **NEGUS Digital**. Its existing public tables are for a business/restaurant platform (businesses, menus, orders, branches, staff, plans, and payment requests); its migration history does not show a BirrFlow financial ledger. Do not add BirrFlow financial tables to that project or point the iOS app at it until the owner confirms it is the intended BirrFlow backend or provisions a dedicated project.

The Android app currently stores profiles and transactions locally. A safe migration must be opt-in and non-destructive:
1. Create a dedicated BirrFlow backend with Supabase Auth and per-user row-level security.
2. Define and test the canonical ledger schema from the complete Android `Txn`, category, settings, and database models.
3. Add Android cloud sign-in/sync without deleting or rewriting existing Room databases.
4. Add iOS sign-in, local/offline persistence, sync queue, conflict handling, and account export/deletion.
5. Test two-device synchronization and cross-account isolation before enabling it for users.

Never ship a Supabase service-role key in either client. The iOS client may use only the public publishable/anon key with RLS enforced.

## Release gates

- [ ] Complete Android source and feature inventory reviewed.
- [ ] Canonical data model mapped field-for-field from Android.
- [ ] Dedicated backend confirmed and secured with RLS tests.
- [ ] Android migration and backward compatibility tested.
- [ ] iOS screens and behavior match each verified Android feature.
- [ ] iOS offline mode and sync conflict tests pass.
- [ ] Xcode project, signing, macOS CI, and device tests pass.
- [ ] TestFlight validation completed.

This source-only repository state is not yet a runnable or release-ready iOS app. A successful Xcode build and real-device test are required before claiming iPhone compatibility.
