# Auditoria técnica independente — Missão 010

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`), `0.4.0-poc` / `versionCode 4`
**Data:** 29/11/2026
**Commit auditado:** `5361cd64bbe76c7e324e92b013280a6d82755380`
**Modo:** somente leitura. Nenhum código-fonte alterado, nenhum build executado, nenhum aparelho acessado, nada publicado. O único arquivo criado é este relatório.

---

## 1. Parecer

**O LIBERTA não está pronto para distribuição pública.**

A filtragem DNS, o parser de pacotes, a integridade da lista e o armazenamento do PIN estão bem construídos para uma PoC. O que impede a distribuição está no ciclo de vida da VPN e no caminho de encaminhamento DNS:

1. Um único leitor serial do TUN encaminha cada consulta de forma síncrona, com até 2 s por consulta (LIB-01). Quando o upstream fica lento ou mudo, a fila de DNS do aparelho inteiro trava, e cada retransmissão dos apps aumenta a fila.
2. O estado da sessão não tem geração (LIB-02). Threads de uma sessão anterior podem criar um segundo túnel, registrar outro callback ou derrubar a sessão nova.
3. Qualquer falha é terminal e silenciosa (LIB-03). O serviço se encerra sem tentar de novo e sem avisar a pessoa usuária, e a proteção para sem que ela saiba (o sistema volta a liberar o tráfego normalmente).
4. Não existe diagnóstico local (LIB-09). Por isso as Missões 007, 008 e 009 não conseguiram concluir nada sobre o reboot sem ADB.

Além disso, ainda faltam chave de release, configuração de build de release, política de privacidade publicada, licença do próprio código e a homologação de retomada após reboot.

**Critério para mudar o parecer:** corrigir LIB-01, LIB-02, LIB-03 e LIB-09, criar a suíte de emulador da seção 6 com resultado verde e repetir uma única vez a homologação física de reboot, desta vez com o diagnóstico local ligado (seção 7.3).

---

## 2. Escopo, método e limites

**Lido integralmente:** os 21 arquivos Kotlin de `app/src/main`, os 10 arquivos de teste (45 `@Test`, contagem conferida), o `AndroidManifest.xml`, os scripts Gradle, `gradle-wrapper.properties`, `strings.xml` (textos de privacidade, limites e ajuda), o README e todos os arquivos de `docs/`, incluindo os relatórios das Missões 001 a 009.

**Verificado de forma independente:**
- SHA-256 do snapshot `gambling-shadowwhisperer.txt`: `9d30c925…a2b1`, igual a `DomainBlocklist.EXPECTED_SHA256`.
- Níveis de API no `api-versions.xml` do SDK 36 local: `Builder.setUnderlyingNetworks` desde a API 22, `setBlocking` desde a 21 e `isAlwaysOn`/`isLockdownEnabled` desde a 29. Isso descartou uma suspeita minha de quebra em API 24–28.
- Ausência de `Log`, `println` e `printStackTrace` no código de produção.
- Identidade do processo `LAB-ADAG\User`, igual ao proprietário NTFS de `docs/`.

**Não executado nesta missão:**
- Gradle (testes e build). O resultado "45 aprovados / BUILD SUCCESSFUL" vem dos relatórios anteriores e não foi refeito aqui.
- Emulador.
- Qualquer ensaio no Samsung.

**Como os achados estão classificados:**
- **Comprovado no código:** o defeito se deduz diretamente das linhas citadas.
- **Hipótese:** é plausível pelo código e pela documentação do Android, mas precisa de experimento. Para cada hipótese, a seção 6 indica o teste que a confirma ou refuta.
- **Gravidade:** Crítico / Alto / Médio / Baixo / Informativo, avaliada para distribuição pública.

---

## 3. Quadro de achados

| ID | Gravidade | Título | Local principal | Natureza |
|---|---|---|---|---|
| LIB-01 | **Crítico** | Leitor único e serial do TUN com encaminhamento síncrono (bloqueio de fila) | `FilterVpnService.kt:232-310`, `DnsUpstreamForwarder.kt:18-68` | Comprovado (efeito no reboot: hipótese H1) |
| LIB-02 | **Alto** | Estado de sessão sem geração: threads antigas agem sobre a sessão nova | `FilterVpnService.kt:40-41, 62, 94, 107-115, 383-393, 536-552` | Comprovado |
| LIB-03 | **Alto** | Falha terminal sem nova tentativa e sem aviso | `FilterVpnService.kt:311-313, 536-552` | Comprovado |
| LIB-09 | **Alto** | Sem diagnóstico local; "Proteção ativa" não mede a saúde real | `ProtectionStatusResolver.kt:26-43`, `FilterVpnService.kt:198-209` | Comprovado |
| LIB-04 | Médio | TUN criado sem rede subjacente (`setUnderlyingNetworks([])`) e rede fixada à mão | `FilterVpnService.kt:144-159, 453-462` | Hipótese de impacto (H2) |
| LIB-05 | Médio | Seleção de upstream frágil (`activeNetwork` do próprio app, `firstOrNull`) | `FilterVpnService.kt:122-124, 184-188, 418-423, 430-433` | Parte comprovada, parte hipótese (H4) |
| LIB-06 | Médio | Servidor DNS mudo é penalizado em toda consulta (sem memória de saúde) | `DnsUpstreamForwarder.kt:18-26` | Comprovado |
| LIB-07 | Médio | Pacotes não tratados (TCP/53, DoT/853, QDCOUNT≠1) são descartados sem resposta | `FilterVpnService.kt:236-242` | Comprovado |
| LIB-08 | Médio | `read()` bloqueante no TUN não é interrompido pelo encerramento | `FilterVpnService.kt:228-234, 591-596` | Hipótese técnica |
| LIB-10 | Baixo | `stopForeground` atrasado pode remover o primeiro plano da sessão nova | `FilterVpnService.kt:546-551` | Comprovado |
| LIB-11 | Baixo | Sem `POST_NOTIFICATIONS`; uso de FGS `systemExempted` exige justificativa na loja | `AndroidManifest.xml:2-5`, `FilterVpnService.kt:510-518` | Comprovado / risco de política |
| SEC-01 | Alto (comunicação) | PIN e espera de 24 h são barreiras de interface; o sistema as contorna | Arquitetura | Limitação inerente, já declarada |
| SEC-02 | Médio | Prazo de 24 h e bloqueio de tentativas usam o relógio civil | `AdminProtection.kt:32-36, 132-135, 176-190`, `DeactivationRequestActivity.kt:82, 125`, `PinDialogHelper.kt:67` | Comprovado (declarado na UI) |
| SEC-03 | Médio | Pedido de desativação "pronto" nunca expira | `DeactivationRequestActivity.kt:108-121`, `MainActivity.kt:264-271` | Comprovado |
| SEC-04 | Médio | Caminhos de evasão sem detecção nem aviso (DNS privado estrito, DoH, DNS fixo, janela de boot) | Arquitetura, `FilterVpnService.kt:149-160` | Comprovado / documentado em parte |
| SEC-05 | Baixo | Normalização falha aberta: nomes com `_` ou um rótulo só não são bloqueados | `DomainFilter.kt:14-15, 46` | Comprovado |
| SEC-06 | Baixo | CNAME não inspecionado; entradas `*.cdn.cloudflare.net` da lista ficam inócuas | `FilterVpnService.kt:243-245` | Comprovado |
| SEC-07 | Baixo | `allowBackup=false` sem `dataExtractionRules` (transferência entre aparelhos no Android 12+) | `AndroidManifest.xml:8` | Hipótese de plataforma |
| SEC-08 | Baixo | Domínio de teste `example.com` bloqueado no binário de produção | `DomainBlocklist.kt:21, 45`, `SettingsActivity.kt:53` | Comprovado |
| SEC-09 | Baixo | Cadeia de suprimentos do build sem verificação de dependências | `build.gradle.kts`, `settings.gradle.kts` | Comprovado |
| REL-01 | **Alto** (lançamento) | Sem `buildTypes` de release, sem chave de produção, versão `-poc` | `app/build.gradle.kts` | Comprovado |
| REL-02 | **Alto** (lançamento) | Sem política de privacidade publicada nem licença do código LIBERTA | Repositório | Comprovado |
| INF-01 | Informativo | Componentes exportados e permissões corretos e mínimos | `AndroidManifest.xml` | Ponto positivo |
| INF-02 | Informativo | PIN com PBKDF2 + sal, comparação em tempo constante, derivação fora da thread de UI | `AdminProtection.kt:49-86`, `PinDialogHelper.kt:65-68` | Ponto positivo |
| INF-03 | Informativo | Nenhuma suíte cobre `FilterVpnService`; os 45 testes não tocam o ciclo de vida | `app/src/test` | Lacuna de testes |

---

## 4. Prioridade crítica: instabilidade da VPN após reboot com Always-on

### 4.1 O que está comprovado pela evidência física

| Fonte | Fato registrado |
|---|---|
| M008 | Depois do reboot com Always-on, o serviço subiu em primeiro plano e o `tun0` estava ativo. A primeira consulta a `example.org` falhou; 4 s depois resolveu (605,7 ms). `example.com` continuou bloqueado. |
| M008 | Com a VPN ativa, `example.com` (bloqueado, com resposta local imediata) só devolveu `unknown host` após cerca de 10 s, e o Chrome ficou mais de 16 s carregando. |
| M009 | Uma tentativa anterior mostrou `DNS_PROBE_FINISHED_BAD_CONFIG` depois de cerca de 35 s. Os DNS da rede eram o roteador `192.168.0.1` e um IPv6 link-local. |
| M009 | No segundo reboot, o operador relatou o mesmo conteúdo de documentação para os dois domínios. Não houve ADB, URL nem estado da VPN; o fato é inconclusivo. |
| M007 | Houve um timeout intermitente para domínio **permitido** com a VPN ativa, fora de reboot. |

**Conclusão factual:** a falha não é exclusiva do boot. Ela aparece sempre que o encaminhamento fica lento, e o boot é o momento em que isso é mais provável. O dado mais revelador é o de M008: um domínio **bloqueado**, respondido localmente sem rede, levou cerca de 10 s. Isso só acontece se a consulta esperou numa fila atrás de outras consultas encaminhadas, o que é coerente com LIB-01.

Com a evidência existente, **não está comprovado** se, no segundo reboot da M009, a VPN não subiu, subiu e falhou, ou subiu mas foi contornada.

### 4.2 Ciclo de vida observado no código

1. O sistema inicia o serviço Always-on (intent `android.net.VpnService`). Em `onStartCommand` (`:54-73`), o código chama `startForegroundCompat()` e cria a thread `liberta-vpn-dns`.
2. A thread carrega e valida a lista (`:91-93`). Em seguida, `establishDnsOnlyVpn` lê `activeNetwork` (`:122`) ou usa a primeira rede de `allNetworks` (`:184-188`).
3. O callback de rede é registrado (`:133`, `:333-403`).
4. O TUN é estabelecido. Se ainda não há upstream, a rede subjacente fica vazia (`:144-159`).
5. `running=true` e o loop serial começa (`:198-212`, `:232-310`).
6. Qualquer exceção chama `handleStartFailure`, que fecha tudo e executa `stopSelf` (`:536-552`). Não há nova tentativa.

### 4.3 Hipóteses, em ordem de plausibilidade

**H1 — Congestionamento da fila serial no boot (mais provável).** Base: LIB-01 e LIB-06.

- **Mecanismo:** depois do desbloqueio, dezenas de processos resolvem nomes ao mesmo tempo. Cada consulta permitida bloqueia o único leitor por até 2 s (`DNS_TIMEOUT_MS`, `:617`). Se o upstream ainda não responde (DHCP/ARP do roteador, Wi-Fi associado mas sem validação), ou se o primeiro servidor da lista é mudo (o IPv6 link-local da M009), a fila cresce N × (até 2 s).
- **Amplificação:** o resolvedor do Android retransmite após alguns segundos. As retransmissões entram na mesma fila e são encaminhadas de novo, ocupando o leitor com consultas cujo cliente já desistiu.
- **Coerência com a evidência:** primeira falha seguida de sucesso 4 s depois; bloqueado demorando cerca de 10 s; `BAD_CONFIG` após 35 s.
- **Status:** o defeito estrutural está comprovado; o papel dele no incidente específico é hipótese.
- **Como confirmar:** teste E3 (seção 6).

**H2 — TUN criado sem rede subjacente.** Base: LIB-04.

- **Mecanismo:** se a VPN sobe antes de existir uma rede com DNS, o código passa `setUnderlyingNetworks(emptyArray())`. Pela referência do `VpnService`, isso informa ao sistema que a VPN não tem rede subjacente. As capacidades da rede VPN são derivadas das redes subjacentes, então apps que consultam `NetworkCapabilities` podem tratar a VPN como sem conectividade até o callback corrigir. Enquanto isso, as consultas permitidas recebem SERVFAIL imediato (`:248-253`).
- **Status:** hipótese; o impacto real nas capacidades precisa de medição.
- **Como confirmar:** teste E2.

**H3 — Contorno pela janela de boot (explica o relato "ambos abriram" da M009).**

- **Mecanismo:** com Lockdown desligado (orientação atual do app), o tráfego dos apps segue livre entre o desbloqueio e o `establish()`. Conexões HTTP/QUIC abertas nessa janela, e respostas DNS já em cache no app, continuam válidas depois que a VPN sobe: o filtro DNS não afeta conexões já resolvidas. Se o Chrome restaurou abas ou pré-conectou logo após o boot, `example.com` pode ter carregado sem nova consulta DNS.
- **Status:** hipótese. Não há dado que a distinga de "VPN não subiu".
- **Como confirmar:** teste E4, além do diagnóstico local (LIB-09) no aparelho.

**H4 — Upstream mal escolhido após a VPN subir.** Base: LIB-05.

- **Mecanismo:** depois do `establish()`, `manager.activeNetwork` consultado pelo próprio app pode retornar a rede VPN, porque a VPN se aplica também ao UID do app, que não se exclui. O próprio relatório M008 admite essa possibilidade. Nesse caso, a comparação em `:419` nunca é verdadeira e `selectAvailableUpstream` (`:430-433`) cai em `availableUpstreams.values.firstOrNull()`, que segue a ordem de inserção e não reflete a rede padrão. Em aparelhos com "dados móveis sempre ativos", isso pode fixar o DNS na rede celular em segundo plano enquanto o Wi-Fi é a rede padrão.
- **Status:** hipótese (no SM-A155M as redes móveis eram só IMS, sem INTERNET, então isso não explica o incidente observado). É relevante para o lançamento público.
- **Como confirmar:** teste E5.

**H5 — Corrida entre sessões (LIB-02) ou falha terminal (LIB-03).** Uma exceção no loop (por exemplo, `IOException` no TUN durante a troca de rede no boot) encerra o serviço de vez. Também é possível uma corrida entre um início do sistema e um início pela UI. Com Lockdown desligado, o resultado é navegação livre e o painel em "Erro" se a pessoa abrir o app. Não está claro se o Android reinicia sozinho um serviço Always-on que chamou `stopSelf()`; isso deve ser medido, não presumido.

- **Status:** o caminho de código está comprovado; a ocorrência no incidente é hipótese.
- **Como confirmar:** testes E6 e E7.

**Hipóteses descartadas pela evidência:**
- `startForeground` com tipo `systemExempted` falhando no boot: a M008 registrou o serviço em primeiro plano e o `tun0` ativo após o reboot.
- API inexistente em 24–28: verificado no `api-versions.xml`.

### 4.4 Análise por tema pedido

- **Concorrência e sincronização:** a ordem de travas é consistente (`lifecycleLock` → `upstreamLock`, sem inversão) e não há deadlock evidente. O problema é semântico: `starting` e `running` são da instância, não da sessão (LIB-02). Os campos `@Volatile` (`tunDescriptor`, `dnsSocket`, `networkCallback`) são sobrescritos sem verificar a quem pertencem (`:387-390`).
- **Timeouts:** são 2 s totais por consulta, divididos igualmente entre os servidores, com uma retransmissão. Isso é correto isoladamente, mas é fatal com um leitor serial.
- **Recuperação:** o socket é recriado de forma preguiçosa quando a rede muda (`:255-279`). Esse é um bom ponto. Não existe recuperação de falha do serviço (LIB-03) nem watchdog da fila.
- **Mudanças de conectividade:** `onAvailable`, `onCapabilitiesChanged`, `onLinkPropertiesChanged` e `onLost` são tratados numa `HandlerThread` própria. O tratamento está correto, mas depende da seleção frágil de LIB-05.

---

## 5. Achados detalhados

### LIB-01 — Crítico — Leitor serial com encaminhamento síncrono

**Evidência:** `FilterVpnService.kt:232-310`. Cada `input.read` é seguido de `forwardQuery` bloqueante (`:273-286`), e só depois o loop volta a ler. `DnsUpstreamForwarder.forward` pode consumir os 2 s inteiros (`DnsUpstreamForwarder.kt:18-68`). Consultas bloqueadas, respondidas localmente, esperam atrás das encaminhadas.

**Impacto:** a latência de DNS do aparelho inteiro passa a depender da pior consulta da fila. Com upstream lento, o sintoma é "a internet não funciona" mesmo com Wi-Fi bom, e é exatamente o relatado depois do reboot. Também afeta o uso diário em redes ruins.

**Recomendação:**
1. Separar a leitura do TUN do encaminhamento. O leitor só classifica: bloqueados recebem resposta imediata, permitidos vão para um pool limitado (por exemplo, 8 a 16 consultas em voo), e cada consulta usa seu próprio socket protegido (ou um socket com multiplexação por ID). As respostas são escritas no TUN sob uma trava de escrita.
2. Descartar duplicatas: chave (porta de origem, ID, pergunta) já em voo significa ignorar a retransmissão.
3. Limitar o tamanho da fila; quando estourar, responder SERVFAIL na hora em vez de enfileirar.
4. Criar testes JVM com upstream falso lento (seção 6, U1–U3).

### LIB-02 — Alto — Estado de sessão sem geração

**Evidência:** as flags `running` e `starting` são da instância (`:40-41`). A thread de setup só verifica `starting.get()` (`:94`, `:119`, `:134`, `:137`). `handleStartFailure` verifica `starting || running` (`:538`) sem saber de qual sessão vem a falha. `registerNetworkCallback` sobrescreve `networkCallback` e `networkCallbackThread` (`:387-390`).

**Sequência reproduzível pela UI, sem PIN:**
1. Ativar.
2. Desativar imediatamente com "Desativar sem PIN" (`MainActivity.kt:326, 351`), ainda durante a carga da lista (`:91-93`).
3. Ativar de novo.

A thread antiga termina a carga, vê `starting=true` (da sessão nova) e também executa `establishDnsOnlyVpn`. O resultado são dois callbacks (o primeiro nunca é removido), duas `HandlerThread` e dois `establish()`. O loop do túnel substituído falha na leitura, e o `handleStartFailure` dele fecha a sessão boa.

**Impacto:** a proteção cai com o painel em "Erro", e ficam callbacks e threads vazando.

**Recomendação:** criar um objeto `Session` com `id` (geração monotônica) dono de descritor, socket, callback, thread e flags. Toda operação assíncrona captura a sua sessão e só age se `currentSession === minhaSessao`. Toda thread de setup deve ser cancelável.

### LIB-03 — Alto — Falha terminal sem nova tentativa e sem aviso

**Evidência:** qualquer exceção no loop (`:311-313`) ou no setup (`:100-102`) chama `handleStartFailure`, que executa `closeResourcesLocked` e `stopSelf` (`:536-552`). Não existe backoff, contador de tentativas nem notificação de falha. `KEY_LAST_ERROR` guarda apenas o nome da classe.

**Impacto:** com Lockdown desligado, a pessoa fica sem filtro e não sabe. Para um app de proteção contra apostas, a falha silenciosa é o pior modo de falha.

**Recomendação:**
- Distinguir falhas recuperáveis (I/O do socket, troca de rede, upstream indisponível) de fatais (lista corrompida, consentimento revogado, `establish()==null`).
- Recuperáveis: reconstruir a sessão com backoff exponencial limitado (por exemplo, 1, 2, 5, 15 e 60 s) mantendo o serviço vivo.
- Fatais: mostrar uma notificação de alta visibilidade ("Proteção interrompida — toque para reativar").
- Medir em emulador se o sistema reinicia um Always-on que se encerrou (E7) e documentar o resultado.

### LIB-09 — Alto — Sem diagnóstico local; estado "ativo" otimista

**Evidência:** `ProtectionStatusResolver.resolve` (`ProtectionStatusResolver.kt:26-43`) considera ACTIVE apenas o flag em memória `activeServiceInstance`, ligado ao entrar no loop (`FilterVpnService.kt:204`). Não há medida de upstream nulo, de taxa de SERVFAIL ou timeout, nem de fila. O app não registra nenhum evento de ciclo de vida. Por isso M007, M008 e M009 dependeram de ADB e terminaram inconclusivas.

**Recomendação:**
- Criar um anel local de eventos (por exemplo, 200 entradas, só no armazenamento privado e sem domínios, IPs de destino ou conteúdo). Cada entrada guarda horário e tempo desde o boot, o tipo do evento (`onStartCommand` com a ação, `establish` ok/falha, `upstream=null`, callbacks de rede por tipo, `onRevoke`, `onDestroy`, classe da exceção), contadores agregados por minuto (encaminhadas, bloqueadas, SERVFAIL, timeouts, profundidade máxima da fila) e `isAlwaysOn()`/`isLockdownEnabled()` (API 29+).
- Mostrar o anel numa tela "Diagnóstico", com um botão de exportar que gere um texto compartilhado pela pessoa usuária, sem envio automático.
- Mudar o estado visual para "Ativa, mas sem resposta da rede" quando o upstream for nulo ou houver timeouts sucessivos.
- Esse anel permite fechar o reboot no aparelho sem ADB.

### LIB-04 — Médio — TUN sem rede subjacente e rede fixada à mão

**Evidência:** `FilterVpnService.kt:144-159` passa `emptyArray()` quando não há upstream; `applyUnderlyingNetwork` (`:453-462`) fixa uma única rede.

**Recomendação:** quando não houver uma escolha confiável, usar `setUnderlyingNetworks(null)` (a VPN acompanha a rede padrão do sistema) em vez do array vazio. Avaliar `null` como padrão permanente: a VPN não carrega tráfego próprio além do DNS, e o socket já é vinculado explicitamente à rede escolhida. Medir em E2.

### LIB-05 — Médio — Seleção de upstream frágil

**Evidência:**
- Inicial: `activeNetwork ?: allNetworks.firstOrNull` (`:122-124`, `:184-188`).
- Depois do `establish`: comparação com `manager.activeNetwork` (`:419`) e fallback `values.firstOrNull()` (`:432`).
- Não há preferência por `NET_CAPABILITY_VALIDATED` nem `NOT_SUSPENDED` como critério de desempate. A decisão de não *exigir* VALIDATED, registrada na M009 por causa de portais cativos, é razoável.

**Recomendação:**
1. Excluir o próprio app da VPN com `Builder.addDisallowedApplication(packageName)`. O app passa a ver a rede física como padrão e `registerDefaultNetworkCallback` passa a entregar a rede correta. O LIBERTA não faz tráfego próprio além do DNS encaminhado, então não há perda.
2. Escolher o upstream como "rede padrão do sistema" e manter as demais apenas como reserva, ordenadas por VALIDATED > NOT_SUSPENDED > transporte.

### LIB-06 — Médio — Servidor mudo penalizado em toda consulta

**Evidência:** `DnsUpstreamForwarder.kt:18-26` divide o orçamento igualmente e sempre começa pelo primeiro servidor de `LinkProperties`. Se ele não responde (por exemplo, um IPv6 link-local inacessível), toda consulta perde até `2 s / N` antes de chegar ao servidor bom.

**Recomendação:** guardar a saúde de cada servidor por rede (último sucesso, RTT, falhas consecutivas) e tentar primeiro o melhor. Opcionalmente, disparar em paralelo para o segundo servidor depois de cerca de 300 ms (estilo *happy eyeballs*).

### LIB-07 — Médio — Pacotes não tratados descartados sem resposta

**Evidência:** pacotes que não são UDP/53, consultas com QDCOUNT≠1 e rótulos fora de 0x21–0x7E caem em `continue` (`FilterVpnService.kt:236-242`, `DnsMessage.kt:18, 34`). Nenhuma resposta é escrita. Isso inclui TCP/53, usado após resposta truncada, e a sondagem de DoT em 10.111.0.1:853 que o Android faz no modo DNS privado "Automático".

**Impacto:** o cliente espera o timeout inteiro em vez de falhar rápido. Respostas grandes (TC=1) não chegam.

**Recomendação:**
- Responder FORMERR ou REFUSED às consultas malformadas.
- Para TCP SYN com destino a 53 ou 853, escrever um TCP RST, que é um pacote simples de montar sem pilha TCP.
- Avaliar respostas sintéticas truncadas acima de 512 bytes quando não houver EDNS.

### LIB-08 — Médio — `read()` bloqueante não interrompível (hipótese)

**Evidência:** o TUN é bloqueante (`:152`) e a leitura acontece em `FileInputStream` (`:228-233`). O encerramento fecha o `ParcelFileDescriptor` em outra thread (`:591-596`). No Linux, `close()` não acorda um `read()` em curso, e a leitura mantém a referência ao arquivo. A thread pode ficar presa, e a interface pode sobreviver até o próximo pacote chegar.

**Recomendação:** usar descritor não bloqueante com `poll` (por exemplo, via `Os.poll` com um pipe de wake-up) ou outra forma explícita de acordar o leitor no encerramento. Confirmar em E6.

### LIB-10 — Baixo — `stopForeground` atrasado afeta a sessão nova

**Evidência:** `handleStartFailure` agenda `stopForeground(REMOVE)` e `stopSelf(startId)` no main looper (`:546-551`). Se um novo `onStartCommand` chegar antes, `stopSelf(oldId)` não faz nada, mas `stopForeground` remove a notificação da sessão recém-iniciada. Fica corrigido junto com LIB-02.

### LIB-11 — Baixo — Notificação e tipo de FGS

**Evidência:** não há `POST_NOTIFICATIONS` (`AndroidManifest.xml:2-5`). No Android 13+, a notificação do serviço fica oculta por padrão, mesmo com o serviço ativo. O tipo `systemExempted` (`FilterVpnService.kt:510-518`) é aceito para VPN, mas a Play exige declaração e justificativa dos tipos de FGS.

**Recomendação:** pedir `POST_NOTIFICATIONS` no onboarding, sem bloquear quem recusar, já que a notificação de falha de LIB-03 depende dela. Avaliar se o `startForeground` é necessário para um `VpnService` ligado pelo sistema e registrar a justificativa do tipo para a loja.

### SEC-01 — Alto (comunicação) — Barreiras contornáveis pelo sistema

**Situação:** desconectar a VPN nas Configurações, forçar a parada, limpar dados, desinstalar ou conectar outra VPN anula o PIN e a espera. Os textos `onboarding_how_limits`, `trusted_honesty_note`, `deactivation_clock_note` e `help_forgot_pin_body` já declaram isso com clareza, o que é um ponto positivo.

**Risco:** a comunicação pública (loja, site, campanha) prometer mais do que isso.

**Recomendação:** repetir o mesmo grau de honestidade em todo material externo, com uma frase-padrão aprovada.

### SEC-02 — Médio — Relógio civil

**Evidência:** `System.currentTimeMillis()` em `DeactivationRequestActivity.kt:82, 125`, `MainActivity.kt:243` e `PinDialogHelper.kt:67, 114`. A política está em `AdminProtection.kt:32-36, 132-135, 176-190`. Adiantar o relógio conclui a espera e encerra o bloqueio de tentativas. Isso já é declarado na UI e coberto por teste (`simulatedClockChangesAffectThePersistedWallClockDeadline`).

**Recomendação (mitigação, não solução):**
- Registrar `elapsedRealtime` e `Settings.Global.BOOT_COUNT` (API 24+) no pedido.
- Acumular apenas o tempo monotônico observado.
- Escutar `ACTION_TIME_CHANGED` e, diante de um salto para a frente, não contar o salto (ou reiniciar a espera).
- Aplicar o mesmo ao bloqueio de tentativas.

### SEC-03 — Médio — Pedido "pronto" nunca expira

**Evidência:** depois das 24 h, `DeactivationRequestActivity.kt:108-121` mostra "Confirmar desligamento" sem prazo final, e `MainActivity.kt:264-271` faz o mesmo. Um pedido feito há meses permite desligar na hora num momento de impulso, o que anula o propósito da reflexão.

**Recomendação:** dar ao pedido maduro uma janela de validade (por exemplo, 24 h depois de vencer). Passada a janela, o pedido expira e é preciso pedir de novo. Cobrir com teste de política.

### SEC-04 — Médio — Evasões sem detecção nem aviso

Já documentadas: DoH, DoT, DNS por TCP, IP direto, proxy, outra VPN. **Não documentadas ou sem detecção:**

1. **DNS privado estrito (nome de host):** todo o DNS vai por TLS ao provedor, fora da rota `/32` do TUN, e o filtro fica 100% contornado. A partir da API 28 é possível detectar isso por `LinkProperties.getPrivateDnsServerName() != null` da rede física e mostrar "Proteção ineficaz: DNS privado ativo".
2. **DNS fixo para IP público** (8.8.8.8, 1.1.1.1 e outros): não é roteado ao TUN. Mitigação parcial: adicionar rotas `/32` para resolvedores públicos conhecidos e responder REFUSED (UDP/53) ou RST (TCP/53, TCP/853). Avaliar o impacto antes de adotar.
3. **Janela do boot com Lockdown desligado** (H3): declarar a limitação. O Lockdown só pode ser recomendado depois de LIB-01 e LIB-03, porque com Lockdown uma VPN instável deixa o aparelho sem rede.
4. **Conexões e cache anteriores à ativação:** declarar que sites já abertos podem continuar acessíveis até o app ser reiniciado.

### SEC-05 — Baixo — Normalização falha aberta

**Evidência:** `DomainFilter.isBlocked` retorna `false` quando `normalizeDomain` falha (`DomainFilter.kt:14-15`), e a normalização usa `USE_STD3_ASCII_RULES` (`:46`), que rejeita `_`. O Chrome aceita sublabels com sublinhado, então `a_b.casino.example` não seria bloqueado se `casino.example` estivesse na lista.

**Recomendação:** para consultas, comparar os rótulos em ASCII minúsculo direto do formato de rede, sem STD3; manter STD3 só na validação da lista.

### SEC-06 — Baixo — CNAME não inspecionado

**Evidência:** só o nome perguntado é avaliado (`FilterVpnService.kt:243-245`). Um domínio permitido com CNAME para um domínio listado passa. As entradas da lista em `*.cdn.cloudflare.net` (por exemplo, `betboo.bet.br.cdn.cloudflare.net`) só agem quando são consultadas diretamente, o que o resolvedor do sistema não faz.

**Recomendação:** analisar a seção de resposta e devolver NXDOMAIN se algum nome da cadeia de CNAME estiver bloqueado.

### SEC-07 — Baixo — Backup e transferência entre aparelhos

**Evidência:** só há `allowBackup="false"` (`AndroidManifest.xml:8`). Com `targetSdk 36` no Android 12+, a documentação indica que a transferência entre aparelhos segue regras próprias (`dataExtractionRules`). Hipótese a confirmar: o hash do PIN e o pedido migrarem para outro aparelho.

**Recomendação:** declarar `android:dataExtractionRules` excluindo todos os domínios.

### SEC-08 — Baixo — `example.com` bloqueado na produção

**Evidência:** `DomainBlocklist.kt:21, 45` e os botões de teste em `SettingsActivity.kt:53`. O risco é pequeno (é um domínio reservado), mas é comportamento de teste dentro do binário público.

**Recomendação:** manter, mas explicar na tela "Sobre" ("example.com é bloqueado para teste seguro"), ou trocar por um subdomínio reservado próprio, como `teste.liberta.invalid`. O TLD `.invalid` não resolve na Internet e o próprio filtro responderia NXDOMAIN, o que permite testar o filtro sem depender do roteamento.

### SEC-09 — Baixo — Cadeia de suprimentos do build

**Pontos positivos:** o wrapper fixa o `distributionSha256Sum`; as dependências de runtime são poucas e oficiais (AndroidX e Material); Robolectric e ASM ficam só no escopo de testes.

**Faltam:**
- `gradle/verification-metadata.xml` (verificação de checksums e assinaturas das dependências);
- validação do `gradle-wrapper.jar`;
- revisão de versões: `core-ktx 1.15.0`, `appcompat 1.7.0` e `material 1.12.0` estão defasadas em relação ao SDK 36. Não conheço CVE aplicável, mas é preciso confirmar no momento do release.

### REL-01 / REL-02 — Alto (lançamento)

**REL-01:**
- O `app/build.gradle.kts` não tem bloco `buildTypes`: não há `signingConfig` de release, R8/minify nem `shrinkResources`.
- `versionName` é `0.4.0-poc`.
- Não existe chave de produção; os relatórios da M008 já descrevem o processo correto.

**REL-02:**
- Não há política de privacidade publicada em URL, exigida pela Play para apps com `VpnService` e pelo formulário de Segurança dos Dados.
- O repositório não tem `LICENSE` nem cabeçalhos de titularidade no código LIBERTA. É preciso definir isso conforme a política de propriedade intelectual da GouveaTech antes de qualquer publicação.
- A lista de terceiros está corretamente atribuída (Unlicense preservada em `docs/licenses/`, revisão fixada, hash).

### Pontos positivos verificados (INF-01, INF-02)

**Manifesto:**
- Só a `SplashActivity` (launcher) é exportada.
- O serviço é exportado, mas protegido por `BIND_VPN_SERVICE`.
- Todas as outras activities têm `exported=false`.
- O `PendingIntent` usa `FLAG_IMMUTABLE`.

**Permissões mínimas:** `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE` e `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`. Não há `QUERY_ALL_PACKAGES`, acessibilidade, administrador de dispositivo, localização ou contatos.

**PIN:**
- 8 a 12 dígitos.
- PBKDF2-HMAC-SHA256 (SHA1 nas APIs 24–25), 210.000 iterações, sal de 128 bits.
- Comparação com `MessageDigest.isEqual`.
- Derivação num executor fora da UI.
- Autofill excluído.
- Bloqueio progressivo de 5, 8 e 12 tentativas, nunca permanente.
- Escritas com `commit()`.

**Privacidade:** não há logs, domínios ou IPs gravados; só o nome da classe do último erro é guardado.

**Lista:** SHA-256, contagem e UTF-8 estrito são validados a cada início. A integridade na distribuição é garantida pela assinatura do APK.

**Parser:**
- Rejeita compressão na pergunta, fragmentos IPv4 e cabeçalhos de extensão IPv6.
- Valida comprimentos.
- A resposta confere ID, pergunta, tipo e classe.

**Recuperação legítima:** não exige cadastro nem reset de fábrica. Há um atalho para as Configurações de VPN e os textos de recuperação são claros.

---

## 6. Estratégia de testes

### 6.1 Emulador: viável e recomendado

O SDK local (`qr-studio-android\.android-sdk`) tem o emulador 37.2.13 e as imagens `android-35` e `android-36` `google_apis` x86_64.

A M001 registrou uma falha de início por bloqueio em `C:\Users\User\.android\…lock` (acesso negado). O `.gitignore` do LIBERTA já reserva `.avd-home/`, `.android-emulator/` e `.android-user/`. Apontar `ANDROID_USER_HOME`, `ANDROID_EMULATOR_HOME` e `ANDROID_AVD_HOME` para pastas dentro do checkout deve evitar o perfil global, mas precisa de verificação de propriedade NTFS antes, conforme o AGENTS.md.

Não reutilizar os AVDs `qrstudio_api36*`; criar um AVD próprio do LIBERTA. A imagem `google_apis` permite `adb root`, o que é útil para `cmd connectivity`, `settings put` e `tcpdump`.

### 6.2 Testes JVM (sem emulador), a criar

| ID | Teste | Cobre |
|---|---|---|
| U1 | Encaminhador concorrente com servidor falso lento: 50 consultas simultâneas, upstream com 1,5 s de atraso; nenhuma consulta bloqueada pode esperar mais de 50 ms | LIB-01 |
| U2 | Retransmissão duplicada do cliente não gera um segundo encaminhamento | LIB-01 |
| U3 | Servidor mudo em primeiro lugar: depois de N falhas, a ordem se inverte | LIB-06 |
| U4 | Máquina de estados da `Session` (extraída do serviço) com threads controladas: start → stop → start com setup antigo terminando depois; o setup antigo não pode registrar callback nem fazer `establish` | LIB-02 |
| U5 | Falha recuperável gera nova tentativa com backoff; falha fatal gera notificação | LIB-03 |
| U6 | Pedido maduro expira após a janela; salto de relógio para a frente não conta | SEC-02, SEC-03 |
| U7 | `isBlocked("a_b.casino.example")` é verdadeiro quando `casino.example` está listado | SEC-05 |
| U8 | CNAME para domínio listado devolve NXDOMAIN | SEC-06 |

Para U4 e U5 é preciso extrair a lógica de ciclo de vida para uma classe pura com dependências injetáveis (criação do TUN, socket, callback de rede, relógio). Robolectric não cria uma VPN real.

### 6.3 Testes instrumentados em emulador (`connectedAndroidTest` + scripts ADB)

| ID | Cenário | Como | Critério |
|---|---|---|---|
| E1 | Início manual | Consentimento pré-concedido via `appops`/UI Automator; iniciar o serviço | `tun0` presente; `example.com` NXDOMAIN; `example.org` resolve em menos de 300 ms |
| E2 | VPN sem rede subjacente | Modo avião → iniciar → desligar o modo avião | Registrar as `NetworkCapabilities` da VPN antes e depois (`dumpsys connectivity`); tempo até o primeiro DNS bem-sucedido |
| E3 | Rajada com upstream lento | `tc`/`iptables` no emulador com root para atrasar ou derrubar o DNS do upstream; 200 consultas paralelas | Latência p95 dos bloqueados; nenhuma resposta acima de 2 s depois de LIB-01 corrigido |
| E4 | Conexão anterior à VPN | Abrir conexão antes do `establish`, ativar a VPN, reutilizar a conexão | Documentar se o Android destrói os sockets (confirma ou refuta H3) |
| E5 | `activeNetwork` visto pelo app | Instrumentar e ler `activeNetwork` e capacidades a partir do processo do app depois do `establish` | Confirma ou refuta H4 |
| E6 | Encerramento com leitor bloqueado | Parar o serviço sem tráfego DNS; observar `ip link`/threads | Confirma ou refuta LIB-08 |
| E7 | Always-on após `stopSelf` | `settings put secure always_on_vpn_app`; forçar uma exceção no loop (build de teste) | Medir se e quando o sistema reinicia o serviço |
| E8 | Reboot com Always-on | `adb reboot`; `adb wait-for-device`; repetir 20 vezes | Tempo entre `sys.boot_completed` e o primeiro DNS correto; taxa de sucesso |
| E9 | Troca de rede | `svc wifi disable/enable`, `svc data` (o emulador tem celular simulado com Internet) | Tempo de recuperação; nenhum SERVFAIL depois de 3 s |
| E10 | DNS privado estrito | `settings put global private_dns_mode hostname` | O app detecta e avisa (SEC-04) |
| E11 | Rotação, recriação de processo, `am kill` | Scripts | O estado do PIN e do pedido persiste; o serviço sobrevive |

E8 e E9 em emulador cobrem a maior parte do que hoje depende do Samsung pessoal, de forma repetível e sem risco ao aparelho.

### 6.4 Testes que obrigatoriamente exigem aparelho físico

- Comportamento do OEM Samsung: One UI, Device Care e o "sono profundo" de apps, que matam ou adiam serviços.
- Bateria e estabilidade por 8 h ou mais (o emulador não representa consumo).
- Rede celular real com Internet e transição Wi-Fi ↔ 4G/5G com handover verdadeiro.
- Comportamento do DNS privado "Automático" com o resolvedor real da operadora.
- Chrome/Samsung Internet reais: abas restauradas, pré-conexão, DNS seguro padrão.
- TalkBack com narração por áudio.
- O ciclo real de 24 h com relógio normal (pode ser parcialmente coberto em emulador, mas a homologação final é física).
- Uma única rodada final de reboot com Always-on **depois** das correções, lendo a tela de Diagnóstico (LIB-09) em vez de depender de ADB.

---

## 7. Prontidão para publicação

### 7.1 Situação atual

| Requisito | Estado |
|---|---|
| Assinatura de produção | Ausente. Só existe a chave debug local; não há `signingConfig` de release |
| Build de release (R8, `shrinkResources`, versão estável) | Ausente |
| Licença do código LIBERTA e titularidade | Ausente |
| Licenças de terceiros | Lista atribuída (Unlicense). Ainda falta a tela/arquivo de avisos das bibliotecas AndroidX/Material (Apache 2.0) |
| Política de privacidade pública (URL) | Ausente; existe apenas a tela no app |
| Declaração de `VpnService` e do tipo de FGS na Play | Não preparada (Roadmap item 9) |
| Marca LIBERTA | Triagem preliminar apenas; busca no INPI pendente (PROVENIENCIA.md) |
| Homologação de reboot e Always-on | Não aprovada |
| Estabilidade e bateria | Não iniciadas |

### 7.2 Segurança da distribuição do APK

- **Distribuição direta:** publicar o SHA-256 do APK e o certificado de assinatura numa página HTTPS oficial; nunca distribuir por mensageiro ou espelho. Orientar a desativação de "Fontes desconhecidas" após instalar. Considerar o cronograma de verificação de desenvolvedor do Android (Brasil incluído desde 09/2026, conforme o RELATORIO_TECNICO) e registrar a conta de desenvolvedor antes.
- **Chave:** usar uma chave exclusiva guardada em cofre, com backup criptografado e procedimento de recuperação. A perda da chave impede atualizar a base instalada, e o app só se atualiza por APK. Na Play, separar a chave de upload da chave de assinatura.
- **Atualização da lista:** hoje ela só muda via APK. É seguro, mas lento contra domínios novos. Se no futuro houver download, ele deve ser assinado, com versão monotônica e anti-rollback (o RELATORIO_TECNICO, Missão 001, item 3, já descreve isso).

### 7.3 Limitações que precisam ser comunicadas publicamente

1. O filtro atua só sobre DNS convencional. DoH, DoT ou DNS privado, DNS fixo, IP direto, proxy e outra VPN contornam o filtro.
2. A pessoa usuária pode desligar o filtro pelas Configurações do Android, forçar a parada, limpar dados ou desinstalar. O PIN e a espera de 24 h agem apenas dentro do app.
3. O prazo de 24 h usa o relógio do aparelho, enquanto SEC-02 não for mitigado.
4. Logo após ligar o aparelho, e para sites já abertos, pode haver uma janela sem filtro (H3).
5. A lista é de terceiros, global, pode ter falsos positivos e não cobrir tudo; não é uma classificação jurídica.
6. As consultas permitidas seguem em claro para o DNS da rede (operadora ou roteador).
7. Não é tratamento. É preciso indicar canais de apoio verificados no momento da publicação (por exemplo, serviços públicos de saúde mental), com fonte atual; hoje a ajuda (`help_support_note_body`) não indica nenhum canal concreto.

### 7.4 Critérios mínimos para lançamento público

1. LIB-01, LIB-02, LIB-03 e LIB-09 corrigidos, com os testes U1–U5 verdes.
2. LIB-04, LIB-05, LIB-07, SEC-03 e a detecção de DNS privado (SEC-04, item 1) corrigidos ou aceitos formalmente com justificativa.
3. Suíte de emulador E1–E11 automatizada, com E8 em pelo menos 20/20 reboots resolvendo DNS em até 10 s após o desbloqueio.
4. Homologação física final: reboot com Always-on, troca Wi-Fi/4G real, 8 h de estabilidade e bateria, TalkBack.
5. REL-01 e REL-02 resolvidos: chave em cofre, build de release reproduzível, `LICENSE`, política de privacidade em URL, avisos de terceiros.
6. Lint do Android (`:app:lintRelease`) sem erros. Hoje o lint não faz parte do comando documentado.
7. GouveaTech Code Audit (scan e git-meta) sem achados, e decisão expressa de publicação da GouveaTech.

---

## 8. Ordem sugerida de correção

1. **Mais barato e de maior impacto:**
   - LIB-09: tela de diagnóstico e anel de eventos. Sem isso, nenhuma correção pode ser homologada fora do ADB.
   - LIB-04: trocar o array vazio por `null`.
   - LIB-06: memória de saúde por servidor.
2. LIB-02 + LIB-10 + LIB-08: refatorar o ciclo de vida para `Session` com geração, com teste U4.
3. LIB-01: pool de encaminhamento e deduplicação, com U1–U3 e E3.
4. LIB-03: recuperação com backoff e notificação de falha (inclui `POST_NOTIFICATIONS`, LIB-11).
5. LIB-05: `addDisallowedApplication` + `registerDefaultNetworkCallback`, com E5 e E9.
6. SEC-03, SEC-04 (aviso de DNS privado), SEC-02, SEC-05, SEC-06, SEC-07, LIB-07.
7. REL-01, REL-02, SEC-09: preparação do release.

---

## 9. GouveaTech Code Audit e autoria

GouveaTech Code Audit 1.1.0, em modo somente leitura, executado depois de criar este arquivo:

| Verificação | Resultado |
|---|---|
| `gtaudit scan --changed` (este relatório) | 1 arquivo, 0 achados, saída 0 |
| `gtaudit git-meta --range HEAD` com `policy.json` | 10 commits, 0 achados de autoria, saída 0 |
| `guard.py status` | `commit-msg`, `pre-commit` e `pre-push` ok; `core.hooksPath` não definido |

**Autoria:** todos os 10 commits do repositório (`08d8edf`..`5361cd6`) têm autor e committer `Angelo Gouvea <256850759+angelogouvea-lab@users.noreply.github.com>`, conforme a política GouveaTech. Esta missão não cria commit; o arquivo fica para revisão do proprietário.

## 10. Diretórios modificados e propriedade

- **Criado:** `docs/AUDITORIA_MISSAO_010.md`. Nenhum outro arquivo foi criado ou alterado.
- **Identidade do processo:** `LAB-ADAG\User`, igual ao proprietário NTFS de `docs/` verificado antes da escrita. Não houve alteração de ACL, proprietário, configuração Git ou ambiente.
