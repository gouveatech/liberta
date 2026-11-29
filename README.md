# LIBERTA — aplicativo Android

**Sua vida vale mais.** Uma iniciativa social da GouveaTech. Campanha: **Sua vida vale mais que qualquer aposta.**

Projeto independente da GouveaTech. Kotlin nativo, sem cadastro e sem backend. A configuração e o uso normal não exigem ADB, depuração USB ou depuração Wi-Fi. O app pede consentimento do Android para criar uma VPN local e filtra consultas DNS convencionais IPv4/UDP e IPv6/UDP enviadas aos endereços DNS sintéticos da VPN. Não registra consultas, não lê HTTPS, não coleta credenciais e não bloqueia chamadas ou funções essenciais.

## Ambiente de compilação

- Android Studio com Android SDK Platform 36 e Android Build Tools 36.
- JDK 17 ou superior; o código da aplicação é compilado para bytecode Java 17.
- Gradle Wrapper 9.1.0 incluído no projeto; Android Gradle Plugin 9.0.1.
- Dependências de build em Google Maven, Maven Central e Gradle Plugin Portal (`androidx.core:core-ktx`, `androidx.appcompat`, `com.google.android.material`, `androidx.core:core-splashscreen`; JUnit 4.13.2, AndroidX Test e Robolectric 4.14.1 com ASM 9.9 para testes). A execução requer internet na primeira resolução de dependências.

No PowerShell, configure o SDK instalado e, se quiser manter o cache Gradle dentro deste checkout, use uma pasta local ignorada pelo Git:

```powershell
$env:ANDROID_HOME = 'C:\caminho\para\Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $PWD '.android-user'
$env:GRADLE_USER_HOME = Join-Path $PWD '.gradle-home'
```

`ANDROID_USER_HOME` é obrigatório e deve apontar sempre para a mesma pasta local nos builds debug que precisam atualizar esta instalação privada de homologação. Sem essa variável, o Android/Gradle usa o perfil padrão do usuário e pode assinar o APK com outro certificado; o Android então recusa a atualização com `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. A pasta `.android-user/` é ignorada pelo Git; preserve a chave local e não a compartilhe nem publique. Se a pasta ou a chave forem removidas, uma chave debug nova será criada e não atualizará a instalação assinada pela chave anterior.

Execute os testes JUnit e gere o APK convencionalmente:

```powershell
.\gradlew.bat --no-daemon '-Pkotlin.compiler.execution.strategy=in-process' :app:testDebugUnitTest :app:assembleDebug
```

O resultado fica em `app/build/outputs/apk/debug/app-debug.apk`. O Wrapper baixa Gradle 9.1.0 e valida o SHA-256 declarado em `gradle/wrapper/gradle-wrapper.properties`. O primeiro build também obtém o Android Gradle Plugin e JUnit dos repositórios configurados.

## Instalação de homologação

Os comandos ADB abaixo são opcionais e destinados apenas a homologação por desenvolvedores. A instalação de usuários deve ocorrer por um canal normal de distribuição do Android.

Com depuração USB ou ADB Wi-Fi autorizada e o SDK configurado:

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r "app\build\outputs\apk\debug\app-debug.apk"
```

Abra o aplicativo, siga o assistente inicial e toque em **Autorizar e ativar proteção** (ou **Ativar proteção** no painel). O Android exibirá o diálogo oficial de consentimento VPN. O app não ativa Always-on, lockdown nem Device Owner por conta própria.

A identidade visual, paleta, ícone e fluxos estão documentados em [docs/IDENTIDADE_VISUAL.md](docs/IDENTIDADE_VISUAL.md), e a entrega da Missão 006 está registrada em [docs/RELATORIO_MISSAO_006.md](docs/RELATORIO_MISSAO_006.md).

## Lista e proteção

A versão do app é `0.4.0-poc` (`versionCode 4`). A versão local da base é `2026112701`. Inclui um snapshot licenciado de 9.703 domínios relacionados a apostas, cassino e jogos de azar, uma regra histórica de sufixo `bet.br` e `example.com` como domínio reservado de teste. O app confere hash, formato e contagem na inicialização. Fonte, licença, classificação jurídica e atualização estão em [docs/BASE_DOMINIOS.md](docs/BASE_DOMINIOS.md).

O motor normaliza maiúsculas/minúsculas, ponto final de DNS e IDN para ASCII; compara domínio exato e subdomínios por limite de rótulo; rejeita entradas que não sejam nomes DNS; e aceita uma lista de exceções com precedência explícita. A lista atual de exceções vem vazia. Não há sincronização: atualizações são incorporadas a um APK com versão maior e assinatura compatível. A chave de produção ainda não foi criada.

