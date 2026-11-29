# Relatório de homologação — Missão 007

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`)
**Data de início:** 29/11/2026
**Commit de referência:** `23e6beb8eb8ce75081648d96d8dcb861dca0f17f`
**Estado:** em andamento; não publicar.

## Ambiente e integridade

- Raiz Git confirmada em `C:\xampp\htdocs\gouveatech\liberta`; `HEAD` corresponde ao commit de referência e a árvore estava limpa antes desta homologação.
- Samsung SM-A155M, Android 16 / API 36, conectado por ADB Wi-Fi com autorização existente.
- APK da Missão 006: 6.532.693 bytes, `versionCode 4`, `versionName 0.4.0-poc`, package `br.com.gouveatech.liberta`, SHA-256 `54d2a65bd205223e2f8f72fa38c691fb0f0c354e3ee34c17a020f395f1cf00ca`.
- Build Gradle de referência: `BUILD SUCCESSFUL`; JUnit: 42 aprovados, 0 falhas, 0 erros, 0 ignorados (tarefas já atualizadas no cache local).
- Instalação ADB do package LIBERTA: `Success`. O pacote legado `br.com.gouveatech.bloqueadorapostas.poc` permaneceu instalado e não foi alterado; portanto, foi instalação limpa do package novo, não de um aparelho sem versões anteriores.
- `Device Owner` ausente. No início do ensaio, Always-on estava sem app (`null`), Lockdown desligado (`0`), modo noturno ligado, escala de fonte `0.9` e TalkBack desativado. Tema, escala de fonte e Always-on foram alterados temporariamente e restaurados; Lockdown nunca foi ativado e TalkBack permaneceu desligado.
- O consentimento VPN oficial foi concedido pelo operador. A interface mostrou “Proteção ativa” e o serviço `FilterVpnService` ficou em foreground. Nos testes controlados, o túnel foi ativado e depois desconectado pelas Configurações do Android; ao restaurar, `tun0` não existia, o serviço não estava em foreground, `example.org` resolvia, Always-on estava sem app (`null`) e Lockdown estava desligado (`0`).
- O onboarding explica que o uso normal não precisa de computador, cabo ou ajuste técnico; ADB foi usado somente como instrumento de homologação.
- PIN temporário de teste configurado pelo operador diretamente na tela. O valor não foi lido, transmitido ou digitado pelo ADB.

## Matriz de testes

| Ensaio | Resultado observado | Estado |
|---|---|---|
| Referência Git, hooks e integridade | Commit de referência confirmado; hooks `commit-msg`, `pre-commit` e `pre-push` ativos; `core.hooksPath` não definido. | Aprovado |
| Build Gradle e JUnit | `BUILD SUCCESSFUL`; 42/42 testes aprovados. | Aprovado |
| Ícone/identidade e rótulo | `aapt` identifica o app como LIBERTA; tela real exibe escudo com cadeado aberto e assinatura. | Aprovado visualmente na tela do app; ícone do launcher ainda sem captura isolada |
| Instalação do package novo | Instalado com sucesso; package legado preservado. | Aprovado para instalação do package; aparelho não estava sem PoC anterior |
| Atualização para o APK final desta missão | `adb install -r` retornou `INSTALL_FAILED_UPDATE_INCOMPATIBLE` por divergência de assinatura entre o APK final e o package existente. A instalação e os dados existentes foram preservados; não houve desinstalação. | Bloqueado por chave de assinatura diferente; o APK final não foi instalado no Samsung |
| Splash | O fluxo chegou ao onboarding; captura específica da tela transitória de splash ainda pendente. | Pendente |
| Onboarding | Telas de boas-vindas, funcionamento, pessoa de confiança e autorização VPN foram exibidas e capturadas. | Aprovado para fluxo visual; o diálogo de consentimento do sistema foi aprovado, mas não capturado |
| Consentimento VPN | Operador aprovou o diálogo oficial do Android; app passou a exibir proteção ativa. | Aprovado |
| Estado real e notificação foreground | Estado ativo no painel, ícone de chave na barra e `FilterVpnService` em foreground. | Aprovado enquanto VPN ligada |
| Domínio de bloqueio `example.com` | Com `tun0` ativo, a consulta DNS do sistema não resolveu o domínio e o Chrome mostrou `DNS_PROBE_FINISHED_NXDOMAIN`. Captura `11_example_com_vpn_ativa.png`. | Aprovado no Samsung/Chrome neste ensaio |
| Domínio permitido `example.org` com VPN ligada | O teste inicial havia expirado no Chrome. Na repetição controlada às 10:13, `tun0` e o ícone de VPN estavam ativos, consulta DNS resolveu e o Chrome exibiu a página reservada. Captura `10_example_org_vpn_ativa.png`. | Parcial; sucesso na repetição, mas a falha anterior indica intermitência que precisa de ensaio prolongado |
| `https://example.org` com VPN desligada | Teste controlado abriu explicitamente a URL no Chrome; barra exibiu `example.org`, conteúdo reservado carregou e o Chrome ofereceu tradução. Captura `09_example_org_sem_vpn.png`, às 10:02:51; o túnel só foi observado mais tarde. | Aprovado para navegação permitida sem a VPN |
| Always-on / Lockdown | Antes do reinício, Always-on apontava para `br.com.gouveatech.liberta`, com `tun0` e `FilterVpnService` em foreground; Lockdown `0`. O comando de reinicialização foi enviado. Quando o ADB voltou, Always-on já estava `null`, Lockdown `0`, sem `tun0` e sem serviço em foreground. | Inconclusivo para retomada automática: não foi possível observar o estado entre a inicialização e a restauração da configuração normal |
| Wi-Fi ↔ dados móveis e perda de conexão | Ainda não executado nesta janela. | Pendente |
| Encerramento/reabertura do processo | `am force-stop` sem limpar dados: o PIN continuou configurado. Com uma solicitação de desativação de 24 h ativa, a solicitação reapareceu após reabrir o processo; o túnel parou por o Always-on estar desligado. Após reativar, a tela ainda mostrava aproximadamente 23 h 58 min restantes e o prazo original. | Aprovado para persistência entre processos; não equivale a reinicialização do aparelho |
| Reinicialização do aparelho e retomada | Reinicialização executada via ADB enquanto Always-on estava ativo. O ADB Wi-Fi ficou indisponível/offline após o boot. Na reconexão, `sys.boot_completed=1`; a VPN já estava desligada e Always-on `null`. O operador não confirmou se viu o ícone de VPN após o boot. | Reinicialização confirmada; retomada do serviço VPN após boot não comprovada |
| Modo escuro | Tema escuro capturado no painel, ajuda, privacidade e pessoa de confiança. | Aprovado visualmente; configuração original restaurada |
| Modo claro | Painel capturado com `cmd uimode night no`; cores e contraste permaneceram legíveis. Captura `15_painel_modo_claro.png`. | Aprovado visualmente; tema escuro restaurado |
| Ampliação de fonte | Painel capturado em escala 1.3; rótulos e botões se ajustaram e o conteúdo continuou rolável. Captura `16_painel_fonte_ampliada.png`. | Aprovado visualmente para painel; escala 0.9 restaurada |
| TalkBack | Estado inicial desativado; não foi ativado nesta sessão para evitar interferir no controle do aparelho durante a homologação. | Pendente |
| Navegação entre configurações, privacidade, ajuda e sobre | Telas reais abertas e capturadas; conteúdo rolável e links de recuperação visíveis. | Aprovado para navegação básica |
| Administração delegada e PIN | PIN temporário criado localmente. O PIN correto foi aceito antes e após a sequência de tentativas; o operador voltou sem alterar o PIN. Várias tentativas incorretas exibiram a mensagem de espera e recuperação pelas Configurações do Android. Após encerramento e reabertura do processo, o painel ainda indicava PIN configurado. O PIN nunca foi compartilhado nem digitado via ADB. | Parcial; duração exata da espera não medida e persistência após reinicialização completa pendente |
| Exceção imediata pelo PIN | Operador autorizou localmente e confirmou “Desativar proteção”; serviço parou, `tun0` desapareceu, tela voltou a “Proteção desativada” e `example.org` resolveu. Always-on `null`, Lockdown `0`. | Aprovado; recuperação normal restaurada |
| Solicitação e cancelamento da espera de 24 h | Prazo integral iniciou às 10:26 de 29/11/2026; tela exibiu previsão de 30/11/2026 10:26. Após reinício do processo, a solicitação e o prazo persistiram; o operador cancelou e o app confirmou que a proteção continuava ativa. | Aprovado para criar, persistir e cancelar a espera; o ciclo completo de 24 h não foi aguardado |
| Estabilidade prolongada e bateria | Ainda não iniciado; não há dados de consumo ou estabilidade a relatar. | Pendente |
| Device Owner / restrições permanentes | Nenhuma política foi provisionada. | Mantido fora do escopo |

