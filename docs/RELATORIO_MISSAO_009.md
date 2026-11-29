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

O ADB não estava conectado neste início da Missão 009; `adb devices -l` não listou dispositivos e `adb mdns services` não encontrou serviços. Portanto, o APK desta missão **não foi instalado no Samsung** e os itens abaixo não foram declarados aprovados:

| Ensaio | Estado | Limite atual |
|---|---|---|
| Reboot com o código atualizado | Pendente | A Missão 008 comprovou persistência do Always-on no build anterior, mas teve uma falha DNS inicial. Exige instalar este APK e repetir no aparelho. |
| Alternância Wi-Fi/dados móveis | Pendente | Precisa confirmar disponibilidade de dados móveis e reconectar ADB após a troca. |
| TalkBack e ampliação de fontes | Pendente | Requer interação no aparelho com a versão atualizada. |
| Mensagem final do Chrome ao bloquear `example.com` | Pendente | A resolução do sistema retornou `unknown host`, mas não foi observada a mensagem terminal do navegador. Usar apenas o domínio reservado de teste. |
| Estabilidade de 8 h e bateria | Não iniciado | Aguardar autorização expressa para manter a VPN ativa por período prolongado. Registrar hora, nível de bateria inicial/final e consumo atribuído ao LIBERTA disponível em Configurações; não limpar estatísticas do aparelho. |
| Ciclo real de desativação de 24 h | Não iniciado | Aguardar autorização expressa. Registrar início do pedido, estado da proteção durante o prazo, fim/resultado e restauração da configuração normal. |

Os testes prolongados não foram iniciados nesta etapa. A solicitação da Missão 009 condiciona a VPN ativa prolongada à autorização do operador. Se autorizados, os ensaios de 8 h e de 24 h poderão compartilhar a janela quando o ciclo de desativação começar com a proteção ativa; manter a VPN ativa não implica habilitar Lockdown. Registrar hora inicial/final e estado restaurado. ADB deve ser conectado apenas para instalar/iniciar/verificar e desconectado durante as horas em que não for necessário.

## Limitações e risco residual

- A causa observada é intermitente e não foi reproduzida por uma captura de DNS, que não seria necessária nem desejável para este app. O diagnóstico combina uma falha física única com uma janela identificável no código; a associação causal permanece hipótese.
- O retry trata perda de uma tentativa UDP, não corrige indisponibilidade prolongada, DNS privado/DoH/DoT do navegador, DNS/TCP nem falha geral do upstream. Há uma única thread de leitura do TUN e consultas continuam sequenciais.
- A solução filtra DNS convencional roteado ao TUN. Não intercepta HTTPS, não bloqueia acesso direto por IP e não inspeciona conteúdo ou histórico.
- Always-on não é substituto de administração pelo proprietário nem é prova de bloqueio sem VPN; Lockdown permanece desligado nos ensaios planejados para preservar recuperação e conectividade.
- A estabilidade após a alteração precisa de nova execução física no Samsung; testes simulados não substituem Wi-Fi, dados móveis, reboot, TalkBack ou medição real de bateria.

