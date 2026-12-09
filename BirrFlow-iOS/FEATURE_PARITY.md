# BirrFlow Android-to-iOS feature parity

The Android source snapshot from the successful repository build was extracted and inspected. Android remains the reference implementation. iOS must provide equivalent workflows and shared cloud data wherever the platform permits.

## Verified Android product features

| Area | Confirmed implementation | iOS requirement |
|---|---|---|
| Local identity | Multiple local profiles; name, contact, account type; local six-digit PIN; separate Room database per profile | Use Supabase Auth email/phone identity and account recovery. Never upload/reuse the six-digit PIN hash. Preserve profile account type. |
| Account types | Business Owner, Student, Employee, Personal User | Same account-type options; this is profile metadata, not an admin/security role. |
| Transactions | Income/expense; amount, fee, optional balance; bank/provider; counterparty; merchant key; reference; timestamp; category; note; personal/business ledger; pending/done/skipped review; SMS/shared/manual source | Same transaction semantics, integer minor units, review state and personal/business separation. |
| SMS parsing | Bank/wallet SMS parser, sender/provider matching, message-body hash duplicate detection, recent/live expense review flow | iOS cannot scan the full SMS inbox. Offer manual entry and user-initiated share/import paths supported by iOS. Never claim full inbox parity. |
| Providers | Telebirr, CBE Birr, CBE, BOA, Awash, Dashen, Amole, Abay, Wegagen, Zemen, Nib, Coop, Hibret, Bunna, Enat, Siinqee, M-PESA, Oromia, Lion, DBE, Debub Global, Global, ZamZam, Hijra, Goh Betoch, Amhara, Ahadu, Tsehay, Tsedey, Shabelle, Sidama, Gadaa, Omo, Berhan, Rammis, Siket, Addis Bank, Addis International, e-Birr, HelloCash, M-Birr, Kacha, Yaya Wallet, GizePay, VitaBirr, ToloPay, FinPay, AdmasPay, Cash and Other | Port provider labels and matching display rules. Provider-specific automatic intake is Android-only unless iOS offers a supported import path. |
| Categories | 16 seeded categories (12 expense, 4 income), English and Amharic names, emoji, color, type; user-created categories supported | Same seeded catalogue, localized names, custom categories and ordering. |
| Budgets | Overall budget (category ID 0) and per-category limits | Same overall/per-category budget behavior. |
| Merchant rules | Remember category and personal/business ledger per merchant key | Same learning behavior, scoped to the authenticated account. |
| Goals | Name, emoji, target amount, saved amount, optional deadline, creation date, progress | Same goal creation/editing/progress behavior. |
| Analytics | Income, expense, net, provider counts; shared period filters; personal/business ledger filters; pending/review states | Match calculation logic and filters exactly. |
| Calendar and locale | English, Amharic and Oromo settings; Ethiopian calendar option; date handling | Match all three languages, EAT timezone and Ethiopian calendar calculations. |
| Privacy and appearance | Hide amounts, biometric lock, screenshot/recents privacy, cinematic/reduced-motion preference, system/dark/light theme | Use Face ID/device passcode, iOS screen-capture/privacy affordances where available, and equivalent appearance settings. |
| Notifications | Expense/income notifications, pending transaction review notifications, reminders | Recreate supported local and push notifications with user permission and preference controls. |
| Import/export | SMS inbox import on Android; shared/pasted message ingestion; CSV export | Manual entry, share-sheet import and CSV export. SMS inbox scanning remains Android-only. |
| Data reset | User can clear transactions, budgets, goals and merchant rules; categories are reseeded | Provide an explicit confirmation and equivalent deletion behavior, while keeping cloud account deletion separate and clear. |

## Actual Android Room entities

The Android Room database currently contains:

- `txns`: transaction records with amount/fee/balance in minor units, bank, counterparty, merchant key, reference, timestamp, category, note, ledger, review state, source, body hash and local raw SMS body.
- `categories`: localized system and custom categories.
- `budgets`: per-category budget limits; category ID 0 is the overall budget.
- `merchant_rules`: remembered merchant category and ledger.
- `goals`: savings targets and progress.

The Room schema is version 1. Each local account uses its own database file; the first account retains `birrflow.db`. Existing transaction rows must be preserved during the future Room migration.

## Deployed shared cloud schema

The dedicated BirrFlow Supabase project now contains:

- profiles and profile account type;
- system/custom categories (the 16 Android default categories are seeded);
- transactions, budgets, merchant rules, goals and cloud-synced user preferences;
- device installations, app releases, remote configuration, announcements, campaign records and event reporting;
- admin roles and append-only audit records.

All public tables have RLS enabled. Financial records are scoped to `auth.uid()`; admin clients do not receive direct read access to transaction rows. Raw SMS bodies and local PIN hashes are not stored in cloud tables.

## Safe migration and sync requirements

1. Add a stable UUID sync identifier to each existing local transaction/category/goal. Generate and persist it locally before uploading.
2. Sign in using Supabase Auth; do not silently convert local PIN hashes into cloud passwords.
3. Upload categories first and map local category IDs to cloud UUIDs.
4. Upload transactions, budgets, merchant rules, goals and preferences in an idempotent migration batch. The cloud schema includes legacy local-ID mapping fields and per-user unique client IDs.
5. Keep the original Room database intact until the user confirms migration success and a verified backup/export exists.
6. Add an offline outbox, retry/backoff, soft-delete propagation, sync version checks and deterministic conflict resolution.
7. Test with two accounts and two devices: no account may read or overwrite another account's data.
8. Only enable automatic sync after restore, partial-failure and duplicate-import tests pass.

## iOS build status

The repository currently contains an iOS starter source folder, not a complete Xcode project. There is no verified Xcode build, signing configuration, TestFlight upload or real-device test yet. Native iOS compilation requires macOS/Xcode CI and Apple signing configuration. Do not mark iOS compatibility complete until those gates pass.
