# LIBERTA — Android app

**Your life is worth more.** A social initiative by GouveaTech. Campaign: **Your life is worth more than any bet.**

LIBERTA is a free, voluntary support tool that creates a barrier to gambling-related websites on the device. It has no ads, subscriptions, accounts, or data commercialization. It does not replace medical or psychological care.

## What it does

- Applies a local domain list without an account or backend.
- Filters conventional UDP/53 DNS queries captured by Android's consented VPN service.
- Keeps settings, trusted-person PIN state, and operational diagnostics on the device.
- Does not record queried domains, URLs, HTTPS content, messages, credentials, or browsing history.
- Lets the user export local diagnostics voluntarily.

## Build requirements

- Android Studio or Android SDK Platform 36 and Build Tools 36.
- JDK 17 or later.
- Gradle Wrapper 9.9.3 and Android Gradle Plugin 9.0.1 are declared in the project.
- Dependencies are resolved from Google Maven, Maven Central, and Gradle Plugin Portal.
- The Wrapper SHA-256 is pinned in `gradle/wrapper/gradle-wrapper.properties`; Gradle artifacts are checked against hashes in `gradle/verification-metadata.xml`.

In PowerShell, from the checkout root:

```powershell
$env:ANDROID_HOME = 'C:\path\to\Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $PWD '.android-user'
$env:GRADLE_USER_HOME = Join-Path $PWD '.gradle-home'
```

Run JVM/Robolectric tests and build the debug APK as separate commands to keep memory use predictable:

```powershell
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:testDebugUnitTest
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleDebug
```

Build an unsigned release variant and the instrumented test APK:

```powershell
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleRelease
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleDebugAndroidTest
```

**Available version:** 1.0.0 (`versionCode 6`). Download the [signed release APK](https://github.com/gouveatech/liberta/releases/download/v1.0.0/Liberta-v1.0.0.apk), verify [SHA256SUMS](https://github.com/gouveatech/liberta/releases/download/v1.0.0/SHA256SUMS), and visit the [official page](https://gouveatech.dev.br/liberta). The APK SHA-256 is `6AC2750FBEE22804EF4FA39B8C25AFA4D132AE91B9D88BACC6B54860F1E48A6F`.

## Installation and use

ADB is optional and only for development or validation. Everyday use does not require a computer, debugging, or developer options. Users install through an Android channel and grant Android's official VPN consent dialog. Protection starts only after this voluntary action. See [installation instructions](docs/INSTALACAO.md).

## Known limitations

This version filters names seen in conventional DNS queries that pass through the VPN. DNS over TCP, Private DNS/DoT, browser or app DoH, a directly selected DNS server, proxies, another VPN, and direct IP access may bypass the filter. The app does not intercept HTTPS or filter general web traffic. The list may be stale or contain false positives and does not determine the legal status of each domain.

On ordinary Android devices, the operating system and device owner can still stop the VPN, clear app data, or uninstall the app. The PIN and reflection period are in-app barriers, not Android administrative controls. Lockdown (“Block connections without VPN”) is discouraged because this filter does not carry all traffic.

Read the [limitations matrix](docs/LIMITACOES.md), the [Portuguese privacy policy](docs/PRIVACIDADE.md), or the [English policy](docs/PRIVACY_POLICY.md). The policy is also published at https://gouveatech.dev.br/liberta/privacy.

## Support

The Help and recovery screen links to the Brazilian Ministry of Health's official [gambling and health guidance](https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude) and opens the dialer for [CVV 188](https://cvv.org.br/ligue-188-3/). In an emergency, seek an emergency unit or call SAMU at 192. LIBERTA is not a substitute for treatment or emergency services.

## License and distribution

Original code is prepared under the **PolyForm Noncommercial License 1.0.0**, as source-available noncommercial software. The license is not OSI-approved open source and does not grant commercial rights to third parties. See [COPYRIGHT.md](COPYRIGHT.md) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md); third-party libraries and lists remain under their own licenses in [docs/licenses](docs/licenses/).

The public release is at https://github.com/gouveatech/liberta. See [LICENSE](LICENSE), [COPYRIGHT.md](COPYRIGHT.md), and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for license terms and notices.

See [CHANGELOG.md](CHANGELOG.md), [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), and [distribution documentation](docs/DISTRIBUICAO.md).
