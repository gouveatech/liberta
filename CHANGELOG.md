# Changelog

Changes are recorded per local mission. This file does not announce a public release.

## 0.5.0-rc.1 — local candidate, not published

- Added official SUS and CVV support actions to Help and recovery; the CVV button opens the dialer and never places a call automatically.
- Disabled cloud backup and device-to-device transfer for private app data with explicit Android 11-and-lower and Android 12+ backup rules.
- Added an accessibility description to the onboarding illustration and regression assertions for each onboarding step.
- Added an Android instrumented HTTPS/DNS smoke test for an LIBERTA-only AVD.
- Prepared a minified, resource-shrunk release build that remains unsigned unless an external production keystore is explicitly configured.
- Updated existing AndroidX, Material, Robolectric, and ASM dependencies to stable releases and added Gradle dependency verification metadata.
- Prepared bilingual project and distribution documentation, privacy draft, limitations, security guidance, and an unapproved MIT license draft.
- No repository, APK, or release was published.
