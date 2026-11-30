# Relatório técnico — Missão 013

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`)<br>
**Data:** 30/11/2026<br>
**Base:** `9dfdd8ffe9dfe0e972f21e7198f3a6d74e060961`<br>
**Ambiente:** Windows 11, JDK 25, Android Gradle Plugin 9.0.1, Android SDK/Build Tools 36.0.0, `minSdk 24`, `targetSdk 36`.

## 1. Parecer

O candidato local foi consolidado para validação: wrapper Gradle atualizado, script de build ajustado e regressão completa verde. A homologação física começou: o APK `0.5.0-rc.1` foi instalado por atualização preservando o pacote existente, e a filtragem DNS foi validada no Wi-Fi. O ciclo real de 24 horas da administração delegada está em andamento. Não está pronto para distribuição pública. Faltam comprovação de navegação HTTP/HTTPS, acessibilidade, redes móveis, reboot, conclusão do ciclo, assinatura de produção e aprovação institucional/jurídica dos documentos de licença e privacidade.

Nenhum APK ou repositório foi publicado. A sessão ADB foi encerrada após a atualização e as verificações; nenhuma configuração de segurança foi alterada.

## 2. Alterações técnicas

- Atualizado o Gradle Wrapper de 9.1.0 para 9.9.3. O ZIP da distribuição está fixado pelo SHA-256 oficial `4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b`; o JAR do wrapper corresponde ao SHA-256 publicado `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8`.
- Atualizados os hashes de verificação para os artefatos Kotlin que passaram a ser resolvidos pelo Gradle 9.9.3. A verificação de metadados Gradle continua habilitada.
- Substituída a declaração delegada `tasks.registering` por `tasks.register<Copy>("prepareRobolectricSdk")`, preservando o nome e o comportamento da tarefa. Isso removeu a depreciação do código de build do projeto.
- O comando `help --warning-mode all --stacktrace` ainda identifica depreciações provenientes dos plugins Android/Kotlin (`com.android.build.gradle...` e `org.jetbrains.kotlin.gradle...`), incluindo APIs anunciadas para remoção no Gradle 10/11. Não são chamadas do código do LIBERTA; registrar e atualizar os plugins após validação de compatibilidade, antes de adotar Gradle 10.

## 3. Build e testes

Executado com as pastas de cache e AVD do LIBERTA; o SDK existente em `qr-studio-android/.android-sdk` foi usado como fonte local, sem alteração. O comando repetiu as tarefas do build após as mudanças.

| Verificação | Resultado |
|---|---|
| `:app:testDebugUnitTest` | **65 aprovados, 0 falhas, 0 ignorados** |
| `:app:assembleDebug` | **Aprovado** |
| `:app:assembleRelease` | **Aprovado, APK não assinado** |
| `:app:lintRelease` | **Aprovado, sem erros; 74 avisos** |
| Execução combinada | **BUILD SUCCESSFUL; 97 tarefas** |

Avisos não bloqueantes do ambiente: o Android SDK contém metadados XML v4 enquanto parte das ferramentas instaladas declara suporte até v3; o Android tooling não conseguiu gravar analytics em `C:\Users\User\.android`; o Gradle informou que o daemon pode reiniciar ao atingir o limite local de metaspace. Nenhuma permissão foi alterada. O build e os testes terminaram com sucesso.

## 4. APKs locais

| Arquivo | Tamanho | SHA-256 | Assinatura |
|---|---:|---|---|
| `app/build/outputs/apk/debug/app-debug.apk` | 7.272.105 bytes | `A470934384CF35E1CB263E55E18A0479B911894B3F9F313CABFC30D9EA266853` | Debug válido; certificado SHA-256 `ca9fb8a5eee795148ef094d67eb51584472b7363ee0b5b08ce9dbc5f33b488c4` |
| `app/build/outputs/apk/release/app-release-unsigned.apk` | 1.756.249 bytes | `B8B643E58135A8871BC6158CE9D6955893A7B7E9F191D11444CE4B45E533AFC9` | **Sem assinatura**, não instalar como release final |

O `apksigner` confirmou a assinatura debug. A verificação do APK release falha como esperado por não haver assinatura. Não existe keystore de produção neste checkout, e as quatro variáveis `LIBERTA_RELEASE_*` estão ausentes. Nenhuma chave foi criada, copiada ou versionada.

## 5. Classificação dos avisos Lint

O relatório de referência tinha 75 avisos. A atualização do wrapper resolveu o aviso de versão do Gradle; restaram 74:

| ID | Qtde. | Classificação e decisão |
|---|---:|---|
| `UnusedAttribute` | 25 | `android:accessibilityHeading` só é reconhecido a partir da API 28; em API 24–27, a semântica de cabeçalho pode não chegar ao TalkBack. Mantido para API 28+; registrar como limitação de acessibilidade a validar e resolver antes de declarar suporte pleno às APIs antigas. |
| `UseKtx` | 19 | Sugestões de estilo Kotlin para APIs existentes; não demonstram defeito funcional. Mantidas sem refatoração. |
| `Overdraw` | 11 | Camadas de fundo redundantes de layout/tema; possível custo visual/performance pequeno, sem defeito de estabilidade comprovado. Não alterado por ser ajuste de apresentação. |
| `ApplySharedPref` | 7 | Escritas síncronas no armazenamento da administração delegada. Preservadas para confirmar persistência de PIN, bloqueio de tentativas e prazo antes de avançar o fluxo; há risco de I/O breve na UI em armazenamento lento. Uma migração assíncrona exige desenho de persistência e testes próprios. |
| `UnusedResources` | 4 | Recursos sem referência estática aparente; não removidos sem necessidade funcional comprovada. |
| `UseCompoundDrawables` | 3 | Sugestões de composição de elementos de interface, sem efeito de segurança ou estabilidade. |
| `RtlSymmetry` | 2 | Ajustes de espaçamento para idiomas RTL; não alterados nesta versão em português/inglês LTR. |
| `CustomSplashScreen` | 1 | Tela de abertura de marca existente, usando a API SplashScreen; mantida para preservar a identidade aprovada. |
| `GradleDependency` | 1 | O Lint informa Core KTX 1.17.0 → 1.19.1. O aviso é de disponibilidade de versão, sem falha ou correção de segurança identificada neste diagnóstico; atualização isolada foi adiada para evitar alteração de dependência sem regressão demonstrada. |
| `Typos` | 1 | Falso positivo: “momento” é palavra correta em português. |
| **Total restante** | **74** | Nenhum é erro Lint. |

## 6. Documentação, apoio e distribuição

Já existem `README.md`, `README.en.md`, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `docs/INSTALACAO.md`, `docs/LIMITACOES.md`, `docs/DISTRIBUICAO.md`, `docs/ASSINATURA_RELEASE.md`, `docs/LICENCA_MIT_MINUTA.md` e `docs/PRIVACIDADE_MINUTA.md`.

- A licença MIT permanece minuta; não foi criado `LICENSE` definitivo sem aprovação do titular.
- A política de privacidade permanece minuta. Faltam identificação aprovada do controlador/responsável, canal LGPD, processo de atendimento a titulares, URL pública estável e revisão jurídica. Esses dados não foram inventados.
- Os canais mostrados pela tela de ajuda foram conferidos em fontes oficiais em 30/11/2026: o Ministério da Saúde mantém o serviço “Não Aposte Sua Saúde” pelo Meu SUS Digital e orienta também a procura por UBS/CAPS; o CVV confirma atendimento emocional gratuito pelo 188, 24 h. O texto do app separa o CVV de tratamento clínico e orienta urgência a UPA/SAMU. Fontes: [Ministério da Saúde — serviço para jogos e apostas](https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude), [Ministério da Saúde — acesso ao teleatendimento](https://www.gov.br/saude/pt-br/assuntos/noticias/2026/novembro/ministerio-da-saude-facilita-acesso-ao-teleatendimento-de-saude-mental-no-meu-sus-digital/), [CVV — Ligue 188](https://cvv.org.br/ligue-188-3/).
- O Git local não tem remote configurado. Nenhum push, tag, release ou publicação foi executado.

## 7. Homologação física e ensaios herdados

Os testes físicos foram autorizados pelo operador. O ADB Wi-Fi foi recuperado temporariamente após o operador desconectar o LIBERTA para expor a interface WLAN; a atualização, os probes DNS e o início do ciclo real de 24 horas foram executados. A homologação de navegador e acessibilidade e os ensaios de rede móvel e reboot permanecem **pendentes ou inconclusivos** conforme detalhado abaixo.

### Diagnóstico e conexão ADB sem fio

- O PC está em `192.168.0.196/24`. Com a VPN ativa, mDNS não encontrou serviço ADB e o endereço de túnel `10.111.0.2:35359` expirou sem resposta.
- Após o operador desligar temporariamente a proteção, o endpoint Wi-Fi informado `192.168.0.114:35359` conectou. `adb devices -l` identificou `SM-A155M`, Android 16/API 36. A sondagem ampla anterior foi interrompida e não foi usada como evidência.
- Não foi necessária conexão USB. O perfil do Android continuou configurado com Always-on para `br.com.gouveatech.liberta` e Lockdown desligado; após a atualização, o serviço voltou a estabelecer o túnel. Não alterei essas opções.
- A primeira leitura do estado do usuário retornou `deviceLocked=1`; após a correção do operador, a verificação seguinte retornou `deviceLocked=0` e a tela estava acessível. Não houve tentativa de contornar bloqueio de tela.

### Homologação física executada em 30/11/2026

- O app instalado era `0.4.0-poc`/versionCode 4. Antes da atualização, os APKs instalado e local foram comparados e tinham o mesmo certificado debug SHA-256 `ca9fb8a5eee795148ef094d67eb51584472b7363ee0b5b08ce9dbc5f33b488c4`.
- Instalado `0.5.0-rc.1`/versionCode 5 com `adb install -r`; o resultado foi `Success`. `firstInstallTime` permaneceu `2026-11-29 09:33:24`, não foi usado `uninstall` e nenhum comando de limpeza de dados foi executado.
- Após abrir o app, a interface indicou proteção ativa, o serviço VPN estava em primeiro plano, e o diagnóstico do Android mostrou transporte VPN e uma interface de túnel. Always-on estava configurado para LIBERTA; Lockdown permaneceu desligado.
- Probes DNS pelo resolvedor do aparelho: `example.org` resolveu; o domínio de teste `blocked.example` não resolveu. São resultados de DNS local via Wi-Fi, não prova de navegação HTTP/HTTPS no navegador.
- Chrome foi aberto em aba anônima e recebeu `https://example.org` e `http://example.org`. A barra exibiu `example.org`, mas a captura de tela e a árvore de acessibilidade não mostraram o conteúdo da página nem um resultado de carregamento verificável. HTTP/HTTPS ficam **inconclusivos**, sem aprovação presumida.
- TalkBack, ampliação de fontes, alternância Wi-Fi/dados móveis, reboot, persistência após reboot e testes completos do PIN não foram validados nesta rodada. Nenhuma configuração de acessibilidade ou rede foi alterada.
- O pedido real de desativação foi iniciado pela interface às **08:49 BRT de 30/11/2026**. A tela mostrou 24 h restantes e previsão de liberação em **01/12/2026 às 08:49 BRT**. Após voltar à tela principal, o banner continuou presente com cerca de 23 h 55 min restantes e a proteção indicada como ativa; o túnel continuava estabelecido. O ciclo permanece **em andamento**, sem resultado final ainda.
- Não foi feito ensaio prolongado de bateria/estabilidade física.

