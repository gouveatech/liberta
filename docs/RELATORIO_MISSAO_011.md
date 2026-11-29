# Relatório técnico — Missão 011

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`)<br>
**Versão:** `0.4.0-poc` / `versionCode 4`<br>
**Data:** 29/11/2026<br>
**Base:** commit `5361cd64bbe76c7e324e92b013280a6d82755380`<br>
**Execução:** ambiente Windows local, sem acesso ao Samsung pessoal e sem publicação.

## 1. Resultado

Foram implementados diagnóstico operacional local, isolamento e recuperação de sessões VPN, encaminhamento DNS com concorrência limitada, detecção de DNS privado estrito, correções no PIN/prazo de reflexão e ajustes à lista de domínios de teste. A suíte final tem **63 testes aprovados, 0 falhas**; `:app:assembleDebug` foi concluído.

Os AVDs exclusivos do LIBERTA (Android 15/API 35 e Android 16/API 36) passaram pelo smoke com o APK final. No próprio APK final, três ciclos adicionais de Always-on após reboot passaram: dois no API 36 e um no API 35. O primeiro ciclo do API 36 exigiu reiniciar o mesmo AVD com seus dados preservados após o processo do emulador sair do ADB.

O projeto **continua sem condições de publicação pública**. Os itens REL-01/02, limitações de protocolos, testes prolongados e homologação física permanecem pendentes. Nenhuma ação foi executada no Samsung.

## 2. Alterações

- **Diagnóstico local:** anel limitado a 200 eventos, retenção de 14 dias e máximo de 64 KiB. Registra horário civil e monotônico, UUID da sessão, tipo de evento, classe de erro sanitizada, transporte e contadores agregados de DNS/fila. Não recebe nem armazena nomes consultados, URLs, endereços IP ou conteúdo dos pacotes. A tela Configurações oferece exportação manual pelo seletor de documentos do Android; não há envio automático.
- **Sessões VPN:** cada ativação possui token, descritor, callback, threads, sockets DNS, fila e métricas próprios. Callbacks e tarefas antigas verificam a propriedade da sessão antes de agir. A finalização assíncrona de uma parada também usa ticket, impedindo que uma parada antiga remova a notificação de uma nova ativação.
- **Falhas:** tentativas recuperáveis usam espera progressiva de 1, 2, 5, 15 e 60 segundos, com limite de cinco novas tentativas. A interface e a notificação distinguem inicialização, operação degradada e falha. Revogação do consentimento e parada voluntária encerram a proteção sem repetir a ativação.
- **DNS:** quatro workers, fila de até 32 itens, até oito retransmissões agrupadas por consulta e rejeição local quando a fila satura ou espera mais de 500 ms. Respostas para domínios bloqueados seguem pelo caminho local, sem aguardar upstream. A saúde de cada servidor DNS durante a sessão reduz temporariamente a prioridade de servidores sem resposta. Respostas malformadas recebem FORMERR e respostas cujo CNAME aponta para domínio bloqueado recebem NXDOMAIN.
- **Rede:** quando não existe upstream selecionável, a VPN informa ao Android rede subjacente não especificada (`null`). A seleção considera redes físicas elegíveis e validação; a seleção do upstream em aparelhos com várias redes ainda requer validação específica.
- **DNS privado:** `LinkProperties.privateDnsServerName` ativo torna o estado visual “Proteção limitada”, atualiza a notificação e cria evento local. O app não altera configurações do Android.
- **Administração delegada:** prazo e bloqueio de tentativas usam tempo monotônico e contador de boot quando disponível. Após reinicialização, o prazo é reiniciado conservadoramente. Um pedido já amadurecido expira após uma janela adicional limitada de 24 horas. A recuperação local permanece disponível.
- **Domínios de teste:** `example.com` deixou de ser bloqueado no binário. A compilação debug inclui apenas o canário reservado `blocked.example`; os atalhos de teste usam esse domínio e `developer.android.com`. A geração de `BuildConfig` foi habilitada para separar o canário debug da lista de produção.
- **Homologação repetível:** `tools/mission011-avd.ps1` valida o nome/API do AVD antes de operar, instala com `adb install -r` sem apagar dados, verifica túnel, DNS, HTTP permitido, perda/retomada de Wi-Fi, DNS privado, Always-on e diagnóstico. No reboot, relança a mesma imagem com os dados preservados se o processo do emulador sair do ADB.

## 3. Matriz dos achados da auditoria independente

| ID | Resultado da Missão 011 | Situação remanescente |
|---|---|---|
| LIB-01 | Encaminhamento concorrente limitado, deduplicação, fila limitada e resposta local imediata; testes unitários. | Rajada real de 200 consultas com upstream deliberadamente lento (E3) não executada. |
| LIB-02 | Token/objeto por sessão e descarte de callbacks obsoletos; teste de propriedade de sessão. | Corrida start-stop-start não foi reproduzida por UI no AVD. |
| LIB-03 | Retentativa limitada, estado de falha/degradação e notificação. | Não houve injeção instrumentada de falha recuperável/fatal no serviço; comportamento do canal de notificação precisa de teste em dispositivo. |
| LIB-04 | Rede subjacente fica não especificada quando não há upstream selecionável. | E2 (iniciar sem rede e medir capacidades do TUN) não executado. |
| LIB-05 | Seleção de upstream ordena candidatos por estado validado e transporte. | Não usa `addDisallowedApplication`/`registerDefaultNetworkCallback`; fallback entre várias redes não foi medido em E5. |
| LIB-06 | Estado de saúde por servidor com cooldown e teste de reordenação. | Servidor real silencioso/IPv6 inacessível não foi injetado no AVD. |
| LIB-07 | Pacotes malformados recebem FORMERR. | TCP/53 e TCP/853 continuam fora do motor; DoT, DoH, DNS fixo e outros protocolos não são filtrados. |
| LIB-08 | Descritor e sockets são fechados; threads de setup/callback recebem cancelamento. | A hipótese de `read()` bloqueado não interrompível não foi resolvida por poll/wakeup nem testada em E6. |
| LIB-09 | Diagnóstico local limitado e exportação voluntária implementados; o AVD confirmou a ausência de domínios/URLs no arquivo. | O fluxo do seletor SAF para exportar um arquivo não foi exercitado manualmente. |
| LIB-10 | Ticket de parada e validação de sessão impedem uma finalização obsoleta; teste unitário dedicado. | A corrida não foi injetada em teste instrumentado do serviço. |
| LIB-11 | Notificação contínua e atualização de estado implementadas. | `POST_NOTIFICATIONS` e justificativa do FGS para Play permanecem sem revisão de distribuição. |
| SEC-01 | Os textos preservam a limitação de que o sistema pode desligar/remover o app. | PIN e espera continuam sendo barreiras internas ao app, não restrições do Android. |
| SEC-02 | Tempo monotônico/boot count para prazo e tentativas; testes cobrem mudança civil, reinicialização e lockout conservador. | Requer dispositivo real para confirmar comportamento OEM. |
| SEC-03 | Pedido amadurecido tem validade adicional limitada a 24 horas; testes cobrem expiração. | Nenhum ciclo real de 24 horas foi aguardado. |
| SEC-04 | DNS privado estrito detectado e comunicado nos dois AVDs. | DoH, DoT, DNS fixo, IP direto, proxy e outra VPN continuam como evasões; janela anterior ao túnel permanece. |
| SEC-05 | Sublabels com `_` são normalizadas sem falha aberta; teste adicionado. | — |
| SEC-06 | Respostas CNAME são verificadas contra a lista; testes de resposta permitida/bloqueada. | Não se trata de inspeção de HTTPS; somente conteúdo DNS convencional recebido. |
| SEC-07 | `allowBackup="false"` preservado. | `dataExtractionRules` não foi acrescentado; hipótese de transferência entre dispositivos não foi reproduzida. |
| SEC-08 | `example.com` permitido; canário `blocked.example` existe apenas em debug. | A compilação release ainda não existe. |
| SEC-09 | Nenhuma dependência foi adicionada nesta missão. | Verificação de checksums/assinaturas do Gradle, validação independente do wrapper e revisão de versões não executadas. |
| REL-01 | APK debug local produzido e verificável. | Sem build type de release, chave de produção, R8 ou assinatura de release. |
| REL-02 | Pendências registradas abaixo. | Licença/titularidade do código próprio, política de privacidade pública, avisos de terceiros e canais de apoio ainda precisam de decisão/preparação. |
| INF-01/02 | Manifesto/permissões mínimos e armazenamento de PIN com derivação segura foram preservados. | Não substitui auditoria independente. |
| INF-03 | 63 testes JVM/Robolectric e smoke AVD adicionados. | Não há suite Android `connectedAndroidTest` que injete falhas diretamente no `FilterVpnService`. |

## 4. Build e artefato

**Build/testes executados:**

```powershell
.\gradlew.bat --no-daemon '-Pkotlin.compiler.execution.strategy=in-process' --rerun-tasks :app:testDebugUnitTest :app:assembleDebug
```

- Gradle 9.1.0, JDK 25, Android SDK/build-tools 36.0.0, `compileSdk 36`, `minSdk 24`, `targetSdk 36`.
- Resultado: `BUILD SUCCESSFUL`; **63 testes, 0 falhas, 0 erros, 0 ignorados**.
- APK: `app/build/outputs/apk/debug/app-debug.apk` (6.369.737 bytes; artefato local ignorado pelo Git).
- SHA-256 APK: `2B5AB88BE32C03499F2559C99F9AE356D6BE76A5ABA889AD4672DB2FCB6107C4`.
- `apksigner verify --print-certs`: assinatura debug válida; certificado `Android Debug`, SHA-256 `ca9fb8a5eee795148ef094d67eb51584472b7363ee0b5b08ce9dbc5f33b488c4`. Esta não é chave de distribuição.
- Identidade conferida pelo `aapt`: pacote `br.com.gouveatech.liberta`, versão `0.4.0-poc`, código 4.

O SDK foi usado somente como fonte local. A execução exibiu aviso de divergência entre versões do formato SDK XML (ferramenta entende até v3; instalação contém v4) e avisos da JVM/Robolectric; não impediram build ou testes.

## 5. Homologação em AVD

AVDs isolados: `liberta_api35` (Android 15/API 35, `emulator-5580`) e `liberta_api36` (Android 16/API 36, `emulator-5582`), imagens x86_64 `google_apis`. Os diretórios e preferências ficaram dentro de `.avd-home/`, `.android-user/` e `.android-emulator/`; nenhum AVD do QR Studio foi utilizado ou alterado.

### Smoke final do APK entregue (sem reboot)

| API | Canário bloqueado | Domínio permitido | Troca de rede | DNS privado estrito | Privacidade do diagnóstico |
|---|---|---|---|---|---|
| 35 | `blocked.example` bloqueado em 79 ms (repetição: 70 ms) | `developer.android.com` resolveu; HTTP retornou `301` | Wi-Fi desligado/ligado, eventos e DNS recuperado | estado degradado e aviso confirmados | sem domínio/URL no arquivo |
| 36 | `blocked.example` bloqueado em 128 ms (repetição: 78 ms) | `developer.android.com` resolveu; HTTP retornou `301` | Wi-Fi desligado/ligado, eventos e DNS recuperado | estado degradado e aviso confirmados | sem domínio/URL no arquivo |

O teste de HTTP foi feito com `toybox nc` para a porta 80; **não comprova navegação HTTPS no Chrome**. A resposta ICMP do `ping` não é requisito: a comprovação permitida foi resolução e resposta HTTP 301. Não foram acessados sites reais de apostas.

### Always-on após reboot/cold start

No APK final, o tempo foi medido desde o pedido de reboot até a presença de `tun0`; inclui o boot do Android, não apenas o tempo até `sys.boot_completed`. Depois de cada ciclo, o roteiro repetiu o teste de bloqueio e DNS/HTTP permitido:

- **API 36, ciclo 1:** `tun0` retomado em 284 s. O guest saiu do ADB; o roteiro iniciou novamente o mesmo AVD com dados preservados. Esse ciclo comprova retomada a partir do estado persistido, mas não um reboot guest contínuo.
- **API 36, ciclo 2:** `tun0` retomado em 129 s; o guest permaneceu no mesmo processo do emulador.
- **API 35, ciclo 1:** `tun0` retomado em 92 s; o guest permaneceu no mesmo processo do emulador.

Assim, três ciclos do APK final passaram, mas a meta de 20/20 não foi executada. A recuperação do API 36 após saída do processo AVD foi observada uma vez; os outros dois ciclos mantiveram o processo. Os estados de DNS privado, Always-on e Lockdown foram restaurados a `null`, Wi-Fi/Modo avião ao estado original, a proteção foi encerrada pela interface do app e ambos os AVDs foram desligados.

Durante a preparação, os AVDs apresentaram diálogo transitório de `System UI isn't responding` (API 36) e `Bluetooth keeps stopping` (API 35). O roteiro tratou somente os diálogos conhecidos do emulador. Esses avisos são instabilidade do ambiente virtual e não foram atribuídos ao LIBERTA.

