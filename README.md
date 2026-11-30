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
- Gradle Wrapper 9.1.0 e Android Gradle Plugin 9.0.1, declarados no projeto.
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

O candidato desta missão identifica-se como `0.5.0-rc.1` (`versionCode 5`). O debug APK está em `app/build/outputs/apk/debug/app-debug.apk`. Sem uma chave de release configurada, o APK release é **não assinado e não pode ser instalado como versão de distribuição**. Veja [assinatura e proteção da chave](docs/ASSINATURA_RELEASE.md).

## Instalação e uso

Instalação por ADB é opcional e apenas para desenvolvimento/homologação. O uso normal não exige computador, depuração ou opções de desenvolvedor. A pessoa usuária instala por um canal Android e concede o diálogo oficial de VPN; a proteção só inicia após essa ação voluntária. Instruções detalhadas estão em [docs/INSTALACAO.md](docs/INSTALACAO.md).

## Limites conhecidos

Esta versão filtra nomes vistos em consultas DNS convencionais que passam pela VPN. DNS por TCP, DNS privado/DoT, DoH em navegadores/aplicativos, servidor DNS escolhido diretamente, proxy, outra VPN e acesso por endereço IP podem contornar o filtro. O aplicativo não intercepta HTTPS nem bloqueia o tráfego web geral. A lista pode estar desatualizada e conter falsos positivos; não classifica a situação jurídica de cada domínio.

Em aparelhos Android convencionais, o sistema e a pessoa proprietária ainda podem parar a VPN, limpar os dados ou desinstalar o aplicativo. PIN e espera de reflexão são barreiras internas à interface, não controles administrativos do Android. Lockdown (“Bloquear conexões sem VPN”) permanece desaconselhado porque este filtro não transporta todo o tráfego.

Leia a [matriz de limitações](docs/LIMITACOES.md), a [minuta de privacidade](docs/PRIVACIDADE_MINUTA.md) e o [relatório da Missão 012](docs/RELATORIO_MISSAO_012.md). O projeto continua candidato local; documentação, chave, política pública, revisão de loja e homologação física ainda exigem decisões e evidências próprias.

## Apoio

A tela Ajuda e recuperação aponta para a orientação oficial do [Ministério da Saúde sobre apostas e saúde](https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude) e oferece o discador para o [CVV 188](https://cvv.org.br/ligue-188-3/). Em urgência, procure UPA/pronto-socorro ou SAMU pelo 192. O LIBERTA não substitui tratamento nem serviço de emergência.

## Licença e distribuição

O código próprio está preparado sob a **PolyForm Noncommercial License 1.0.0**, em modelo source-available não comercial. A licença não é aprovada pela OSI como open source e não concede licença comercial a terceiros. O aviso de copyright está em [COPYRIGHT.md](COPYRIGHT.md). Bibliotecas e listas externas continuam sob suas próprias licenças, descritas em [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) e preservadas em [docs/licenses](docs/licenses/).

A minuta MIT foi rejeitada pelo proprietário e não se aplica ao projeto; veja [registro da decisão](docs/LICENCA_MIT_MINUTA.md). A política de privacidade está em minuta para aprovação em português e inglês; os e-mails e a URL previstos ainda não foram confirmados como operacionais. Não há publicação do repositório, release ou APK nesta etapa.

Consulte [CHANGELOG.md](CHANGELOG.md), [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md) e [docs/DISTRIBUICAO.md](docs/DISTRIBUICAO.md).