Os resultados virtuais anteriores (20 ciclos de reboot e 8 horas no AVD, relatório da Missão 012) são herdados e não foram repetidos integralmente, conforme solicitado. Eles não substituem homologação Samsung/OEM, consumo de bateria real ou handover de rede celular.

## 8. Matriz final

| Requisito | Estado |
|---|---|
| Atualizar toolchain Gradle e verificar checksum | **Concluído** |
| Regressão automatizada e builds Gradle | **Concluído — 65 testes; debug e release unsigned** |
| APK de produção assinado e checksum | **Bloqueado — depende de keystore externo aprovado e credenciais protegidas** |
| Homologação física no Samsung | **Parcial — atualização e DNS local aprovados; resultado HTTP/HTTPS inconclusivo; acessibilidade, rede móvel e reboot pendentes** |
| Ciclo real de 24 horas | **Em andamento — iniciado 30/11/2026 às 08:49 BRT; previsão de término 01/12/2026 às 08:49 BRT** |
| 74 avisos Lint classificados | **Concluído — sem erros; limitações descritas acima** |
| Licença e política definitivas | **Pendente — aprovação institucional/jurídica e informações do controlador/canal** |
| Publicação GitHub/site | **Não executada; aguarda aprovação final** |

## 9. Integridade e arquivos alterados

