# Identidade Visual e Guia de UI/UX — LIBERTA

**Projeto:** LIBERTA  
**Slogan:** Sua vida vale mais.  
**Assinatura institucional:** Uma iniciativa social da GouveaTech.  
**Fase:** Missão 006 — Identidade visual e UI/UX (Maritaca)  
**Conceito preservado para campanha futura:** *Sua vida vale mais que qualquer aposta.* (não executada nesta missão)

---

## 1. Propósito e Direção Visual

O LIBERTA é uma iniciativa social 100% gratuita, sem anúncios, sem assinaturas e sem comercialização de dados, destinada a auxiliar pessoas que desejam interromper o acesso a plataformas de apostas e jogos de azar. O aplicativo não é apresentado como tratamento médico ou psicológico.

A direção visual foi concebida para transmitir **acolhimento, clareza, autonomia e discrição**:

- **Evita:** estética de casas de apostas, elementos de cassino, comunicação agressiva ou punitiva, culpa, excesso de informação técnica ou estigmatização.
- **Prioriza:** legibilidade em português brasileiro simples, contraste elevado, áreas de toque confortáveis, transparência sobre limites técnicos e recuperação previsível.

---

## 2. Símbolo Oficial e Ícone do Aplicativo

O símbolo oficial do LIBERTA é um **escudo contendo um cadeado aberto**:

- **Escudo:** proteção serena, cuidado e pausa voluntária.
- **Cadeado aberto:** liberdade, autonomia e retomada do controle pela própria pessoa.

### Implementação dos ícones

- **Ícone adaptativo (Android 8.0+ / API 26+):**
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` e `ic_launcher_round.xml`
  - Fundo (`drawable/ic_launcher_background.xml`): gradiente sutil em verde-petróleo (`#0B9385` → `#087F73` → `#056158`).
  - Primeiro plano (`drawable/ic_launcher_foreground.xml`): grade `108dp × 108dp`, escudo branco dentro da zona segura central (`66dp`) com cadeado aberto em `#087F73`.
  - Monocromático (`drawable/ic_launcher_monochrome.xml`): suporte a ícones temáticos no Android 13+.
- **Ícones legados PNG (API 24–25):**
  - `mipmap-mdpi` (48 px), `mipmap-hdpi` (72 px), `mipmap-xhdpi` (96 px), `mipmap-xxhdpi` (144 px) e `mipmap-xxxhdpi` (192 px), nas variantes padrão (`ic_launcher.png`) e circular (`ic_launcher_round.png`).
- **Ícone de notificação do serviço VPN:**
  - `drawable/ic_stat_liberta.xml`: versão monocromática branca (`24dp × 24dp`) com recorte `evenOdd` para barra de status.
- **Marca interna para telas:**
  - `drawable/ic_liberta_mark.xml`: escudo `#087F73` com cadeado aberto branco (`48dp × 48dp`).

---

## 3. Paleta Cromática e Contraste (WCAG 2.2 AA)

A paleta parte do **verde-petróleo `#087F73`** como referência principal, combinado com branco, superfícies minerais suaves e semântica serena. Os tokens estão em `values/colors.xml` (claro) e `values-night/colors.xml` (escuro).

### Modo Claro (`values/colors.xml`)

| Token | Hex | Uso principal |
|---|---|---|
| `liberta_teal` | `#087F73` | Cor principal da marca, botões primários, ícone, marcação de proteção ativa |
| `liberta_teal_dark` | `#055C53` | Texto sobre superfícies claras/suaves, links e estados de destaque |
| `liberta_teal_soft` | `#E6F4F2` | Cards informativos suaves, halos e containers secundários |
| `liberta_teal_border` | `#8EC7C0` | Contorno sutil de cards institucionais |
| `liberta_slate_teal` | `#1E5B70` | Cor secundária de apoio e elementos ilustrativos |
| `liberta_background` | `#F7F9F8` | Fundo geral das telas |
| `liberta_surface` | `#FFFFFF` | Cartões, diálogos e barra de ações |
| `liberta_surface_variant` | `#EEF3F2` | Superfícies de apoio |
| `liberta_text_primary` | `#132321` | Títulos e texto principal |
| `liberta_text_secondary` | `#435653` | Descrições, notas explicativas e legendas |
| `liberta_status_active_*` | `#E3F3F0` / `#087F73` / `#055C53` | Estado **Proteção ativa** |
| `liberta_status_inactive_*` | `#EDF1F0` / `#647673` / `#33413F` | Estado **Proteção desativada** |
| `liberta_status_warning_*` | `#FEF6E6` / `#B26A00` / `#784300` | **Contagem regressiva 24 h** e **Aguardando consentimento** |
| `liberta_status_error_*` | `#FDECEC` / `#B33A3A` / `#8C2323` | **Atenção / Falha ao iniciar** |

