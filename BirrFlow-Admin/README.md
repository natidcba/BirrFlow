# BirrFlow Admin

A separate Android application for trusted platform administrators.

## Current stage
This repository folder contains the first UI foundation: a dark emerald/gold admin overview, navigation shell, module placeholders, and explicit backend-not-connected states. It does **not** yet read real user data or perform administrative actions.

## Build
Requires JDK 17 and Android SDK 35.

```bash
gradle :app:assembleDebug
```

## Security and integration plan
The main BirrFlow app currently keeps account profiles and financial records locally on each device. Therefore this admin app cannot truthfully show a global user list yet. Before enabling user search, account suspension, announcements, or analytics, implement a shared backend with:
- server-side authentication and explicit admin roles (no client-side secret or hard-coded admin password);
- least-privilege APIs and audit logs for every privileged action;
- consent-aware account metadata only; private financial records remain inaccessible by default;
- secure token storage, TLS, rate limiting, and account recovery;
- migration/opt-in flow from local-only accounts to cloud accounts.

The admin app is intentionally a separate Gradle Android project under this repository for now. It can be moved to its own GitHub repository later without coupling its runtime to the main BirrFlow app.
