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
- Gradle Wrapper 9.1.0 and Android Gradle Plugin 9.0.1 are declared in the project.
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

This candidate is `0.5.0-rc.1` (`versionCode 5`). The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Without a configured release key, the release APK is **unsigned and cannot be installed as a distribution build**. See [release signing and key protection](docs/ASSINATURA_RELEASE.md).

## Installation and use

ADB is optional and only for development or validation. Everyday use does not require a computer, debugging, or developer options. Users install through an Android channel and grant Android's official VPN consent dialog. Protection starts only after this voluntary action. See [installation instructions](docs/INSTALACAO.md).

## Known limitations

This version filters names seen in conventional DNS queries that pass through the VPN. DNS over TCP, Private DNS/DoT, browser or app DoH, a directly selected DNS server, proxies, another VPN, and direct IP access may bypass the filter. The app does not intercept HTTPS or filter general web traffic. The list may be stale or contain false positives and does not determine the legal status of each domain.

On ordinary Android devices, the operating system and device owner can still stop the VPN, clear app data, or uninstall the app. The PIN and reflection period are in-app barriers, not Android administrative controls. Lockdown (“Block connections without VPN”) is discouraged because this filter does not carry all traffic.

Read the [limitations matrix](docs/LIMITACOES.md), [privacy policy draft](docs/PRIVACIDADE_MINUTA.md), and [Mission 012 report](docs/RELATORIO_MISSAO_012.md). This remains a local release candidate; documentation, signing key, public privacy policy, store review, and physical-device validation still need their own decisions and evidence.

## Support

The Help and recovery screen links to the Brazilian Ministry of Health's official [gambling and health guidance](https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude) and opens the dialer for [CVV 188](https://cvv.org.br/ligue-188-3/). In an emergency, seek an emergency unit or call SAMU at 192. LIBERTA is not a substitute for treatment or emergency services.

## License and distribution

Original code is prepared under the **PolyForm Noncommercial License 1.0.0**, as source-available noncommercial software. The license is not OSI-approved open source and does not grant commercial rights to third parties. See [COPYRIGHT.md](COPYRIGHT.md) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md); third-party libraries and lists remain under their own licenses in [docs/licenses](docs/licenses/).

The MIT draft was rejected by the owner and does not apply; see [the decision record](docs/LICENCA_MIT_MINUTA.md). The privacy policy is a draft for approval in Portuguese and English; its planned email channels and URL have not been confirmed operational. No repository, release, or APK has been published in this phase.

See [CHANGELOG.md](CHANGELOG.md), [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), and [distribution documentation](docs/DISTRIBUICAO.md).