Todos os estados são comunicados simultaneamente por **texto explícito, ícone distinto e cor**, nunca apenas por cor.

---

## 4. Tipografia, Espaçamento e Acessibilidade

- **Tipografia:** família padrão do sistema Android com escala em `sp`, garantindo suporte completo à ampliação de fontes e tamanho de exibição nas Configurações do dispositivo:
  - Display / Abertura: `30sp`
  - Título de tela (`TextAppearance.Liberta.Headline`): `22sp` Bold
  - Título de card (`TextAppearance.Liberta.Title`): `18sp` Bold
  - Corpo principal (`TextAppearance.Liberta.Body`): `16sp`
  - Corpo secundário (`TextAppearance.Liberta.BodySecondary`): `14sp`
  - Badges de status: `13sp` Bold
- **Espaçamento e formas (`values/dimens.xml`):**
  - Margem de tela: `20dp`
  - Padding de card: `18dp`
  - Raio de cards: `18dp`; raio de botões: `14dp`
  - Área mínima de toque: `48dp` em botões de ícone e links; `54dp` em botões de ação.
- **Compatibilidade assistiva:**
  - `accessibilityHeading="true"` em títulos de tela e cards.
  - `accessibilityLiveRegion="polite"` em badges de status, contador de passos e contagem regressiva.
  - `contentDescription` descritivo em todos os botões de ícone e ilustrações informativas; `importantForAccessibility="no"` em ícones decorativos.
  - Campos de PIN excluídos de autofill em API 26+ (`IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS`).

---

## 5. Recursos Gráficos Reutilizáveis (`app/src/main/res/drawable/`)

- **Estados da proteção:** `ic_shield_active.xml`, `ic_shield_inactive.xml`, `ic_shield_reflection.xml`, `ic_shield_error.xml`.
- **Ilustrações de apresentação e fluxos:** `illu_welcome_liberta.xml`, `illu_how_it_works.xml`, `illu_trusted_person.xml`, `illu_vpn_consent.xml`.
- **Pílulas e indicadores:** `bg_status_badge_active.xml`, `bg_status_badge_inactive.xml`, `bg_status_badge_warning.xml`, `bg_status_badge_error.xml`, `bg_step_dot_active.xml`, `bg_step_dot_inactive.xml`.
- **Iconografia de interface:** `ic_settings.xml`, `ic_help.xml`, `ic_arrow_back.xml`, `ic_trusted_group.xml`, `ic_timer.xml`, `ic_privacy.xml`, `ic_info.xml`, `ic_key.xml`, `ic_open_external.xml`.

---

## 6. Telas e Fluxos Implementados

1. **Tela de abertura (`SplashActivity`):** apresenta marca, slogan e assinatura institucional, encaminhando para a apresentação inicial no primeiro acesso ou direto para o painel nos acessos seguintes.
2. **Apresentação inicial e Assistente de configuração (`OnboardingActivity`):** 4 etapas guiadas:
   - Boas-vindas (propósito social, gratuidade, sem tratamento clínico);
   - Como funciona (filtro local UDP/53 sem ADB/USB/Wi-Fi e limites reais);
   - Pessoa de confiança opcional (sem coleta de nome/telefone/conta);
   - Autorização da VPN (explicação do diálogo oficial Android + tratamento de recusa).
3. **Painel principal (`MainActivity`):** estado real do serviço de proteção (`ACTIVE`, `INACTIVE`, `AWAITING_CONSENT`, `STARTING`, `ERROR`), card dinâmico da contagem regressiva de 24 h com cancelamento rápido, card de pessoa de confiança e resumo de transparência.
4. **Pessoa de confiança (`TrustedPersonActivity`):** criação, troca e remoção do PIN local de 8–12 dígitos com verificação em background.
5. **Configuração do PIN (`PinSetupActivity`):** campos numéricos mascarados com contador de dígitos e validação em tempo real.
6. **Solicitação de desativação e contagem de 24 h (`DeactivationRequestActivity`):** início do prazo voluntário, contador regressivo com data/hora prevista, cancelamento imediato e seção separada para exceção autorizada via PIN.
7. **Configurações (`SettingsActivity`):** pessoa de confiança, guia passo a passo de Always-on VPN (com alerta para manter Lockdown desligado), testes seguros (`example.com` / `example.org`) e acesso às páginas informativas.
8. **Ajuda e recuperação (`HelpRecoveryActivity`):** instruções para esquecimento de PIN, perda de rede, desativação de Always-on/Lockdown e atalho direto para as Configurações de VPN do Android.
9. **Privacidade (`PrivacyActivity`):** explicação objetiva de ausência de histórico, cadastro ou telemetria.
10. **Sobre o LIBERTA (`AboutActivity`):** missão social, versão do app, versão/contagem da base local e limites técnicos conhecidos.