Alterados nesta missão:

- `app/build.gradle.kts`
- `gradle/verification-metadata.xml`
- `gradle/wrapper/gradle-wrapper.jar`
- `gradle/wrapper/gradle-wrapper.properties`
- `gradlew`
- `gradlew.bat`
- `docs/RELATORIO_MISSAO_013.md`

Identidade efetiva e proprietário NTFS observados nos diretórios de projeto, `docs/` e `app/build/`: `LAB-ADAG\User`. Nenhuma ACL, propriedade ou configuração global do Git foi alterada.

GouveaTech Code Audit 1.1.0, somente leitura:

- `scan`: 128 arquivos, 39 binários ignorados, sem achados LOW ou superiores; dois INFO de BOM UTF-8 nos scripts PowerShell de relatórios anteriores.
- `scan --changed`: um arquivo rastreado (este relatório), nenhum achado.
- `git-meta --range HEAD`: 19 commits no histórico local antes do commit final deste relatório, zero achados de autoria.
- `guard.py status`: hooks `commit-msg`, `pre-commit` e `pre-push` ativos; `core.hooksPath` não definido.

O relatório desta missão foi incluído na varredura integral. O repositório permanece sem remote configurado; a verificação de autoria cobriu o histórico local disponível.

## 10. Referências técnicas consultadas

