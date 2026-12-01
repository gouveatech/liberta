# Security policy

## Supported version

LIBERTA 1.0.0 is the current public release. Download it from the [official page](https://gouveatech.dev.br/liberta) or the [GitHub Release](https://github.com/gouveatech/liberta/releases/tag/v1.0.0).

## Reporting a vulnerability

Private vulnerability reporting is enabled in the GitHub repository. GouveaTech is responsible for reports, with technical support from authorized maintainers. Do not post secrets, personal data, exploit details, or sensitive diagnostics in public issues; do not send browsing history or credentials.

Reports may cover the Android VPN lifecycle, domain filtering, local diagnostics, PIN and reflection controls, build configuration, and dependency integrity. Diagnostic exports must not contain queried domains, URLs, IP addresses, page contents, messages, credentials, or browsing history.

LIBERTA is a voluntary filter, not a device-management agent. The device owner and Android can stop the VPN, clear app data, or uninstall the app. The local PIN does not control Android settings or device-owner access.

## Future releases

Future APK updates must retain the official signing key, use a higher `versionCode`, and include a checksum. Reported vulnerabilities should be handled through the private reporting channel.