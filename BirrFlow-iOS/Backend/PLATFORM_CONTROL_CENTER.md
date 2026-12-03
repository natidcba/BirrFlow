# BirrFlow Central Platform Control Center

This specification extends PLATFORM_ACCEPTANCE.md. The Admin app is the single control plane for the Android and iOS consumer apps.

## 1. App release and update management
Admin can:
- Register Android and iOS release records independently, with version, build number, release notes, release channel, release date and rollout state.
- Configure minimum supported version and recommended version per platform.
- Publish maintenance notices and upgrade notices to either platform or both.
- Manage staged rollout percentages and pause/continue a rollout where the distribution provider supports it.
- View adoption by platform, app version and release cohort; identify outdated clients.
- Trigger a CI/CD release workflow only after authorized signing credentials, store integrations and explicit release approval are configured.

Important platform boundary:
- Native Android and iOS binaries cannot be silently replaced just because an admin changes a database setting. Production binary updates must be built, signed and distributed through Google Play / an authorized Android distribution channel and Apple App Store / TestFlight.
- Admin can initiate or manage configured release workflows and control update prompts/ minimum-version gates. Store review, signing, and distribution requirements still apply.
- Remote configuration can update eligible server-driven content and feature flags without a binary release. It must not be used to download and execute arbitrary code or bypass store policies.

## 2. Announcements and messaging
- Compose once and target Android, iOS, or both.
- Draft, preview, schedule, publish, pause and archive.
- Support in-app banners, inbox messages and push notifications.
- Track eligible recipients, send attempts, delivery where provider-reported, opens and dismissals.
- Localize content and respect user notification preferences.
- Keep operational/security notices separate from promotional content.

## 3. Advertising and campaigns
- Create campaigns with title, creative assets, destination/deep link, start/end dates, budget metadata, campaign status and platform targeting.
- Audience rules should be privacy-preserving and based on non-sensitive criteria such as platform, app version, language preference and broad engagement cohorts.
- Do not target or infer sensitive financial circumstances, account balances, transaction descriptions, health, or other sensitive traits.
- Include frequency caps, opt-out/consent controls where required, and clear labeling of sponsored content.
- Report impressions, clicks, conversions only where the apps and approved measurement provider actually report them.
- Ads require an implemented ad-serving/measurement provider and applicable platform/privacy disclosures. The admin dashboard must not imply ads are live until that integration is configured and verified.

## 4. Remote configuration and feature flags
- Manage platform-specific feature flags and configuration values with validation, versioning, audit logs and rollback.
- Target Android, iOS, both, or supported app-version cohorts.
- Use safe defaults and gradual rollout; emergency disable controls for risky features.
- Configuration is data only; no arbitrary executable code delivery.
- Show the last fetched configuration timestamp and client adoption status.

## 5. Platform-wide control dashboard
- Global overview plus Android/iOS comparison.
- Release adoption and outdated-version counts.
- Announcement and notification delivery/open metrics.
- Campaign status and measured performance.
- Feature-flag state and rollout progress.
- Maintenance state and backend health.
- Audit log for every admin action, including actor, target, time and before/after values.

## 6. Permissions and approval
- Owner has full platform control.
- Admin can manage day-to-day operations according to assigned permissions.
- Support can handle approved support workflows but cannot publish releases or change security roles by default.
- Analyst is read-only and sees aggregated metrics by default.
- Require re-authentication and explicit confirmation for releases, mandatory updates, mass notifications, campaign activation and maintenance-mode changes.
- All privileged changes execute server-side with role checks and append-only audit events.

## 7. Acceptance tests
- Publish one announcement to both platforms and verify each client receives it once.
- Target Android only and verify iOS does not receive it, and vice versa.
- Change a feature flag and verify clients fetch and apply it safely, with rollback tested.
- Configure a minimum version and verify old/new client behavior without pretending a binary was installed.
- Run a staged release through configured CI/store integrations in a test channel.
- Create a campaign and verify impression/click reporting only from real client/provider events.
- Verify permissions, opt-outs, frequency caps, audit trails and failure handling.
- No UI control is marked complete until its end-to-end behavior is tested against real services.

## Status
This is a requirements document, not proof that the features have already been implemented. Release automation, push provider, ad provider, remote config, client SDK integration and store credentials remain separate implementation and verification tasks.
