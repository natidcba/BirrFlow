# BirrFlow iOS — Foundation

This folder contains the native iOS implementation foundation for BirrFlow. The target is feature parity with Android, not a reduced companion app.

## Platform strategy
- Keep the existing Android application and its SMS transaction detection unchanged.
- Build a native iPhone application with SwiftUI.
- Use a shared backend/API for cross-device accounts and transaction synchronization once the backend migration is implemented and secured.
- On iOS, support manual transaction entry and shared transactions. iOS apps cannot read a user's entire SMS inbox; do not promise Android-style automatic SMS import.

## Current status
This is a source-code foundation, not a release-ready iOS app. The current Android project is Kotlin/Gradle and the repository does not yet contain an iOS Xcode project. The Swift files here must be added to an iOS App project in Xcode (iOS 17 or later) before they can be built and run.

The current Android README describes local account/transaction storage and a backend migration foundation. Therefore, cross-device synchronization is **not implemented** by this initial iOS scaffold. Do not store secrets or privileged backend keys in the app.

## Source files
- `BirrFlowiOSApp.swift`: SwiftUI app entry point and local SwiftData container.
- `TransactionRecord.swift`: local transaction model.
- `ContentView.swift`: starter dashboard and manual transaction-entry flow.

## Feature parity and backend safety
See [FEATURE_PARITY.md](./FEATURE_PARITY.md) for the verified Android capabilities, iOS equivalents, release checklist, and backend safety gates.

The connected Supabase project currently contains NEGUS Digital restaurant/business-platform tables and no BirrFlow financial ledger. It has not been modified for BirrFlow. Do not connect BirrFlow clients to it or add financial tables there until a dedicated backend is confirmed.

## Next implementation phases
1. Inspect and document the existing Android transaction schema and business rules from the complete Android source.
2. Finalize a secure shared backend schema, per-user access policies, authentication, and migration strategy. Preserve existing Android local data.
3. Implement iOS authentication and API-backed sync; add conflict handling, offline queueing, and account export/deletion.
4. Port feature parity: account management, transaction categories, analytics, budgets, recurring items, and settings after verifying which features exist in Android.
5. Add tests, CI for iOS builds on macOS runners, accessibility/localization, and TestFlight/App Store release configuration.

## Build requirement
Use Xcode on macOS to create an iOS App project (deployment target iOS 17+) and add the three Swift files. This environment cannot run Xcode or produce a verified iOS binary, so the scaffold must be built and tested on a Mac before calling it compatible or release-ready.