### Investigação da conectividade

Durante o primeiro teste com a VPN ativa, `example.com` não resolveu no Chrome e `example.org` expirou; consultas DNS diretas também foram intermitentes. Depois, o operador relatou que outra navegação abriu um endereço longo diferente de `example.org`; esse relato não foi contado como teste do domínio permitido. O teste off-VPN foi repetido de forma controlada: às 10:02:51, o Chrome exibiu `example.org` e o conteúdo reservado. Em uma repetição posterior com `tun0` ativo, às 10:13, o domínio permitido também carregou; `example.com` foi recusado com `DNS_PROBE_FINISHED_NXDOMAIN`. O bloqueio e a navegação permitida funcionaram no ensaio controlado, mas o timeout anterior do domínio permitido mantém uma ocorrência intermitente em aberto. A causa (encaminhamento DNS, seleção da rede upstream ou interação Android/browser) ainda requer estabilidade prolongada. Uma tentativa anterior contra um IP fixo não foi considerada conclusiva porque a correspondência desse IP com a resposta DNS atual não foi confirmada. A consulta à configuração de DNS privado do Android não retornou modo explícito; por isso, o estado efetivo não foi inferido. O DNS seguro do Chrome não foi alterado durante esta etapa. Nenhum site de aposta foi visitado.

