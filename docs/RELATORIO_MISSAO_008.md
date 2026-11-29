# Relatório técnico — Missão 008

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`)  
**Data:** 29/11/2026  
**Commit-base:** `59febd5`  
**Dispositivo:** Samsung SM-A155M, Android 16 / API 36  
**Distribuição:** privada; nenhum push ou publicação realizado.

## Resumo

- A divergência de assinatura ocorreu porque um build debug foi compilado sem definir `ANDROID_USER_HOME`. Esse build usou o keystore debug padrão do perfil do Windows; o app instalado foi assinado pela chave privada local em `.android-user/debug.keystore`. O Android recusou apenas a atualização incompatível. Não houve desinstalação nem limpeza dos dados.
- A chave local que corresponde à instalação homologada está disponível e foi preservada. Os builds de atualização agora documentam `ANDROID_USER_HOME` como obrigatório.
- O erro antigo do Chrome não pôde ser reproduzido de forma conclusiva: o operador relatou que a navegação fora da VPN terminou em URL diferente de `example.org`, e a PoC não guarda histórico ou log de consultas.
- A revisão encontrou uma causa técnica capaz de prolongar falhas DNS: o prazo de 2 s era reiniciado para cada servidor upstream, e o loop da interface VPN esperava cada encaminhamento terminar antes de ler a próxima consulta. O encaminhador agora divide um único orçamento máximo de 2 s entre os DNS upstreams e usa fallback dentro desse orçamento.
- Na repetição física antes da atualização do APK, `example.org` resolveu e `example.com` foi bloqueado em 3/3 tentativas. Após atualizar, `example.org` abriu no Chrome com a barra mostrando o endereço exato e o conteúdo reservado; o Chrome permaneceu carregando em `example.com`, embora o resolvedor do sistema retornasse `unknown host`. A suíte automatizada, incluindo dois testes de encaminhamento/fallback, passou em 44/44.
- No ensaio de reinicialização desta missão, a preferência Always-on persistiu e o Android iniciou o serviço em primeiro plano com `tun0` ativo. A primeira consulta `example.org`, feita logo após a reconexão ADB, falhou; uma nova consulta quatro segundos depois resolveu em 605,7 ms, e `example.com` permaneceu sem resolução. O Chrome foi aberto com a URL exata `example.org`; o teste não inspecionou o conteúdo da página nesta repetição. O resultado comprova persistência e retomada do túnel, mas a falha inicial de DNS deixa a retomada integral como parcial.

## Assinatura e instalação

O APK reconstruído na Missão 007 sem o perfil local `.android-user` foi assinado pelo keystore padrão `C:\Users\User\.android\debug.keystore`, certificado SHA-256 `151D6D14EA84C2935242A452F20EAC13BB65EA91820A4262CE03C5951ED34C70`. A instalação privada do Samsung usa a chave debug em `.android-user/debug.keystore`, certificado SHA-256 `CA9FB8A5EEE795148EF094D67EB51584472B7363EE0B5B08CE9DBC5F33B488C4`. O erro `INSTALL_FAILED_UPDATE_INCOMPATIBLE` ocorreu porque esses certificados não correspondem.

O keystore `.android-user/debug.keystore` continua local e ignorado pelo Git. O APK final foi verificado com `apksigner verify --print-certs`. `adb install -r` atualizou a versão instalada: `firstInstallTime` permaneceu em `09:33:24`, `lastUpdateTime` avançou para `12:05:39`, o hash do `base.apk` instalado corresponde ao arquivo de build e os dados da pessoa de confiança continuaram configurados. Não houve desinstalação nem limpeza de dados. O README agora exige reutilizar o mesmo `ANDROID_USER_HOME` para builds privados destinados a atualizar esse aparelho.

### Estratégia para release

Ainda não foi criada chave de produção. Antes de qualquer distribuição, a GouveaTech deve gerar uma chave exclusiva de release, separar a chave de upload da chave de assinatura do app caso use Play App Signing, guardar segredos em cofre/serviço de chaves controlado com acesso mínimo e backups criptografados, registrar certificados públicos e procedimento de recuperação, e validar a cadeia de assinatura em um pipeline de release. Nenhuma chave privada ou senha deve entrar no Git. A documentação oficial do Android exige APK assinado e descreve a gestão de chave e Play App Signing: [Assinar seu app](https://developer.android.com/studio/publish/app-signing).

## Diagnóstico de DNS e alterações

O serviço encaminhava DNS de forma síncrona no único leitor do TUN. Para cada servidor upstream, o código iniciava um novo timeout de 2 s; portanto, com `n` resolvedores sem resposta, uma consulta podia bloquear esse leitor por aproximadamente `n × 2 s`. Navegadores também podem repetir consultas, ampliando o tempo percebido. A evidência explica uma fragilidade do código, mas não comprova a causa única do timeout histórico, pois não houve captura de consultas e não foi registrada a URL correta no teste off-VPN.

A alteração introduz `DnsUpstreamForwarder`, com prazo total único e divisão do tempo restante entre os resolvedores. Exceções continuam sem gravar domínio ou payload. Se todos os upstreams falharem, a consulta recebe SERVFAIL; o filtro mantém NXDOMAIN para os domínios bloqueados. O loop ainda processa uma consulta encaminhada por vez, limitado agora ao prazo total de 2 s; alta latência recorrente e retries do navegador ainda precisam de ensaio prolongado.

A atualização de estado de rede também foi movida para uma thread de callback própria. Isso evita consultar propriedades síncronas da rede diretamente dentro de `onAvailable`, onde a [documentação Android sobre estado e callbacks de rede](https://developer.android.com/develop/connectivity/network-ops/reading-network-state) aponta uma condição de corrida. Quando a rede atual é perdida, o serviço prefere a rede física atualmente padrão se ela estiver entre as candidatas; caso o próprio app veja sua VPN como rede padrão ou não haja candidata correspondente, mantém o fallback entre redes físicas elegíveis. O serviço continua vinculando o socket DNS à rede física escolhida e informando a rede subjacente à VPN, conforme a [referência oficial de `VpnService`](https://developer.android.com/reference/android/net/VpnService). Essa seleção precisa de nova validação física durante alternância de Wi-Fi e dados móveis.

## Resultados

| Verificação | Resultado | Estado |
|---|---|---|
| `example.org` com VPN ativa no Samsung | Antes da atualização: 3/3 consultas DNS/ping responderam (75,8 ms, 372,8 ms e 127,6 ms). Após a atualização: ping respondeu em 642,5 ms e a página reservada abriu no Chrome com a URL exata. | Aprovado nesta amostra |
| `example.com` reservado para bloqueio | Antes da atualização: 3/3 consultas retornaram `unknown host`. Após a atualização, a consulta do sistema também retornou `unknown host`, depois de aproximadamente 10 s. | Bloqueio DNS aprovado; latência do resolvedor precisa de mais ensaio |
| Chrome em `example.org` | URL exata e página de documentação carregadas após a atualização, com VPN ativa. | Aprovado |
| Chrome em `example.com` | Com VPN ativa, a barra mostrava `example.com`, mas a tela permaneceu carregando durante a observação (mais de 16 s); não foi capturada mensagem final do navegador. | Parcial; não declarar aceitação integral do navegador |
| Teste de fallback local | O primeiro DNS simulado não responde; o segundo responde dentro do orçamento comum. | Aprovado |
| Teste de timeout total | Três servidores UDP simulados sem resposta compartilham o limite configurado. | Aprovado |
| JUnit completo | 44 testes, 0 falhas, 0 erros, 0 ignorados. `BUILD SUCCESSFUL`, execução integral com `--rerun-tasks`. | Aprovado |
| Build APK debug | `BUILD SUCCESSFUL`; 6.321.025 bytes; SHA-256 `612E81454F1D8BC2B446A2D8650FFEED13F6D0AEA36D04BDA69159FF4E21259B`; assinatura v2 válida, certificado SHA-256 `CA9FB8A5EEE795148EF094D67EB51584472B7363EE0B5B08CE9DBC5F33B488C4`; `versionCode 4`, `versionName 0.4.0-poc`. | Aprovado |
| Instalação atualizada no Samsung | Atualização sobre a instalação existente; `firstInstallTime` preservado, `lastUpdateTime` avançado, hash instalado idêntico ao APK de build e dados da pessoa de confiança mantidos. | Aprovado |
| Chrome após correção | Navegação permitida aprovada; domínio bloqueado retornou `unknown host` via resolvedor do sistema, mas o Chrome ficou em carregamento sem mensagem final observada. | Parcial |
| Wi-Fi/dados móveis após correção | Não repetido. Requer confirmar disponibilidade real de dados móveis e reconexão ADB, que cai quando o Wi-Fi é desligado. | Pendente |
| Always-on após reboot | A configuração persistiu; serviço em primeiro plano e `tun0` ativos após reinício. `example.org` falhou na primeira consulta e resolveu na consulta seguinte (605,7 ms); `example.com` retornou `unknown host`. Lockdown ficou desligado. | Parcial: falha DNS inicial após boot |
| TalkBack | Pendente; requer interação física para ativar e navegar sem prejudicar o controle do telefone. | Pendente |
| Bateria/estabilidade de 8 h e desativação real de 24 h | Não iniciados. Necessitam a VPN ativa por período prolongado no aparelho pessoal, com autorização expressa antes de começar. | Pendente |

Os resultados de shell não substituem teste de navegação no Chrome. Nenhuma plataforma real de apostas foi aberta, não houve transação, e nenhuma configuração de dados pessoais foi lida. Para o ensaio de reinicialização, Always-on foi ativado voluntariamente e Lockdown permaneceu desligado. Ao encerrar, Always-on foi desativado nas configurações oficiais do Android; `tun0` ficou ausente, Always-on retornou `null`, Lockdown permaneceu `0`, e `example.org` resolveu normalmente fora da VPN (108 ms). Arquivos temporários de captura criados para verificar a tela foram removidos do aparelho e do diretório temporário local. A preferência do PIN da pessoa de confiança permaneceu presente; o segredo não foi lido nem transmitido.

## Auditoria de conteúdo e hooks

O `gtaudit scan --changed` examinou os seis arquivos alterados e não encontrou ocorrências. O `git-guard status` confirmou `commit-msg`, `pre-commit` e `pre-push` como `ok`; `core.hooksPath` não está sobrescrito. A configuração Git local corresponde à identidade autorizada Angelo Gouvea. O commit local será validado separadamente quanto à autoria após sua criação.

## Ambiente e reprodução

O Gradle inicial tentou abrir o lock padrão em `C:\Users\User\.gradle` e recebeu `Acesso negado`; não foram alteradas ACLs nem propriedades. A execução subsequente usou o cache de Gradle existente e gravável em `.gradle-home`, mais `JAVA_TOOL_OPTIONS` para colocar o lock do Robolectric nesse diretório e ler o repositório Maven já existente. Os avisos não fatais incluíram versão XML do SDK superior à suportada pelo parser instalado, e chamadas legadas do Robolectric/JDK 25.

Em PowerShell, para reproduzir o build neste host sem depender do `PATH` do `adb`:

```powershell
$env:ANDROID_HOME = 'C:\caminho\para\Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $PWD '.android-user'
$env:GRADLE_USER_HOME = Join-Path $PWD '.gradle-home'
$env:JAVA_TOOL_OPTIONS = "-Duser.home=$(Join-Path $PWD '.gradle-home') -Dmaven.repo.local=C:\Users\User\.m2\repository"
.\gradlew.bat --no-daemon '-Pkotlin.compiler.execution.strategy=in-process' :app:testDebugUnitTest :app:assembleDebug
```

`JAVA_TOOL_OPTIONS` e o caminho Maven acima foram necessários neste host devido ao bloqueio de escrita em `C:\Users\User\.gradle` e no lock padrão do Robolectric; o repositório Maven já existente foi apenas lido. Em uma máquina com diretórios de cache graváveis, esses redirecionamentos não são necessários. Não copie o keystore para outro host sem procedimento de gestão de segredo.

## Pendências para concluir a homologação

1. Repetir a verificação de carregamento bloqueado no Chrome com observação suficiente para capturar a mensagem final, sem abrir sites reais de apostas.
2. Fazer ensaios físicos de troca Wi-Fi/dados e TalkBack quando houver disponibilidade do operador. O ensaio curto de reboot Always-on foi feito, com a falha DNS inicial registrada acima.
3. A estabilidade/bateria por 8 h e a solicitação de desativação real de 24 h não foram iniciadas; a VPN não ficará ativa por período prolongado sem autorização expressa do operador.
