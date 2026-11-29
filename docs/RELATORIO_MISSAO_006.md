# Relatório técnico — Missão 006

**Projeto:** LIBERTA (`br.com.gouveatech.liberta`)  
**Fase:** Identidade Visual e UI/UX (Maritaca)  
**Data:** 29/11/2026  
**Commit de base:** `08d8edf15e778150d8d6e7bdf0f01cc1baf47274`

---

## 1. Resumo da Entrega

Foi implementada a identidade visual oficial do **LIBERTA** e toda a interface nativa Android em Kotlin com Material 3, mantendo integralmente o motor de proteção local (DNS IPv4/IPv6 UDP/53, lista embarcada de 9.703 domínios + regra `bet.br` + `example.com`) e a política de administração delegada local (`AdminProtection.kt`).

### Identidade aplicada

- **Nome:** LIBERTA (removido o sufixo provisório “PoC” da interface principal, do rótulo do app e da notificação do serviço VPN; nenhuma palavra “Bet” no nome do aplicativo).
- **Slogan:** Sua vida vale mais.
- **Assinatura institucional:** Uma iniciativa social da GouveaTech.
- **Símbolo:** Escudo contendo um cadeado aberto, em verde-petróleo (`#087F73`), branco e tons neutros complementares.
- **Campanha:** O conceito *“Sua vida vale mais que qualquer aposta.”* permanece preservado no roadmap e na documentação visual, sem veiculação ou execução nesta missão.

---

## 2. Telas, Fluxos e Experiência Implementados

- **Ícone oficial e recursos gráficos:** Adaptive Icon (`mipmap-anydpi-v26`), versões PNG legadas (`mipmap-mdpi` a `mipmap-xxxhdpi`), ícone monocromático de barra de status (`ic_stat_liberta.xml`), marca interna (`ic_liberta_mark.xml`), 4 ícones de estado, 4 ilustrações vetoriais e badges reutilizáveis.
- **Tela de abertura (`SplashActivity`):** splash nativo (`androidx.core:core-splashscreen`) + tela de marca com redirecionamento para o assistente inicial ou painel principal.
- **Apresentação inicial, assistente de configuração e autorização da VPN (`OnboardingActivity`):** fluxo de 4 passos em linguagem acessível, sem exigência de ADB, depuração USB/Wi-Fi ou opções de desenvolvedor, com opção de configurar PIN com pessoa de confiança ou seguir sem PIN, e explicação clara antes do diálogo `VpnService.prepare`.
- **Painel principal (`MainActivity`):** leitura dos estados reais do serviço (`ACTIVE`, `INACTIVE`, `AWAITING_CONSENT`, `STARTING`, `ERROR`), exibição dinâmica da contagem regressiva de 24 horas com botão de cancelamento direto, resumo de pessoa de confiança e nota de transparência.
- **Administração por pessoa de confiança (`TrustedPersonActivity`) e configuração de PIN (`PinSetupActivity`):** fluxo dedicado sem coleta de identidade ou contato da pessoa de confiança, validação local PBKDF2 em thread dedicada e orientações explícitas de que o PIN é uma barreira interna do aplicativo.
- **Solicitação de desativação, contagem regressiva de 24 h e cancelamento (`DeactivationRequestActivity`):** espera voluntária com data/hora estimada, barra de progresso, cancelamento sem PIN, confirmação final após 24 horas e caminho separado de exceção imediata com PIN (`PinDialogHelper`).
- **Configurações (`SettingsActivity`), Ajuda e recuperação (`HelpRecoveryActivity`), Privacidade (`PrivacyActivity`) e Sobre o LIBERTA (`AboutActivity`):** orientação passo a passo para *VPN sempre ativa* (com alerta explícito contra *Lockdown*), testes seguros (`example.com` e `example.org`), recuperação pelas Configurações do Android sem factory reset, compromissos de privacidade e metadados reais da versão e da base local (`2026112701`, 9.703 domínios).

---

## 3. Integração e Preservação do Motor

- `DomainBlocklist.kt`, `DomainFilter.kt`, `DnsMessage.kt`, `DnsIpv4Packet.kt`, `DnsIpv6Packet.kt` e `AdminProtection.kt` foram preservados sem alterações nas regras de negócio, protocolos ou listas.
- `FilterVpnService.kt` teve apenas atualização do nome/ícone/strings da notificação e exposição thread-safe de `isRunningNow()` e `isStartingNow()` para o `ProtectionStatusResolver.kt`.
- Quando o processo ou a VPN do sistema não estão ativos, `ProtectionStatusResolver.readCurrent` não exibe estado ativo fictício e sincroniza a preferência local.

---

## 4. Validação Executada

### Build e testes automatizados

Comando executado:

```powershell
.\gradlew.bat --no-daemon '-Pkotlin.compiler.execution.strategy=in-process' :app:testDebugUnitTest :app:assembleDebug
```

- **Resultado:** `BUILD SUCCESSFUL`
- **Testes automatizados:** **42 aprovados, 0 falhas, 0 erros, 0 ignorados**:
  - 32 testes pré-existentes preservados (`AdminProtectionPolicyTest`: 6, `AdminProtectionStoreTest`: 5, `DnsIpv4PacketTest`: 3, `DnsIpv6PacketTest`: 3, `DnsMessageTest`: 6, `DomainBlocklistTest`: 4, `DomainFilterTest`: 5).
  - 4 novos testes de resolução de estado real (`ProtectionStatusResolverTest`).
  - 6 novos testes de interface e fluxos via Robolectric (`LibertaUiFlowTest`), cobrindo `SplashActivity`, `OnboardingActivity`, `MainActivity`, `PinSetupActivity`, `DeactivationRequestActivity`, `SettingsActivity`, `HelpRecoveryActivity`, `PrivacyActivity`, `AboutActivity` e `TrustedPersonActivity`.
- **Observação de ambiente de teste:** Em razão do host utilizar JDK 25 (classfile major version 69), foram declarados os artefatos `org.ow2.asm:asm*:9.9` em `testImplementation` para compatibilidade do Robolectric 4.14.1 na JVM local.

### APK debug para homologação

- **Arquivo:** `app/build/outputs/apk/debug/app-debug.apk`
- **Tamanho:** `6.532.693` bytes
- **SHA-256:** `54d2a65bd205223e2f8f72fa38c691fb0f0c354e3ee34c17a020f395f1cf00ca`
- **Identificador Android preservado:** `br.com.gouveatech.liberta` (`versionCode 4`, `versionName 0.4.0-poc`)
- O APK permanece apenas local para homologação privada (não distribuído nem publicado).

### Limites de validação física nesta missão

- Não foi executada instalação física em aparelho nem verificação visual em tela física ou TalkBack em dispositivo real nesta etapa; os testes de UI foram validados em ambiente JVM/Robolectric (SDK 34).

---

## 5. Auditoria e Integridade do Repositório

- Propriedade NTFS e identidade efetiva verificadas: `LAB-ADAG\User`.
- Hooks locais (`commit-msg`, `pre-commit`, `pre-push`) preservados e ativos sem `--no-verify`.
- Identidade Git local preservada: `Angelo Gouvea <256850759+angelogouvea-lab@users.noreply.github.com>`.
- Executado GouveaTech Code Audit (`gtaudit.py scan`) após todas as alterações, antes do commit local, com zero achados pendentes.
