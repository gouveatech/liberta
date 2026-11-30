# Contributing

LIBERTA is a GouveaTech social-impact project. Changes should preserve its voluntary, local-first, privacy-preserving behavior and its approved identity:

- No ads, subscription, account requirement, backend dependency, or data commercialization.
- No monitoring of messages, credentials, page contents, URLs, or browsing history.
- No HTTPS interception, interception certificates, root, exploit, concealment, or persistence outside Android's official consented APIs.
- Preserve the legitimate Android recovery path and essential device functions.
- Keep the Android implementation native Kotlin and use official platform APIs where practical.
- Preserve third-party notices and licenses; do not reclassify legal status of domains based on a third-party blocklist.

## Local workflow

1. Read the relevant design and mission reports before changing a subsystem.
2. Build with the checked-in Gradle Wrapper and the official repositories configured in `settings.gradle.kts`.
3. Run `:app:testDebugUnitTest` and `:app:assembleDebug` as separate Gradle commands to keep memory use predictable. Run instrumented AVD tests for VPN/network changes.
4. Do not run tests against real gambling services, financial flows, emergency calling, or the owner's personal device without a separately approved test plan.
5. Review generated files and confirm diagnostic data remains domain-free.

## Authorship and repository integrity

Follow the GouveaTech repository policy and installed hooks. Do not bypass hooks or add unauthorized co-author or sign-off trailers. Never put signing keys, passwords, tokens, AVD data, or local diagnostics in Git. The MIT text under `docs/LICENCA_MIT_MINUTA.md` is not an approved license and must not be moved to `LICENSE` without an explicit decision.

## Project status

The repository is not public. Creating a contribution does not authorize publication, release, signing, or an external distribution.
