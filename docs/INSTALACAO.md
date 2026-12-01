# Instalação e atualização

## Instalação oficial

1. Baixe o APK v1.0.0 na [página oficial](https://gouveatech.dev.br/liberta) ou na [GitHub Release](https://github.com/gouveatech/liberta/releases/tag/v1.0.0).
2. Confira o SHA-256 publicado em [SHA256SUMS](https://github.com/gouveatech/liberta/releases/download/v1.0.0/SHA256SUMS).
3. Abra o APK e, se o Android solicitar, autorize temporariamente a instalação para o aplicativo de origem escolhido. Depois da instalação, você pode remover essa autorização nas configurações do Android.
4. Ao abrir o LIBERTA, escolha se deseja ativar a proteção e autorize separadamente a VPN no diálogo do Android.

O LIBERTA requer Android 7.0 ou superior. A autorização da VPN é técnica e não impede você de controlar o aparelho. A proteção cobre consultas DNS convencionais que passam pela VPN; consulte [limitações técnicas](LIMITACOES.md).

## Atualizações

Instale atualizações obtidas pela página oficial ou pelo GitHub da GouveaTech. Para atualizar o aplicativo existente, o pacote precisa manter a assinatura oficial. Confira a versão e o SHA-256 em cada release. Não instale APKs de fontes não oficiais.

## Para desenvolvimento e homologação privada

Requisitos: Windows PowerShell ou Android Studio, JDK 17+, Android SDK Platform/Build Tools 36 e Gradle Wrapper 9.9.3 do projeto.

```powershell
$env:ANDROID_HOME = 'C:\caminho\para\Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $PWD '.android-user'
$env:GRADLE_USER_HOME = Join-Path $PWD '.gradle-home'
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleDebug
```