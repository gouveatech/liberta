# Relatório de homologação — Missão 009

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`)  
**Data:** 29/11/2026  
**Commit-base:** `765f166`  
**Dispositivo-alvo:** Samsung SM-A155M, Android 16 / API 36  
**Distribuição:** local; sem publicação ou push.

## Resumo

A evidência física da Missão 008 foi uma falha única de resolução para `example.org` após a reinicialização, seguida de sucesso cerca de quatro segundos depois (605,7 ms). `example.com` continuou sem resolução. A consulta de estado feita depois mostrou Wi-Fi como rede padrão validada, com DNS do roteador `192.168.0.1` e um endereço link-local IPv6; esse retrato posterior não comprova que os mesmos servidores já estivessem prontos no instante da primeira falha. O app não guarda consultas, destinos ou histórico e não houve captura de pacotes, portanto a causa física exata não pode ser afirmada.

A revisão do código encontrou uma janela real de inicialização: o serviço estabelecia o TUN e só depois carregava a lista local de 9.703 domínios e criava o socket DNS protegido. Como `Builder.establish()` cria a interface e começa a encaminhar o tráfego, consultas DNS que chegassem nesse intervalo podiam aguardar enquanto ainda não havia leitor pronto. O código foi alterado para carregar e validar a base e preparar o socket em uma thread de fundo antes de estabelecer o TUN. A referência oficial descreve o início do roteamento pelo TUN após `establish()` e o ciclo de Always-on iniciado pelo sistema no boot ([guia de VPN do Android](https://developer.android.com/develop/connectivity/vpn), [referência `VpnService`](https://developer.android.com/reference/android/net/VpnService)).

A janela de código foi corrigida; isso reduz uma causa plausível, mas não prova retrospectivamente que ela causou a falha física observada. Também foi adicionada uma retransmissão UDP ao mesmo servidor caso a primeira consulta não receba resposta. O retry ocorre dentro da mesma parcela de tempo daquele servidor e mantém o prazo total de 2 segundos por consulta.

## Alterações

- `FilterVpnService.kt`: leitura, validação e criação de `DomainFilter` fora da thread principal e antes de criar o TUN; socket DNS protegido e vinculado à rede física selecionada também preparado antes do TUN; ciclo de setup e leitura executado em uma única thread de fundo. Registro/remoção de callback sincronizados com encerramento do serviço para evitar deixar callback ou TUN órfão ao cancelar o início.
- `DnsUpstreamForwarder.kt`: retransmite uma vez a mesma consulta UDP para o upstream atual quando a primeira tentativa expira; fallback para outros DNS continua respeitando o orçamento total compartilhado. Não registra domínio nem payload.
- `DnsUpstreamForwarderTest.kt`: novo servidor UDP falso descarta o primeiro pedido e responde ao segundo; verifica que o retry chega ao mesmo upstream, a resposta corresponde à consulta e o prazo compartilhado é respeitado.
- `RELATORIO_MISSAO_008.md`: corrigido o estado da validação de autoria do commit `765f166`.
- `RELATORIO_TECNICO.md`: ligação para este relatório.

A seleção de redes continua usando `NET_CAPABILITY_INTERNET` e `NET_CAPABILITY_NOT_VPN`, propriedades recebidas pelos callbacks e DNS de `LinkProperties`. Não foi exigido `NET_CAPABILITY_VALIDATED`: redes com portal cativo podem ainda precisar de DNS antes da validação, e tornar esse requisito obrigatório poderia impedir a conectividade de entrada. O callback continua aplicando a rede subjacente vinculada ao socket conforme a referência oficial de [`setUnderlyingNetworks`](https://developer.android.com/reference/android/net/VpnService#setUnderlyingNetworks(android.net.Network%5B%5D)). Essa decisão preserva acesso a portais, mas não garante que um upstream recém-conectado já responda a pacotes.

## Build e testes automatizados

| Verificação | Resultado | Estado |
|---|---|---|
| JUnit `:app:testDebugUnitTest` | 45 testes; 0 falhas, 0 erros, 0 ignorados. Inclui a retransmissão simulada no mesmo upstream. | Aprovado |
| Build `:app:assembleDebug` | `BUILD SUCCESSFUL`, execução com `--rerun-tasks`. | Aprovado |
| APK debug | 6.322.545 bytes; SHA-256 `F8060ABF0A82698B85188A800749B4388D81F4A993253ED02747DE15874415A2`. | Gerado |
| Assinatura do APK | `apksigner verify`: esquema v2 válido; certificado debug SHA-256 `CA9FB8A5EEE795148EF094D67EB51584472B7363EE0B5B08CE9DBC5F33B488C4`, igual ao certificado privado de homologação da Missão 008. `versionCode=4`, `versionName=0.4.0-poc`. | Aprovado |

O APK está em `app/build/outputs/apk/debug/app-debug.apk`. Reproduzir usando o mesmo `ANDROID_USER_HOME` privado documentado no README e na Missão 008; não compartilhar nem adicionar o keystore ao Git.

## Auditoria de conteúdo e hooks

O `gtaudit scan --changed` examinou seis arquivos e não encontrou ocorrências. `git-guard status` confirmou `commit-msg`, `pre-commit` e `pre-push` como `ok`; `core.hooksPath` não está sobrescrito. A identidade local de commit continua configurada como Angelo Gouvea, conforme a política GouveaTech. O commit local resultante desta missão foi validado por `gtaudit git-meta` após sua criação: um commit, zero achados de autoria.

## Homologação física e bateria

O ADB não estava conectado no início; depois, o operador forneceu um endpoint de Depuração sem fio e o APK foi instalado no Samsung com `adb install -r`, sem desinstalar nem apagar dados. A versão instalada foi conferida como `versionCode=4` / `0.4.0-poc`, e o SHA-256 do `base.apk` no telefone coincidiu com o APK local. A homologação física abaixo é parcial. Na retomada, o ADB inicialmente não estava no PATH nem nos locais usuais; o Platform-Tools oficial foi usado temporariamente em `C:\tmp` sem alterar o repositório ou o PATH global. TalkBack foi desativado pela tela oficial e a escala original `0,9` foi confirmada. Para o ensaio de boot, foi habilitado somente Always-on do perfil LIBERTA e mantido Lockdown desligado. O reboot foi enviado; depois, a porta ADB antiga `33625` recusou conexões, não foram anunciados serviços mDNS e o operador relatou que só via o endereço da VPN. O host ainda respondeu a ping em `192.168.0.114`, mas não foi possível obter logs pós-boot.

| Ensaio | Estado | Limite atual |
|---|---|---|
| Atualização do APK | Aprovado | Atualização `-r` preservou dados; hash do pacote instalado coincidiu com o APK gerado. Não houve desinstalação. |
| Ativação da VPN e navegação permitida | Aprovado parcialmente | `tun0` e serviço em primeiro plano foram observados. `example.org` resolveu por ping (7,92 ms) e abriu no Chrome com a URL reservada visível. É uma amostra curta, não uma medida de estabilidade prolongada. |
| Bloqueio de `example.com` | Aprovado | A resolução retornou `unknown host`; no Chrome, após cerca de 35 s, a mensagem terminal foi “Não foi possível encontrar o endereço IP do servidor de example.com. DNS_PROBE_FINISHED_BAD_CONFIG”. Somente domínio reservado foi usado. |
| Ampliação de fonte | Aprovado; restauração confirmada | Com escala 1,3, textos permaneceram legíveis e a tela rolava sem corte horizontal observado. Após o teste, o valor original 0,9 foi confirmado via ADB. |
| TalkBack | Parcial | TalkBack foi ativado pelas Configurações oficiais; foco acessível e rótulos/descrições da tela do LIBERTA foram observados na árvore de acessibilidade. A narração por áudio não foi confirmada. A permissão opcional de telefone solicitada pelo Android foi negada; não foram feitas chamadas. TalkBack foi desativado pela tela oficial após o teste. |
| Alternância Wi-Fi/dados móveis | Não homologado | Wi-Fi foi validado. No diagnóstico, as redes móveis expostas pelo aparelho eram IMS-only, sem capacidade de Internet geral nem DNS; não se desligou Wi-Fi para evitar simular teste de dados móveis sem rede de Internet disponível. |
| Always-on e reboot com o APK atualizado | Falhou neste ensaio; causa não isolada | Always-on foi habilitado pela tela oficial do perfil LIBERTA, Lockdown permaneceu desligado e o comando de reboot foi enviado. Após o boot, o operador relatou ver somente o endereço da VPN e informou que `example.org` e `example.com` não abriram. A porta ADB antiga foi recusada e mDNS não listou serviços; não há mensagem de erro nem logs pós-boot para separar corrida DNS, indisponibilidade do upstream ou falha mais ampla. |
| Estado final/restauração do aparelho | Não confirmado | Antes do reboot, `font_scale=0,9`, TalkBack desligado, VPN ativa, Always-on ligado e Lockdown desligado foram verificados. Após o reboot, o ADB não reconectou; o estado VPN atual não pôde ser lido. Desligar Always-on e manter Lockdown desligado ao concluir. A conexão VPN pode permanecer ativa se o operador quiser continuar protegido. |
| Estabilidade de 8 h e bateria | Não iniciado | Aguardar autorização expressa para manter a VPN ativa por período prolongado. Registrar hora, nível de bateria inicial/final e consumo atribuído ao LIBERTA disponível em Configurações; não limpar estatísticas do aparelho. |
| Ciclo real de desativação de 24 h | Não iniciado | Aguardar autorização expressa. Registrar início do pedido, estado da proteção durante o prazo, fim/resultado e restauração da configuração normal. |

Os testes prolongados não foram iniciados: ainda não há autorização explícita para manter a VPN ativa por 8 h ou iniciar o ciclo de 24 h. Se autorizados, os ensaios poderão compartilhar a janela quando o ciclo de desativação começar com a proteção ativa; manter a VPN ativa não implica habilitar Lockdown. Registrar hora inicial/final e estado restaurado. ADB deve ser conectado apenas para iniciar/verificar e desconectado durante as horas em que não for necessário.

## Limitações e risco residual

- A falha pós-reboot foi reportada uma vez: ambos os domínios de teste falharam, embora `example.org` tivesse aberto antes do reinício. Não há captura nem log pós-boot; a janela em que o TUN pode iniciar antes de um upstream estar pronto é uma hipótese, não a causa comprovada.
- O retry trata perda de uma tentativa UDP, não corrige indisponibilidade prolongada, DNS privado/DoH/DoT do navegador, DNS/TCP nem falha geral do upstream. Há uma única thread de leitura do TUN e consultas continuam sequenciais.
- A solução filtra DNS convencional roteado ao TUN. Não intercepta HTTPS, não bloqueia acesso direto por IP e não inspeciona conteúdo ou histórico.
- Always-on não é substituto de administração pelo proprietário nem é prova de bloqueio sem VPN. Lockdown permaneceu desligado; Always-on foi ativado apenas para o ensaio de reboot e a restauração ainda não foi confirmada.
- A validação física no Samsung cobre atualização, DNS permitido/bloqueado antes do reboot, verificação visual de escala ampliada e parte da acessibilidade. A retomada DNS após reboot falhou no relato do operador e precisa ser diagnosticada e repetida; dados móveis com Internet, narração por TalkBack, estabilidade prolongada, bateria e estado final restaurado também continuam pendentes. Testes simulados não substituem esses ensaios físicos.

