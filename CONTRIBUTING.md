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

Follow the GouveaTech repository policy and installed hooks. Do not bypass hooks or add unauthorized co-author or sign-off trailers. Never put signing keys, passwords, tokens, AVD data, or local diagnostics in Git. The MIT proposal under `docs/LICENCA_MIT_MINUTA.md` was rejected; `LICENSE` contains the prepared PolyForm Noncommercial 1.0.0 terms. Do not replace it or change the project's license without the owner's approval.

## Licensing and third-party material

Original LIBERTA code is prepared under the PolyForm Noncommercial License 1.0.0. It is source-available, not OSI-approved open source, and does not grant commercial use. This license does not replace licenses for AndroidX, test dependencies, or the bundled domain list; preserve their notices and license texts in THIRD_PARTY_NOTICES.md and docs/licenses/.

Before proposing third-party code, data, fonts, images, or other assets, identify the source and license and include the required original notices. Contributions must be authored or authorized by the contributor and explicitly offered for distribution with this project's noncommercial terms. Do not include material whose license or provenance is unknown.

## Project status

The repository is not public. Creating a contribution does not authorize publication, release, signing, or an external distribution.
