# Relatório técnico — Missão 012

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`)<br>
**Versão:** `0.5.0-rc.1` / `versionCode 5`<br>
**Data do relatório:** 30/11/2026 (America/Sao_Paulo)<br>
**Base:** `05f7ef53d49412c9febf8ca7c300a52497eb325c`<br>
**Escopo:** release candidate local; sem uso do Samsung pessoal, sem publicação e sem distribuição externa.

## 1. Parecer

O LIBERTA está preparado como candidato local de release, mas ainda não para lançamento público. O build debug atualizado e verificável, o release minificado unsigned, a suíte local, a homologação nos AVDs Android 15/API 35 e Android 16/API 36 e o soak configurado para oito horas foram concluídos. Não existe chave de produção nem licença aprovada para o código próprio. A busca de marca no INPI não foi concluída; homologação física de OEM, TalkBack com áudio, bateria e conectividade móvel real permanecem pendentes.

Os resultados abaixo distinguem os testes executados dos limites ainda não homologados em aparelho físico. Nenhuma publicação foi realizada.

## 2. Alterações entregues

- Configuração de build release com R8 e remoção de recursos; a assinatura só é configurada por variáveis de ambiente completas e keystore externo ao Git. Nenhuma chave de produção foi criada.
- Regras explícitas `fullBackupContent` (Android 11 ou anterior) e `dataExtractionRules` (Android 12 ou posterior) excluem diretórios privados de backup na nuvem e transferência direta entre dispositivos, mantendo `allowBackup=false`.
- Descrição acessível inicial para a ilustração do onboarding; o Kotlin atualiza a descrição quando a etapa muda.
- `0.5.0-rc.1`, `versionCode 5`, `minSdk 24`, `targetSdk 36`, Java 17 e Gradle Wrapper 9.1.0.
- Hashes SHA-256 de dependências em `gradle/verification-metadata.xml`; verificação de assinaturas de dependências permanece desabilitada.
- Teste instrumentado para consultas DNS de canário e acesso HTTPS permitido no AVD.
- Roteiro PowerShell `tools/mission012-avd.ps1` para smoke, privacidade do diagnóstico, alternância Wi-Fi, Always-on, reboot e soak. O roteiro só aceita os AVDs `liberta_api35` e `liberta_api36`.
- README em português e inglês, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, instruções de instalação, matriz de limitações, minuta de privacidade, procedimento de assinatura, plano de distribuição, estrutura `.github/release.yml` e minuta MIT. A minuta não efetiva uma licença.
- Tela local de ajuda e recuperação com orientação do Ministério da Saúde e abertura voluntária do discador para o CVV; o app informa que não substitui tratamento nem serviço de emergência.

## 3. Build, testes e artefatos

Ambiente reproduzido: Windows, JDK 25, SDK/Build Tools 36.0.0, Android Gradle Plugin 9.0.1 e Wrapper 9.1.0. As tarefas Gradle devem ser executadas separadamente com um worker devido à memória limitada do ambiente. Os artefatos de build ficam em `app/build/` e não são versionados.

| Verificação | Resultado observado |
|---|---|
| Testes JUnit/Robolectric | 65 testes; 0 falhas, 0 erros, 0 ignorados |
| `assembleDebug` | Sucesso no build final |
| `assembleDebugAndroidTest` | Sucesso no build final |
| `assembleRelease` | Sucesso; APK intencionalmente não assinado |
| `lintRelease` | Sucesso sem erros; 75 avisos de lint registrados após completar as regras de backup para API 24–30 |
| Verificação Gradle | 441 componentes e 775 artefatos com SHA-256; assinaturas de dependências não verificadas |

| Artefato | Tamanho | SHA-256 | Assinatura |
|---|---:|---|---|
| `app/build/outputs/apk/debug/app-debug.apk` | 8.749.385 bytes | `4A001689C9B4FB635459DF1C861E60E8EEF386706B02DA2AB3D6F5DE20E0D6AC` | Android Debug, certificado SHA-256 `ca9fb8a5eee795148ef094d67eb51584472b7363ee0b5b08ce9dbc5f33b488c4` |
| `app/build/outputs/apk/release/app-release-unsigned.apk` | 1.756.253 bytes | `12AB079B37712647E9E441EB6BAD2B1BFFCA513F3C5FD5007F4BE61AD0FAFFE3` | Sem assinatura; `apksigner verify` informa `DOES NOT VERIFY` por ausência do manifesto de assinatura, como esperado |

O debug APK é destinado apenas à homologação local. O release APK não pode ser distribuído nem instalado como build de produção sem assinatura. Avisos não fatais do ambiente incluíram versão de SDK XML superior à suportada por parte das ferramentas locais, acesso negado ao arquivo de analytics do Android em perfil externo ao projeto e avisos da JVM do `apksigner`.

## 4. Homologação em AVD

Foram usados exclusivamente os AVDs isolados `liberta_api35` (Android 15/API 35) e `liberta_api36` (Android 16/API 36), com diretórios locais do projeto. Nenhum AVD do QR Studio ou aparelho físico foi usado. CSVs de execução ficam em `app/build/mission012-results/` (ignorado pelo Git).

O build final foi instalado por atualização (`adb install -r`), sem limpar dados, nos AVDs `liberta_api35` (API 35) e `liberta_api36` (API 36). O smoke final em ambos confirmou ativação real do `tun0`, bloqueio do canário `blocked.example`, resolução do domínio permitido, HTTP 301 e HTTPS aprovado pelo teste instrumentado. A alternância Wi-Fi foi validada nos dois emuladores. DNS privado estrito produziu o estado degradado e aviso operacional esperados; o app não alterou a configuração persistente do Android. Ao fim de cada roteiro, a proteção temporária foi desligada de acordo com o estado inicial do AVD. O diagnóstico exportado foi verificado sem domínios, URLs ou histórico.

### Reboots e recuperação da VPN

A missão fecha os 20 ciclos combinados: três da Missão 011, um piloto API 36 desta missão, oito ciclos API 36 e oito ciclos API 35. Todos os 17 ciclos instrumentados na Missão 012 passaram as checagens DNS bloqueado e permitido, HTTP e HTTPS após a recuperação. Os três ciclos da Missão 011 mediram o tempo até `tun0`; os ciclos desta missão separam rede validada, túnel e recuperação de DNS/HTTP/HTTPS, portanto os resultados históricos não são diretamente comparáveis.

| Ciclo M012 | API | Reboot → rede validada | Rede → `tun0` | Rede → DNS/HTTP/HTTPS | Resultado |
|---|---:|---:|---:|---:|---|
| Piloto | 36 | 52,5 s | 33,3 s | 44,4 s | Passou |
| 01 | 36 | 43,8 s | 36,3 s | 44,4 s | Passou |
| 02 | 36 | 49,3 s | 68,3 s | 78,2 s | Passou |
| 03 | 36 | 44,4 s | 26,3 s | 36,2 s | Passou |
| 04 | 36 | 187,8 s | 26,3 s | 37,3 s | Passou |
| 05 | 36 | 73,8 s | 48,7 s | 57,9 s | Passou |
| 06 | 36 | 187,7 s | 36,3 s | 44,9 s | Passou |
| 07 | 36 | 61,5 s | 29,2 s | 37,4 s | Passou |
| 08 | 36 | 61,4 s | 29,5 s | 37,8 s | Passou |
| 01 | 35 | 174,7 s | 29,2 s | 37,1 s | Passou |
| 02 | 35 | 172,6 s | 25,8 s | 33,8 s | Passou |
| 03 | 35 | 183,0 s | 44,8 s | 54,3 s | Passou |
| 04 | 35 | 63,6 s | 38,3 s | 47,8 s | Passou |
| 05 | 35 | 61,9 s | 42,6 s | 52,6 s | Passou |
| 06 | 35 | 174,3 s | 26,2 s | 34,9 s | Passou |
| 07 | 35 | 61,1 s | 38,5 s | 48,6 s | Passou |
| 08 | 35 | 56,5 s | 26,3 s | 35,8 s | Passou |

Os ciclos API 36 nº 04 e 06 tiveram cerca de 188 s até rede validada durante instabilidade do transporte/processo ADB; uma ocorrência exigiu relançar o mesmo AVD com dados preservados. No API 35, os ciclos nº 01, 02, 03 e 06 perderam o transporte ADB após reboot e o roteiro relançou o mesmo AVD `liberta_api35`, sem wipe. Nesses casos, o tempo até rede inclui a recuperação do processo do emulador e comprova persistência do estado salvo, mas não equivale a um reboot guest contínuo. Os outros quatro ciclos API 35 permaneceram no mesmo processo. Os três ciclos anteriores da Missão 011 foram: API 36 até `tun0` em 284 s e 129 s, e API 35 em 92 s; no primeiro o processo AVD foi relançado com dados preservados.

**Medição M012:** `reboot_to_validated_network` conta do pedido de reboot até a rede validada. `validated_network_to_tunnel` e `validated_network_to_dns_http_https_recovered` contam a partir da validação da rede; a última inclui teste DNS, HTTP e HTTPS permitido. Os CSVs locais reproduzem os valores sem armazenar histórico de navegação.

### Soak

A primeira tentativa de soak terminou no primeiro probe porque o roteiro executava `am instrument` para testar HTTPS; o logcat confirmou que o Android força a parada do pacote alvo ao iniciar instrumentação. O teste não comprovou uma falha espontânea da VPN. O roteiro foi ajustado para reativar a proteção após a instrumentação e não iniciar o runner durante o intervalo contínuo. HTTPS permanece testado antes do soak; os probes do soak verificam túnel, DNS, HTTP e rede sem interromper o processo.

O soak de oito horas foi executado em `liberta_api36` (API 36). O cronômetro de oito horas foi iniciado após a ativação do túnel por volta de 20:57 de 29/11/2026; o processo terminou por volta de 04:57 de 30/11/2026 e restaurou a VPN para desligada, como no estado inicial. Foram registrados 48/48 probes aprovados. A primeira sondagem ocorreu às 20:57:22 e a última às 04:51:02 (horário de Brasília); o intervalo entre sondagens foi de dez minutos. A duração agregada por probe ficou entre 4,511 s e 4,998 s, mediana 4,612 s e média 4,633 s. Cada probe verificou túnel, bloqueio DNS do canário e DNS/HTTP permitido; não houve reinício instrumentado durante a janela.

### Limites da homologação virtual

- O desligamento/reativação de Wi-Fi em AVD não equivale a handover real entre Wi-Fi e LTE/5G.
- O AVD não mede consumo representativo de bateria de um aparelho Samsung/OEM.
- TalkBack com áudio, ampliação de fontes em tela física e comportamento de reinicialização OEM não foram homologados.
- Não houve teste de DoH, DoT, TCP/53, DNS fixo, acesso direto por IP, proxy ou outra VPN. Esses caminhos continuam fora da cobertura.
- Não houve chamada de emergência, acesso a plataforma de apostas ou transação financeira.

## 5. Revisão dos achados da Missão 010

O quadro preserva os achados do relatório independente e distingue correção de código de validação de cenário completo.

| Achado | Estado no candidato da Missão 012 |
|---|---|
| LIB-01 — fila DNS serial | Encaminhamento com concorrência limitada, deduplicação e fila limitada; respostas locais imediatas e testes unitários. Rajada real de 200 consultas com upstream lento não foi reproduzida. |
| LIB-02 — interferência entre sessões | Tokens/objetos por sessão e descarte de callbacks antigos; teste unitário. Corrida de UI start-stop-start não foi injetada no serviço em AVD. |
| LIB-03 — falha terminal silenciosa | Retentativas limitadas com espera progressiva, estado de degradação/falha e notificação. Falha fatal/instrumentada e canal OEM não foram validados fisicamente. |
| LIB-04 — rede subjacente ausente | Rede não especificada quando não há upstream elegível. O cenário E2 de iniciar sem rede e medir capacidades não foi executado. |
| LIB-05 — seleção do upstream | Seleção considera estado validado e transporte; fallback em múltiplas redes reais permanece sem validação. |
| LIB-06 — saúde do servidor DNS | Saúde por servidor e cooldown testados unitariamente; servidor silencioso e IPv6 inalcançável não foram injetados no AVD. |
| LIB-07 — pacotes não tratados | FORMERR para pacote malformado. TCP/53, TCP/853 e DoT continuam fora do motor; sem cobertura alegada. |
| LIB-08 — leitura bloqueante do TUN | Fechamento de descritor e sockets e cancelamento de tarefas implementados. Interrupção de `read()` bloqueado não foi comprovada por teste dedicado. |
| LIB-09 — diagnóstico | Registro local limitado, sem nomes/URLs e com exportação voluntária. Fluxo SAF de exportação não foi operado manualmente. |
| LIB-10 — stop antigo | Ticket de parada e teste unitário impedem finalização obsoleta. Corrida instrumentada no serviço não executada. |
| LIB-11 — foreground/Play | Notificação persistente e tipo de serviço configurado. Revisão da ficha, declaração de FGS e aprovação da Play continuam pendentes. |
| SEC-01 — remoção do app | Limitação claramente documentada: PIN não impede força parada, limpeza, remoção nem controles do proprietário. |
| SEC-02 — relógio/prazo | Prazo e lockout usam relógio monotônico e contador de boot quando disponível; testes simulados cobrem alteração do relógio e reinicialização. |
| SEC-03 — pedido amadurecido | Pedido vencido tem expiração limitada; testes simulados cobrem a regra. Ciclo real de 24 h continua pendente. |
| SEC-04 — evasões DNS | DNS privado estrito gera estado degradado no AVD. DoH, DoT, DNS fixo, IP direto, proxy, outra VPN e janela antes do túnel permanecem limitações. |
| SEC-05 — normalização | Sublabels com `_` são normalizadas; testes existentes cobrem o caso. |
| SEC-06 — CNAME | Resposta DNS CNAME é verificada contra a lista; testes unitários cobrem alvos permitidos/bloqueados. Não envolve inspeção HTTPS. |
| SEC-07 — transferência/restauração | `allowBackup=false`, `fullBackupContent` para API 24–30 e `dataExtractionRules` para API 31+ excluem backup na nuvem e transferência direta. A operação real de migração não foi reproduzida; transferências multiplataforma Android 16 QPR2 permanecem sem validação. |
| SEC-08 — domínio de teste | `example.com` permitido; `blocked.example` é canário apenas em debug. |
| SEC-09 — cadeia de dependências | Wrapper tem SHA-256 fixo e metadados de verificação têm hashes. Assinaturas dos artefatos não são verificadas. |
| REL-01 — build/assinatura | Build minificado de release configurado; resultado local sem assinatura. Chave de produção ausente. |
| REL-02 — privacidade/licença | Minutas preparadas, sem URL pública, aprovação de licença ou canal corporativo de segurança publicado. |
| INF-01/02 — controles positivos | Manifesto/permissões e armazenamento do PIN com derivação segura preservados. |
| INF-03 — testes | 64 testes JVM/Robolectric e smoke instrumentado em AVD. Não há suite completa de fault injection do serviço VPN. |

## 6. Distribuição e nome

- Pesquisa GitHub para `liberta` na organização `gouveatech`: nenhum repositório encontrado em 29/11/2026. Isso não reserva o nome nem exclui repositório privado.
- A amostra da Play Store encontrou o homônimo Liberta Play, de educação financeira. A amostra não determina conflito ou disponibilidade.
- A busca por radical/classe no INPI não foi concluída. A disponibilidade jurídica permanece em aberto; não se alterou o nome aprovado.
- Identificador local: `br.com.gouveatech.liberta`.
- Estrutura de release, assinatura, checksum e atualização está documentada, mas nenhum repositório ou APK foi publicado.

## 7. Auditoria, autoria e ambiente

A varredura integral GouveaTech Code Audit 1.1.0 analisou 127 arquivos e ignorou 39 binários. Encontrou dois INFO de BOM UTF-8 nos scripts PowerShell da Missão 011 e 012; BOM é necessário para Windows PowerShell 5 ler textos acentuados. Não houve achados CRITICAL/HIGH/MEDIUM/LOW. A varredura dos 27 arquivos alterados encontrou somente o mesmo INFO do BOM em `tools/mission012-avd.ps1`.

O `git-meta --range HEAD` verificou os 15 commits anteriores sem achados de autoria. `guard.py status` confirmou `commit-msg`, `pre-commit` e `pre-push` ativos; `core.hooksPath` não está definido. A busca final por padrões de chaves, senhas e segredos hardcoded não encontrou correspondências.

**Propriedade/ACL:** identidade do processo e proprietário NTFS dos diretórios e artefatos novos conferidos foram `LAB-ADAG\\User`. Não foram alterados ACLs, proprietário, configuração global do Git ou identidade de commit.

## 8. Impedimentos objetivos ao lançamento

1. Criar e custodiar chave exclusiva de produção fora do Git; assinar e verificar o APK release final.
2. Aprovar a licença do código próprio, avisos de terceiros e política de privacidade; publicar política estável e informar controlador/canal LGPD.
3. Definir canal de apoio técnico e segurança monitorado pelo projeto.
4. Completar busca de marca por radical/classe no INPI/TMview e análise jurídica de nome/lista.
5. Fazer revisão independente de segurança e declarar corretamente `VpnService`, dados e FGS à Play; aprovação da loja não é presumida.
6. Executar ensaio real de 24 horas da administração delegada; os testes da missão usaram relógio simulado e não substituem espera real.
7. Homologar em hardware real: Samsung/OEM, TalkBack, acessibilidade, bateria, troca Wi-Fi/dados, reboot e recuperação.
8. Avaliar limitações de DoH/DoT/TCP/DNS fixo/IP direto e não prometer cobertura acima do que foi testado.

## 9. Fechamento

O candidato local concluiu os builds debug e release unsigned, 65 testes JVM/Robolectric, lint release, smoke final nos AVDs API 35 e 36, os 17 ciclos de reboot M012 e o soak API 36 de oito horas. Somados aos três ciclos registrados na Missão 011, o histórico homologado nesta entrega contém 20 ciclos. A matriz de limitações e os impedimentos objetivos ao lançamento estão nas seções anteriores. O commit é local; nenhum repositório ou APK foi publicado.