## 6. Testes não executados e limites

- E2, E3 (200 consultas com upstream artificialmente lento), E4, E5, E6, E7 e E11 completos.
- Reboots 20/20; foram concluídos três ciclos do APK final (API 36: dois, API 35: um), descritos acima.
- TCP/53, DoT/853, DoH, DNS fixo em IP público, acesso direto por IP, outra VPN e Lockdown.
- Navegação HTTPS/browser de ponta a ponta, Chrome com DNS seguro, testes de portal cativo e rede celular real.
- Samsung/One UI, TalkBack com áudio, fontes ampliadas, handover Wi-Fi/4G real e recuperação OEM.
- Consumo de bateria e estabilidade por 8 horas; ciclo real de desativação de 24 horas.
- Injeção de falha no serviço e execução de fluxo PIN/pessoa de confiança no AVD.
- Exportação SAF do diagnóstico, produção de APK release e lint release.

O filtro atua sobre DNS convencional capturado pela VPN. Não intercepta HTTPS e não cobre DNS criptografado, TCP/53, IP direto, proxy ou outra VPN. A lista pode conter falsos positivos e não é classificação jurídica. A ativação é voluntária; o sistema ainda permite desligar, forçar parada, limpar dados ou desinstalar o app.

## 7. Pendências antes de qualquer publicação

