# LIBERTA — aplicativo Android

**Sua vida vale mais.** Uma iniciativa social da GouveaTech. Campanha: **Sua vida vale mais que qualquer aposta.**

O LIBERTA é uma ferramenta gratuita de apoio para criar uma barreira voluntária a sites relacionados a apostas no próprio aparelho. Não tem anúncios, assinatura, cadastro ou comercialização de dados. Não substitui atendimento médico ou psicológico.

## O que faz

- Aplica uma lista local de domínios sem depender de cadastro ou backend.
- Filtra consultas DNS convencionais UDP/53 capturadas pela VPN consentida do Android.
- Mantém configuração, PIN de confiança e diagnóstico operacional no aparelho.
- Não registra domínios consultados, URLs, conteúdo HTTPS, mensagens, credenciais ou histórico de navegação.
- Permite exportar o diagnóstico local por iniciativa da pessoa usuária.

## Requisitos para compilar

- Android Studio ou Android SDK Platform 36 e Build Tools 36.
- JDK 17 ou superior.
- Gradle Wrapper 9.9.3 e Android Gradle Plugin 9.0.1, declarados no projeto.
- Dependências obtidas dos repositórios oficiais Google Maven, Maven Central e Gradle Plugin Portal.
- SHA-256 do Wrapper fixado em `gradle/wrapper/gradle-wrapper.properties`; artefatos Gradle verificados por checksums em `gradle/verification-metadata.xml`.

No PowerShell, a partir da raiz do checkout:

```powershell
$env:ANDROID_HOME = 'C:\caminho\para\Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $PWD '.android-user'
$env:GRADLE_USER_HOME = Join-Path $PWD '.gradle-home'
```

Rode os testes JVM/Robolectric e gere o APK debug, em comandos separados para manter o uso de memória previsível:

```powershell
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:testDebugUnitTest
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleDebug
```

Para compilar a versão release local não assinada e os testes instrumentados:

```powershell
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleRelease
.\gradlew.bat --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleDebugAndroidTest
```

**Versão disponível:** 1.0.0 (`versionCode 6`). Baixe o [APK release assinado](https://github.com/gouveatech/liberta/releases/download/v1.0.0/Liberta-v1.0.0.apk), confira o [SHA256SUMS](https://github.com/gouveatech/liberta/releases/download/v1.0.0/SHA256SUMS) e veja a [página oficial](https://gouveatech.dev.br/liberta). O SHA-256 do APK é `6AC2750FBEE22804EF4FA39B8C25AFA4D132AE91B9D88BACC6B54860F1E48A6F`.

## Instalação e uso

Instalação por ADB é opcional e apenas para desenvolvimento/homologação. O uso normal não exige computador, depuração ou opções de desenvolvedor. A pessoa usuária instala por um canal Android e concede o diálogo oficial de VPN; a proteção só inicia após essa ação voluntária. Instruções detalhadas estão em [docs/INSTALACAO.md](docs/INSTALACAO.md).

## Limites conhecidos

Esta versão filtra nomes vistos em consultas DNS convencionais que passam pela VPN. DNS por TCP, DNS privado/DoT, DoH em navegadores/aplicativos, servidor DNS escolhido diretamente, proxy, outra VPN e acesso por endereço IP podem contornar o filtro. O aplicativo não intercepta HTTPS nem bloqueia o tráfego web geral. A lista pode estar desatualizada e conter falsos positivos; não classifica a situação jurídica de cada domínio.

Em aparelhos Android convencionais, o sistema e a pessoa proprietária ainda podem parar a VPN, limpar os dados ou desinstalar o aplicativo. PIN e espera de reflexão são barreiras internas à interface, não controles administrativos do Android. Lockdown (“Bloquear conexões sem VPN”) permanece desaconselhado porque este filtro não transporta todo o tráfego.

Leia a [matriz de limitações](docs/LIMITACOES.md), a [política de privacidade](docs/PRIVACIDADE.md) ou sua [versão em inglês](docs/PRIVACY_POLICY.md). A política também está publicada em https://gouveatech.dev.br/liberta/privacidade.

## Apoio

A tela Ajuda e recuperação aponta para a orientação oficial do [Ministério da Saúde sobre apostas e saúde](https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude) e oferece o discador para o [CVV 188](https://cvv.org.br/ligue-188-3/). Em urgência, procure UPA/pronto-socorro ou SAMU pelo 192. O LIBERTA não substitui tratamento nem serviço de emergência.

## Licença e distribuição

O código próprio está preparado sob a **PolyForm Noncommercial License 1.0.0**, em modelo source-available não comercial. A licença não é aprovada pela OSI como open source e não concede licença comercial a terceiros. O aviso de copyright está em [COPYRIGHT.md](COPYRIGHT.md). Bibliotecas e listas externas continuam sob suas próprias licenças, descritas em [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) e preservadas em [docs/licenses](docs/licenses/).

A versão pública está em https://github.com/gouveatech/liberta. Consulte [LICENSE](LICENSE), [COPYRIGHT.md](COPYRIGHT.md) e [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) para os avisos e termos de licenciamento.

Consulte [CHANGELOG.md](CHANGELOG.md), [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md) e [docs/DISTRIBUICAO.md](docs/DISTRIBUICAO.md).