A proteção foi mantida desconectada depois desse diagnóstico para preservar a conectividade normal enquanto a falha é investigada. Reativação e novos testes só devem ocorrer com o operador ciente de que o acesso permitido pode voltar a falhar. Não habilitar Lockdown.

### Limitações documentadas da plataforma

- A implementação atual cria uma VPN local com rotas somente para os endereços DNS virtuais (`/32` IPv4 e `/128` IPv6); ela não adiciona rota padrão para todo o tráfego. A filtragem é de consultas DNS que chegam ao serviço, não de conteúdo HTTP/HTTPS. Acesso direto por IP não é filtrado por nome.
- O caminho implementado trata DNS sobre UDP/53. Não há parser/encaminhador TCP/53, DoT nem DoH; esses caminhos não podem ser declarados cobertos. Com DoH/DoT ativo, uma aplicação pode resolver nomes fora deste filtro. Nenhuma tentativa de evasão em plataforma de apostas foi feita.
- No Android, Always-on está disponível a partir da API 24. O sistema inicia e controla o ciclo de vida após reinicialização; Lockdown é uma opção separada que pode bloquear a rede quando o provedor VPN falha. Nesta homologação, Always-on foi ligado com consentimento para um ensaio de reinicialização; Lockdown permaneceu desligado. Como o ADB não voltou até a configuração já estar restaurada, a retomada automática não foi confirmada. O aplicativo precisa continuar informando seu estado, pois o usuário também pode desconectar a VPN nas Configurações. [Guia oficial de VPN do Android](https://developer.android.com/develop/connectivity/vpn) e [referência de `VpnService`](https://developer.android.com/reference/android/net/VpnService).
- `DevicePolicyManager.setPackagesSuspended()` e `setUninstallBlocked()` são políticas de dispositivo/perfil gerenciado, não controles disponíveis a um app comum instalado voluntariamente. Device Owner/Profile Owner não foram provisionados no aparelho pessoal. [Referência oficial de `DevicePolicyManager`](https://developer.android.com/reference/android/app/admin/DevicePolicyManager).
- O encaminhamento de DNS usa socket protegido e vinculado à rede upstream escolhida. A API oficial descreve `protect()` como forma de manter o socket fora do túnel e `setUnderlyingNetworks()` para informar as redes subjacentes. Isso não explica por si só a falha reproduzida; a causa permanece em investigação. [Referência oficial de `VpnService`](https://developer.android.com/reference/android/net/VpnService).

## Capturas locais

As capturas reais do Samsung estão em `docs/homologacao/screenshots/`. Elas mostram as telas do app e uma navegação controlada para o domínio reservado `example.org`; não incluem nomes, contatos, PIN ou histórico de navegação. A captura de notificação em painel expansível, TalkBack e launcher isolado ainda está pendente.

## Ensaios prolongados e restauração

O contador de desativação de 24 horas foi iniciado, persistiu após encerramento do processo e foi cancelado; o prazo completo não foi aguardado. O ensaio contínuo de estabilidade/bateria de 8 horas não foi iniciado. Ao iniciá-lo, registrar somente estado agregado: horário, nível de bateria, condição de carga, conectividade, estado do serviço e ocorrências técnicas sem domínios consultados.

Ao encerrar a etapa física: tema escuro restaurado, escala de fonte `0.9`, TalkBack mantido desligado, VPN desconectada, `tun0` ausente, serviço fora de foreground, Always-on `null`, Lockdown `0`; `sys.boot_completed=1` e `example.org` respondeu a um ping pela rede normal após a reconexão ADB. A retomada da VPN no intervalo logo após o boot não foi observada. Nenhuma política Device Owner/Profile Owner foi aplicada.

## Build final e auditoria

O ambiente disponível foi JDK 25, Gradle 9.1.0 e Android SDK local em `C:\xampp\htdocs\gouveatech\qr-studio-android\.android-sdk` (platform/build-tools 36). Como não há `local.properties` e `ANDROID_HOME` não estava definido, o SDK foi passado somente como variável de ambiente aos processos Gradle; nenhum arquivo de configuração do projeto foi criado ou alterado.

- `:app:testDebugUnitTest --rerun-tasks --console=plain`: `BUILD SUCCESSFUL`; 42 testes, 0 falhas, 0 erros, 0 ignorados, agregados dos 9 XMLs de resultado.
- `:app:assembleDebug --console=plain`: `BUILD SUCCESSFUL`.
- Avisos não fatais: ferramentas do SDK reportaram incompatibilidade entre versões de SDK XML (ferramenta entende até v3 e encontrou v4); testes reportaram chamadas Java `Unsafe`/acesso nativo restrito de dependências Robolectric/Conscrypt em JDK 25.
- APK local: `app/build/outputs/apk/debug/app-debug.apk`, 6.318.853 bytes, `br.com.gouveatech.liberta`, versionCode `4`, versionName `0.4.0-poc`.
- SHA-256 do APK: `CB48B289A225C8CAFDC6BB4428962949044ABE3642D49E7ED4EF8F1EE6A4CA8C`. Assinatura debug válida via APK Signature Scheme v2; certificado SHA-256 `151D6D14EA84C2935242A452F20EAC13BB65EA91820A4262CE03C5951ED34C70`.
- `adb install -r` não atualizou o Samsung porque o APK final e o package instalado têm assinaturas diferentes (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). O package existente e seus dados foram preservados; não foi feito uninstall nem reset. Portanto, os ensaios físicos anteriores correspondem à instalação já presente, não a este APK final reconstruído.
- GouveaTech Code Audit `scan --changed`: 0 achados; 1 arquivo textual analisado e 28 PNGs ignorados como binários. `git-guard status`: hooks `commit-msg`, `pre-commit` e `pre-push` ativos; `core.hooksPath` não definido.
- `git-meta --range origin/main..HEAD` não pôde rodar porque o repositório local não tem remote nem branch `origin/main`. O HEAD de referência e a identidade local configurada foram conferidos; após o commit local, a autoria será validada pela faixa `HEAD^..HEAD`.

O APK debug permanece somente local. Não publicar repositório nem APK nesta missão.