1. Definir licença e titularidade do código próprio conforme decisão GouveaTech; não foi escolhida licença nesta missão.
2. Criar chave exclusiva de produção e procedimento protegido de backup/recuperação; manter segredos fora do Git.
3. Preparar build release reproduzível, assinatura, R8, avisos de bibliotecas e validação de integridade de dependências/wrapper.
4. Publicar política de privacidade em URL e fechar declarações/políticas do `VpnService`/FGS da Google Play.
5. Definir canais de apoio atualizados e verificados para pessoas usuárias.
6. Executar E2–E11 relevantes, ensaio de reboot repetido, 8 horas, bateria, 24 horas e homologação física final com autorização futura específica.
7. Repetir auditoria independente de segurança no candidato de release e obter decisão expressa de publicação.

## 8. Integridade do relatório anterior e ambiente

`docs/AUDITORIA_MISSAO_010.md` foi lido integralmente e não foi alterado. SHA-256 conferido antes da consolidação: `9E2E703CF2B53AD78E7DEBC2E6ECD21182C631E139112AC7B8E7AD98103692D3`.

Identidade efetiva: `LAB-ADAG\User`. Proprietário NTFS conferido para raiz do repositório, `docs/`, `tools/`, `app/build/`, `.avd-home/`, `.android-user/` e `.android-emulator/`: `LAB-ADAG\User`. Não houve alterações de ACL, proprietário, configuração Git, histórico de outros projetos ou dados de aparelho físico.

