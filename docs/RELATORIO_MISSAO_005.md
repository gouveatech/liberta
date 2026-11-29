# Relatório técnico — Missão 005

**Projeto:** LIBERTA — bloqueador de apostas, iniciativa social da GouveaTech

**Data:** 29/11/2026

**Escopo:** independência local do repositório, identidade do app, documentação e revisão de pré-homologação.

## Resultado

- Repositório Git independente criado dentro de `gouveatech\liberta`; o repositório pai e a pasta de origem foram preservados.
- Importados somente 29 arquivos rastreados da PoC; caches, chaves debug, APKs e histórico externo não foram copiados.
- Identificador Android da cópia alterado para `br.com.gouveatech.liberta` (namespace e application ID).
- Identidade aprovada aplicada ao app e ao README. A interface continua provisória.
- Briefing UI/UX, roadmap, proveniência e este relatório adicionados.
- Fonte e licença Unlicense da lista de 9.703 domínios preservadas. A base permanece local/offline; nenhuma atualização de lista foi incorporada nesta missão.

## PIN e período de 24 horas

A revisão da implementação confirma armazenamento local do hash PBKDF2 com sal aleatório, nunca do PIN em texto. Há bloqueio progressivo após tentativas falhas e o estado do pedido é persistido em `SharedPreferences`. A política do prazo é calculada com o relógio civil do aparelho: recriar o processo mantém o pedido; avançar o relógio pode adiantar a conclusão e atrasá-lo pode prolongar a espera. Limpar dados, parar a VPN nas Configurações ou desinstalar contorna a barreira dentro do app. Isso não equivale a uma política do sistema Android.

Foram preparados testes unitários simulados para PIN incorreto e correto, tentativas repetidas, ausência de PIN em texto, cancelamento, persistência após recriar o store, manipulação simulada do relógio e caminho local de recuperação. Esses testes verificam a lógica de armazenamento/política; não simulam UI Android, reboot físico nem ação de Device Owner. Um ensaio real de 24 horas continua pendente e deve usar relógio normal.

## Homologação física

Não foi executada instalação limpa, ativação física, reboot, Always-on, alternância de rede, recuperação após falha, estabilidade prolongada ou medição de bateria nesta missão. Não havia conexão ADB atual confirmada. Os resultados das Missões 001–004 continuam evidência histórica, não homologação da cópia LIBERTA e do seu novo identificador.

O fluxo de uso normal não exige ADB. A instalação física e o reboot só podem ser confirmados em aparelho de teste acessível ao operador; não se provisionou Device Owner/Profile Owner nem se alterou o Samsung pessoal.

## Disponibilidade do nome

Pesquisa pública preliminar em 29/11/2026 localizou apps homônimos ou próximos no Google Play e registros publicados com o nominativo LIBERTA em periódicos do INPI. A busca exata de repositório GitHub e as interfaces diretas do GitHub/INPI não foram confirmadas de forma conclusiva. Isso não determina conflito legal nem disponibilidade; consultar a base atual do INPI por radical/classes antes de qualquer registro ou publicação. Detalhes e fontes estão em [PROVENIENCIA.md](PROVENIENCIA.md).

## Build, testes e auditoria

- **Build:** `BUILD SUCCESSFUL` com `:app:testDebugUnitTest :app:assembleDebug`, Gradle Wrapper 9.1.0, Android Gradle Plugin 9.0.1, SDK Platform 36 e JDK 25 detectado. O app mantém compatibilidade declarada desde API 24 e bytecode Java 17.
- **JUnit:** 32 testes, 0 falhas, 0 erros e 0 ignorados. Inclui os 27 testes herdados e cinco testes novos para PIN, tentativas repetidas, armazenamento sem texto claro, persistência/cancelamento do prazo, relógio simulado e remoção local.
- **APK debug:** `app/build/outputs/apk/debug/app-debug.apk`, 952.542 bytes; `applicationId=br.com.gouveatech.liberta`, `versionCode=4`, `versionName=0.4.0-poc`; SHA-256 `4a2497c14672dcae9786e5514bfda7914d3b3ab0d7a05e6cc650068f93780911`. Assinado com chave debug local de homologação, sem chave de produção.
- **GouveaTech Code Audit 1.1.0:** 33 arquivos verificados, 0 achados (0 CRITICAL/HIGH/MEDIUM/LOW/INFO). A lista binária de domínios foi ignorada pelo scanner de conteúdo como esperado e continua protegida por hash/licença documentados.
- **Hooks:** `commit-msg`, `pre-commit` e `pre-push` instalados no `.git/hooks` do novo repositório; `git-guard status` confirmou os três como `ok` e `core.hooksPath` não está configurado. Os hooks de commit serão acionados no commit local. O hook pre-push não foi executado, pois esta missão proíbe push/publicação.
- **Identidade:** configuração local do novo repositório usa somente Angelo Gouvea `<256850759+angelogouvea-lab@users.noreply.github.com>`, sem trailers de coautoria ou assinatura de terceiros.
- **Warnings do ambiente:** Gradle não conseguiu gravar analytics em `C:\Users\User\.android` (acesso negado) e avisou que um arquivo SDK usa XML versão 4. Build e testes terminaram com sucesso sem alterar permissões ou configuração global.

A validação física permanece separada dos testes automatizados. Instalação limpa, ativação, reboot/Always-on, redes, bateria, estabilidade prolongada, prazo real de 24 horas e recuperação no Samsung não foram executados nesta missão e não são marcados como aprovados.