- [Notas oficiais Gradle 9.9.3](https://docs.gradle.org/9.9.3/release-notes.html) — correções de segurança e atualização recomendada.
- [Checksums oficiais das distribuições e wrapper JAR](https://gradle.org/release-checksums/).
- [Compatibilidade oficial do Android Gradle Plugin](https://developer.android.com/build/releases/about-agp) — Gradle mínimo exigido por versão AGP.
- [Notas oficiais AndroidX Core](https://developer.android.com/jetpack/androidx/releases/core) — Core KTX 1.19.1.

## 11. Fechamento documental solicitado em 30/11/2026

O Samsung não foi acessado nesta etapa. O ciclo real de reflexão começou em 30/11/2026 às 08:49 BRT e segue sem verificação final; não inferir conclusão nem alterar o estado da VPN. Permanecem as pendências físicas da seção 7 e da matriz acima.

### Minutas para aprovação

- `docs/LICENCA_MIT_MINUTA.md` agora contém o texto MIT integral e a decisão de escopo. Está pendente aprovação do titular, ano e arquivos abrangidos. A minuta destaca que a MIT permite venda e não obriga terceiros a manter derivados gratuitos ou sem anúncios; isso não altera a promessa de distribuição oficial do LIBERTA.
- `docs/PRIVACIDADE_MINUTA.md` agora descreve o tratamento observado no candidato 0.5.0-rc.1, os dados locais, o processamento transitório DNS, terceiros, retenção, exclusão, limitações e direitos. Razão social/titular, canal LGPD, base legal, público etário, URL e revisão jurídica continuam pendentes; campos não foram inventados.
- `docs/ASSINATURA_RELEASE.md` formaliza a proposta de custódia e um procedimento ainda não executado. A chave de produção não foi gerada e nenhum segredo foi criado ou copiado.

### Proposta de custódia

Destino mestre proposto: cofre corporativo oficial de segredos da GouveaTech, registro `LIBERTA / Produção / Assinatura Android`. Cópia temporária de build candidata: `%LOCALAPPDATA%\GouveaTech\Secrets\LIBERTA\liberta-release.p12`. Backup cifrado candidato: `G:\CAPIVARA\Backups\GouveaTech\LIBERTA\Release\liberta-release.p12.enc`.

O cofre e os diretórios candidatos não foram provisionados. A consulta `manage-bde -status` para C: e G: retornou acesso negado por falta de privilégio administrativo; não se confirmou criptografia de volume nem separação física do backup. `D:\seguro\liberta`, citado no procedimento anterior, não existe. Nenhuma permissão, ACL, criptografia, configuração Git, unidade G: ou backup foi alterado. Não usar os caminhos de arquivo até as condições de criptografia, sincronização, acesso e recuperação serem verificadas e aprovadas.

### Execução e integridade

Não foram repetidos build, testes, auditorias integrais nem ensaios já aprovados. As mudanças desta etapa são somente documentais; nenhuma publicação ou acesso ao Samsung ocorreu. A verificação de conteúdo deve limitar-se aos arquivos alterados antes de eventual commit local, sem repetir a auditoria integral anterior.
