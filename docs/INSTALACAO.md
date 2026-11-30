# Instalação e atualização

## Para desenvolvimento e homologação privada

Requisitos: Windows PowerShell ou Android Studio, JDK 17+, Android SDK Platform/Build Tools 36 e Gradle Wrapper 9.1.0 do projeto.

```powershell
$env:ANDROID_HOME = 'C:\caminho\para\Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $PWD '.android-user'
$env:GRADLE_USER_HOME = Join-Path $PWD '.gradle-home'
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:testDebugUnitTest
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleDebug
```

O APK debug local fica em `app/build/outputs/apk/debug/app-debug.apk`. Para instalar em AVD autorizado de homologação:

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r "app\build\outputs\apk\debug\app-debug.apk"
```

Não use `adb uninstall` para resolver incompatibilidade de certificado sem preservar os dados da instalação. Builds debug que precisam atualizar o mesmo perfil precisam da mesma chave debug local; mantenha `.android-user/` privada e fora do Git.

## Para distribuição futura

Ainda não há download oficial. Uma distribuição só poderá ser ativada depois de aprovados licença, política de privacidade pública, canais de apoio e chave de produção. Após essa decisão:

1. Produza `assembleRelease` com uma chave exclusiva protegida conforme [ASSINATURA_RELEASE.md](ASSINATURA_RELEASE.md).
2. Verifique assinatura, pacote, `versionCode`, tamanho e SHA-256 do APK.
3. Publique a soma SHA-256 junto do artefato em um canal oficial controlado pela GouveaTech.
4. Instruções ao público devem explicar que a instalação de APK fora da Play requer consentimento do Android para aquela fonte e pode ser atualizada somente por pacote com o mesmo certificado.
5. Atualizações futuras devem usar `versionCode` maior, assinatura idêntica e URL oficial. Não encaminhe APK por links temporários ou canais de terceiros.

Nenhuma etapa acima foi publicada nesta missão. O formato planejado para uma release está em [.github/release.yml](../.github/release.yml) e no roteiro [DISTRIBUICAO.md](DISTRIBUICAO.md).