## Limites da PoC

- Só intercepta consultas UDP/53 IPv4 e IPv6 enviadas aos DNS sintéticos da VPN. DNS por TCP, DoH, DNS privado/DoT, outro servidor DNS configurado diretamente, proxy, outra VPN e acesso direto por IP podem contornar o filtro. Não encaminha todo o tráfego nem intercepta HTTPS.
- Consultas não bloqueadas seguem por DNS convencional para os servidores divulgados pela rede ativa. O resolvedor pode ver os nomes e o IP de origem da conexão.
- A lista de terceiros é global e pode estar desatualizada, conter falsos positivos ou não cobrir um site. Ela não classifica juridicamente domínios.
- No Android convencional, o app não suspende outros apps, não impede instalação/desinstalação e pode ser desligado pelo usuário. DPC/Device Owner não foi provisionado.
- Always-on pode reiniciar uma VPN após reinicialização, mas deve ser ativado voluntariamente nas Configurações. Não ative “Bloquear conexões sem VPN”: esta PoC não encaminha todo o tráfego e o lockdown pode interromper a conexão normal. O reinício após reboot não foi validado nesta versão.

## Administração delegada local — Missão 004

- A ativação continua voluntária e exige o consentimento VPN oficial do Android. Sem PIN, o app pede confirmação antes de parar a VPN.
- A pessoa de confiança pode escolher um PIN numérico de 8 a 12 dígitos. O app guarda apenas hash PBKDF2 salgado (210.000 iterações, chave derivada de 256 bits), não armazena o PIN em texto nem transmite dados. API 26+ usa PBKDF2-HMAC-SHA-256; API 24–25 usa PBKDF2-HMAC-SHA-1 para manter compatibilidade. Erros sucessivos recebem espera progressiva dentro do app.
- Com PIN configurado, a pessoa usuária pode iniciar uma espera de reflexão de 24 horas, mantida localmente e cancelável. Ao fim, uma confirmação permite desativar. A pessoa de confiança pode autorizar uma exceção imediata com o PIN.
- O PIN e o cronômetro são apenas barreiras da interface. Alterar o relógio, limpar dados, forçar parada, parar a VPN nas Configurações ou desinstalar pode contorná-los. Não são controles do sistema nem protegem o APK de remoção.
- A tela oferece instruções para VPN sempre ativa e um caminho de recuperação pelas Configurações de VPN do Android. Lockdown permanece desaconselhado para esta PoC, que não carrega o tráfego geral.
- Device Owner e Profile Owner são capacidades Android Enterprise separadas. `DevicePolicyManager` permite a um controlador devidamente provisionado configurar VPN sempre ativa, suspender pacotes e restringir desinstalação dentro de seu escopo. Um app comum e um PIN local não recebem essas permissões. O projeto não declara um `DeviceAdminReceiver`, não pede ownership e não provisiona o Samsung pessoal.
- Provisionamento totalmente gerenciado é apropriado para aparelho dedicado/gerenciado; a documentação de enrollment prevê preparar/resetar o dispositivo. Perfil de trabalho limita a política ao perfil, salvo capacidades específicas de aparelho organizacional. Nenhuma política permanente foi aplicada nesta PoC.

Não aposte, cadastre-se nem faça transações ao validar. Para conferir um bloqueio de domínio real use somente uma consulta DNS, nunca abra o site. Para o teste do navegador, use `example.com` (bloqueio reservado) e `example.org` (navegação permitida). Secure DNS/DoH pode precisar ser desligado temporariamente; restaure a preferência original após o teste.

## Resultados e reporte

Os testes automatizados são executados pelo comando Gradle acima. A matriz de versões Android, fontes e licenças, resultados físicos, limitações, Always-on, DPC, bateria, recuperação e o diagnóstico de integridade do histórico ficam em [docs/RELATORIO_TECNICO.md](docs/RELATORIO_TECNICO.md).

O APK debug é apenas para homologação privada. Não publicar ou distribuir. Uma versão de lançamento exige uma chave exclusiva de produção gerida pela GouveaTech, separada da chave debug e armazenada fora do Git, além da avaliação das políticas da Google Play ou do canal escolhido. O diagnóstico e os resultados da Missão 008 estão em [docs/RELATORIO_MISSAO_008.md](docs/RELATORIO_MISSAO_008.md).
