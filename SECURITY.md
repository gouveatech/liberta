# Security policy

## Supported version

The only version maintained during this local release-candidate phase is the current `main` branch. No public release or public security-response channel is active yet.

## Reporting a vulnerability

Do not post secrets, personal data, exploit details, or sensitive diagnostics in a public issue. Before enabling a public repository, GouveaTech must configure a private vulnerability-reporting channel and define response ownership. Until then, keep reports in a private channel already designated by the project owner; do not send real browsing history or credentials.

## Scope and privacy

Reports may cover the Android VPN lifecycle, domain filtering, local diagnostics, PIN/reflection controls, build configuration, and dependency integrity. Diagnostic exports must contain operational events only and must not contain queried domains, URLs, IP addresses, page contents, messages, credentials, or browsing history. Never test against real gambling services or financial transactions.

The Android app is a voluntary filter, not a device-management agent. A device owner can stop the VPN, clear app data, or uninstall it. A local PIN is not protection against Android settings or device-owner access.

## Release gates

No release should be published until the project has an approved production signing key and recovery plan, a reviewed public privacy policy, a private reporting channel, dependency verification, and independent security review. See [distribution blockers](docs/DISTRIBUICAO.md).