Comando para repetir o smoke em um AVD já iniciado:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools\mission011-avd.ps1 -Serial emulator-5580 -RebootCycles 1
powershell -NoProfile -ExecutionPolicy Bypass -File tools\mission011-avd.ps1 -Serial emulator-5582 -RebootCycles 1
```

O script só aceita serial `emulator-*` cujo `ro.boot.qemu.avd_name` seja `liberta_api35` ou `liberta_api36`. Para criar/iniciar os AVDs, use o SDK existente em `C:\xampp\htdocs\gouveatech\qr-studio-android\.android-sdk` e mantenha `ANDROID_AVD_HOME`, `ANDROID_USER_HOME` e `ANDROID_EMULATOR_HOME` apontados para as pastas locais do LIBERTA.

Inicialização dos AVDs já criados, com suas portas reservadas:

```powershell
$sdk = 'C:\xampp\htdocs\gouveatech\qr-studio-android\.android-sdk'
$env:ANDROID_HOME = $sdk
$env:ANDROID_USER_HOME = (Join-Path (Get-Location) '.android-user')
$env:ANDROID_AVD_HOME = (Join-Path (Get-Location) '.avd-home')
$env:ANDROID_EMULATOR_HOME = (Join-Path (Get-Location) '.android-emulator')
$emulator = Join-Path $sdk 'emulator\emulator.exe'
Start-Process -FilePath $emulator -ArgumentList @('-avd', 'liberta_api35', '-port', '5580', '-no-window') -WindowStyle Hidden
Start-Process -FilePath $emulator -ArgumentList @('-avd', 'liberta_api36', '-port', '5582', '-no-window') -WindowStyle Hidden
```

## 9. Code Audit e autoria

Na verificação pré-commit, GouveaTech Code Audit 1.1.0 examinou 32 arquivos alterados: 0 achados CRITICAL/HIGH/MEDIUM/LOW e 1 INFO por BOM UTF-8 em `tools/mission011-avd.ps1`. A varredura integral final examinou 110 arquivos (39 binários ignorados) e encontrou o mesmo único achado INFO, sem achados CRITICAL/HIGH/MEDIUM/LOW. O BOM é intencional para que Windows PowerShell 5 leia os textos UTF-8 corretamente; o relatório do auditor recomenda mantê-lo.

Após atualizar os resultados dos reboots, `scan --changed` examinou este relatório e encontrou 0 achados. A auditoria local `git-meta --range HEAD` não encontrou achados de autoria. Hooks `commit-msg`, `pre-commit` e `pre-push` estão ativos e `core.hooksPath` não está definido.

A identidade Git local foi conferida como Angelo Gouvea `<256850759+angelogouvea-lab@users.noreply.github.com>`. O checkout não tem remote configurado; nenhuma publicação foi realizada.
