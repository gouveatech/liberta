# Missão 001 — Relatório técnico e prova de conceito

Data da pesquisa: 28/11/2026.

> **Atualização da Missão 002:** a seção final deste relatório registra a consolidação do build Gradle, da base licenciada e da nova homologação. Onde as tabelas anteriores da Missão 001 dizem que build, testes ou resiliência estavam pendentes, prevalecem os resultados da seção Missão 002.

## Resumo executivo

**Viabilidade técnica: parcial.** Em Android comum, um app pode pedir consentimento para uma VPN local e observar os pacotes que o sistema roteia ao TUN. É viável filtrar consultas DNS sem interceptar TLS e sem encaminhar todo o tráfego. Isso não impede DNS sobre HTTPS (DoH), DNS sobre TLS (DoT) configurado fora do resolvedor entregue pela VPN, DNS direto para outro servidor, proxy, outra VPN, uso de IP conhecido ou desativação do app pelo usuário.

O controle mais forte sobre a VPN e os aplicativos exige Device Owner/Profile Owner em um dispositivo gerenciado. Esse modelo muda a instalação e a recuperação do aparelho e não deve ser ativado silenciosamente em um telefone pessoal. A PoC não assume ownership, não bloqueia desinstalação e não mexe em políticas do aparelho.

## Ambiente e isolamento

- Repositório verificado: C:\xampp\htdocs\gouveatech; estado Git estava limpo antes do trabalho.
- Diretório criado para esta missão: C:\xampp\htdocs\gouveatech\missao-001-bloqueador-apostas.
- Processo Windows: LAB-ADAG\User; proprietário NTFS da pasta pai e do SDK usado: LAB-ADAG\User.
- Android Studio 2026.2.2; SDK Platform 36, Build Tools 36.0.0 e Platform Tools 37.0.1 no SDK local existente em `qr-studio-android\.android-sdk`; Gradle 9.1.0 disponível em cache e imagem Android 36 Google APIs presente.
- AVD `missao001_api36` foi criado dentro da pasta desta missão. A inicialização foi interrompida porque o emulador tentou criar `C:\Users\User\.android\emu-last-feature-flags.protobuf.lock` e recebeu acesso negado. O processo foi encerrado; o arquivo não foi criado e nenhum AVD do QR Studio foi alterado.
- A homologação física foi pareada por ADB Wi-Fi e o app foi instalado em um Samsung SM-A155M, Android 16/API 36. O app abriu após reconstruir o APK de ensaio com D8 usando desugaring padrão; a primeira montagem manual sem desugaring fechou com erro `invoke-dynamic` no DEX.
- No primeiro início da VPN, o socket DNS foi conectado na thread principal e o Android reportou `NetworkOnMainThreadException`. O socket e o loop DNS foram movidos para thread de trabalho; após reinstalar, a VPN ficou ativa e os testes de domínio passaram.
- A homologação inicial falhou para domínios permitidos enquanto a PoC encaminhava as consultas ao IP fixo `1.1.1.1`. A versão final descobre os DNS de `ConnectivityManager.getLinkProperties()` antes de criar o TUN, vincula o socket e a VPN à rede ativa e tenta os servidores informados em sequência. `ACCESS_NETWORK_STATE` é a permissão normal necessária para essa descoberta. Com a versão corrigida, os domínios permitidos resolveram e o domínio reservado bloqueado retornou host desconhecido.
- Não foi instalado software no host nem alterada configuração global. A PoC não altera os fontes do QR Studio nem seus AVDs.
- Os servidores ADB do host foram encerrados após os testes. O pareamento autorizado ainda aparece no Android até ser removido em Opções do desenvolvedor → Depuração sem fio → Dispositivos pareados.
- Aplicativo: Kotlin, minSdk 24, targetSdk 36; sem dependências de runtime externas. JUnit 4.13.2 é dependência de testes.

## Descobertas técnicas

### VPNService, DNS e evasão

VpnService.prepare() solicita aprovação explícita do usuário. Um app declara serviço protegido por BIND_VPN_SERVICE; o Android fornece uma interface TUN. Desde API 24 há Always-on VPN, persistente após reinício quando configurada pelo usuário ou por DPC. Lockdown pode bloquear o tráfego que não use a VPN, mas uma falha do provedor pode retirar a rede de todos os apps. Em Android 8+, o serviço iniciado em segundo plano precisa ser foreground e claramente visível. A documentação recomenda que o usuário veja o estado da VPN e que o serviço respeite a revogação em Configurações. [Guia Android VPN](https://developer.android.com/develop/connectivity/vpn), [referência VpnService](https://developer.android.com/reference/android/net/VpnService).

DNS convencional usa UDP/TCP 53 e pode ser filtrado quando a consulta chega ao resolvedor virtual configurado pelo TUN. A PoC intercepta apenas IPv4 UDP/53 encaminhado ao seu DNS virtual; os outros pacotes seguem pela rede normal. Consultas não bloqueadas são reenviadas por socket protegido e vinculado à rede ativa, usando os endereços DNS divulgados em `LinkProperties`. O transporte até esse resolvedor é DNS convencional em claro. DoT cifra DNS em TLS; DoH transporta DNS por HTTPS e se mistura com tráfego web. O Android permite transporte privado de DNS e apps podem usar seu próprio transporte, contornando a filtragem DNS convencional. [Android: riscos de DNS inseguro e transporte privado](https://developer.android.com/privacy-and-security/risks/bad-dns), [RFC 7858 — DoT](https://www.rfc-editor.org/rfc/rfc7858), [RFC 8484 — DoH](https://www.rfc-editor.org/rfc/rfc8484).

Always-on/lockdown não é ligado pelo protótipo. DNS por TCP, pacotes IPv6 destinados ao resolvedor virtual, fragmentação DNS e respostas maiores com fallback TCP ainda precisam de implementação e ensaio. DNS por nome também não bloqueia conexões a IPs conhecidos, proxies ou apps que implementem DNS próprio. O app não inspeciona TLS e não instala certificado.

### Android Enterprise e administração

Device Owner controla políticas em todo o usuário principal/dispositivo e pode configurar Always-on VPN, bloquear instalação e desinstalação, ocultar ou suspender pacotes. Profile Owner atua no perfil gerenciado; perfil de trabalho separa os apps e dados de trabalho dos pessoais. As capacidades do Profile Owner para o usuário pessoal são limitadas e variam conforme o dispositivo ser propriedade da organização. [DevicePolicyManager](https://developer.android.com/reference/android/app/admin/DevicePolicyManager), [perfis de trabalho](https://developer.android.com/work/managed-profiles), [políticas de rede/Always-on](https://developer.android.com/work/dpc/network-telephony.html).

Provisionamento totalmente gerenciado é um fluxo de enrollment, normalmente aplicado no setup do aparelho ou em um dispositivo preparado. A documentação de desenvolvimento usa ADB em dispositivo sem contas para atribuir Device Owner; a implantação para usuários exige um fluxo oficial de provisionamento. Em cenários de falha de provisionamento, o fluxo pode restaurar o aparelho. Portanto, não é apropriado exigir factory reset de um usuário sem explicar o impacto e oferecer recuperação. [Dedicated devices e provisionamento](https://developer.android.com/work/dpc/dedicated-devices/cookbook), [segurança e Factory Reset Protection](https://developer.android.com/work/dpc/security.html).

Um app convencional pode verificar packages declarados em <queries>, mas a visibilidade de apps é limitada a partir do Android 11. QUERY_ALL_PACKAGES deve ser evitada e só é elegível na Play para casos restritos. Apps comuns não podem suspender nem impedir a desinstalação de outro pacote. DPC autorizado pode suspender apps já instalados e impedir desinstalação, respeitando packages que o sistema protege. [Visibilidade de pacotes](https://developer.android.com/training/package-visibility/declaring), [suspensão e desinstalação via DPM](https://developer.android.com/reference/android/app/admin/DevicePolicyManager).

### Distribuição e privacidade

Google Play exige declaração de uso do VpnService, uso coerente com a função central ou exceções previstas, divulgação destacada e consentimento quando houver acesso/coleta de dados pessoais/sensíveis. O app não deve redirecionar tráfego para monetização; a missão não prevê monetização. A classificação de um bloqueador voluntário de apostas na categoria admitida pela Play não é garantida pela documentação: exige análise da declaração e avaliação do canal antes de lançamento. [Política VpnService da Play](https://support.google.com/googleplay/android-developer/answer/12564964).

Google Play e distribuição direta são rotas distintas. Distribuição direta exige opt-in de instalação de apps desconhecidos por fonte no Android 8+, assinatura APK e atualização com a mesma chave. A partir de setembro de 2026, a verificação de desenvolvedor começou a ser aplicada em lojas participantes no Brasil, Indonésia, Singapura e Tailândia; para instalação direta essa primeira fase ainda não era exigida, mas o Google recomenda preparar registro antes da expansão global em 2027. [Distribuição alternativa](https://developer.android.com/distribute/marketing-tools/alternative-distribution), [assinatura de apps](https://developer.android.com/studio/publish/app-signing), [verificação Android e cronograma](https://developer.android.com/developer-verification/guides/faq).

No MVP, armazenar a lista de domínios localmente, não registrar consultas, usar atualização assinada com chave pública embutida e proteção contra rollback, mostrar resolvedor e estado da VPN, pedir consentimento no contexto e permitir pausa/remoção com caminho de recuperação claro. Google Play também restringe visibilidade de packages; não pedir QUERY_ALL_PACKAGES sem justificativa aprovada.

### Referências de mercado

- **BetBlocker:** a ficha pública da Play declara VpnService para VPN local e Accessibility para ajudar a aplicar restrições sobre apps/conteúdo. O fluxo documentado é amplo, porém as permissões de acessibilidade trazem uma obrigação maior de transparência e revisão de privacidade. [Ficha BetBlocker no Google Play](https://play.google.com/store/apps/details?id=mobile.betblocker).
- **Gamban:** descreve VPN local para bloquear sites/apps e seu guia Android pede VPN, Device Admin, Accessibility e exceção de bateria. O produto documenta cobertura ampla de domínios e apps; o preço atual não é requisito aplicável à missão gratuita. [Gamban: bloqueio](https://gamban.com/blocking), [instalação Android](https://kb.gamban.com/en-gb/8-installing-gamban/26-installing-gamban-on-an-android-device).
- **Filtragem DNS:** é a camada mais simples e de menor acesso a dados, mas não consegue interceptar DNS criptografado ou endereços IP diretos sem ampliar roteamento e complexidade.
- **Oportunidade:** gratuidade, configuração sem conta, listas locais, operação sem backend, explicação clara dos limites, delegação voluntária e recuperação previsível. Isso é proposta de produto, não evidência de eficácia clínica.

## Matriz de viabilidade por Android

| API / versão | Recursos relevantes | Limite para o bloqueador |
|---|---|---|
| 14–23 / Android 4.0–6 | VPNService e TUN | Sem Always-on do sistema; baixa recomendação como piso de suporte. |
| 24–25 / Android 7 | Always-on VPN e lockdown | Disponíveis, mas configuração continua controlada pelo usuário em aparelho pessoal. |
| 26–27 / Android 8–8.1 | Restrições de serviços em segundo plano; VPN foreground | Notificação persistente e ciclo de serviço precisam ser tratados. |
| 28–29 / Android 9–10 | DNS privado DoT; APIs DPC modernas | DNS privado pode contornar filtro DNS local em alguns caminhos; testar OEM. |
| 30–33 / Android 11–13 | Package visibility e novas restrições de instalação | Lista exata de packages via <queries>; sem bloqueio de execução por app comum. |
| 34–36 / Android 14–16 | Tipo de foreground service e políticas recentes | Declarar tipo/permissão de FGS; Play também pede declaração de FGS no Console para target 34+. |
| Device/Profile Owner | DevicePolicyManager, Always-on e controle de apps | Provisionamento administrado, consentimento específico, impacto de remoção e recuperação; Profile Owner não controla todo o telefone pessoal. |

As APIs de VPN começam em API 14, Always-on em API 24, DNS privado do sistema em API 28 e visibilidade de package torna-se restrita em Android 11/API 30. O projeto escolhe minSdk 24 para usar o ciclo Always-on suportado pelo Android e target/compileSdk 36; isso não significa que a proteção de domínio seja evasão-proof em nenhuma dessas versões. Para FGS target 34+, VPN ativa é um caso previsto de systemExempted, com declaração correspondente. [FGS Android 14](https://developer.android.com/about/versions/14/changes/fgs-types-required), [referência VpnService](https://developer.android.com/reference/android/net/VpnService).

## Arquitetura recomendada para MVP

1. App Kotlin independente, sem cadastro obrigatório, com disclosure curto antes do consentimento oficial de VPN.
2. Motor DNS local e lista embarcada assinada; sem histórico, telemetria ou backend necessário para operar.
3. Atualizador opcional verifica assinatura criptográfica, versão monotônica, validade e tamanho antes de troca atômica da lista.
4. Configuração mostra proteção ativa/inativa, limites de DoH/DoT, rede e caminho de recuperação.
5. Bloqueio de apps é recurso separado: em telefone pessoal convencional, limitar-se a identificar packages predefinidos e explicar que não consegue suspender a execução. Considerar DPC somente em enrollment voluntário com suporte explícito e procedimento de recuperação.
6. Não adicionar Accessibility no MVP inicial sem pesquisa de necessidade, análise de política Play e aviso separado. Não mexer em discador, chamadas de emergência, permissões de sistema ou conteúdo HTTPS.

## Implementação da PoC

Esta PoC cria a interface TUN, define um DNS virtual e rota somente para esse endereço. Inspeciona consultas IPv4 UDP/53. O nome example.com e seus subdomínios recebem NXDOMAIN local; o restante é consultado por UDP/53 nos servidores anunciados pela rede ativa. O socket é protegido da VPN e vinculado à rede física selecionada antes da criação do TUN; a conexão retorna ao app que fez a pergunta. A UI pede autorização do Android, indica o estado, dá opção de desligar e oferece links de teste.

Não estão implementados: lista de apostas real, package blocking, atualização de lista, DNS over TLS/HTTPS no app, IPv6 no TUN, DNS TCP, DPC, Always-on forçado, boot receiver, histórico ou analytics. A seleção do resolver é fixa para este teste e deve ser substituível por configuração transparente no MVP.

## Validação e resultados

| Verificação | Resultado | Evidência / limite |
|---|---|---|
| Inspeção de ambiente | Android Studio 2026.2.2, SDK Platform 36, Build Tools 36.0.0, Platform Tools 37.0.1, Gradle 9.1.0, imagem Google APIs 35/36 e aceleração WHPX | Inspeção local; não instalou ferramentas. |
| Compilação Kotlin isolada | Aprovada para os fontes principais | Kotlin 2.4.0 do Android Studio compilou os fontes contra `android.jar` API 36. Isso não substitui o build Android/manifesto pelo Gradle. |
| Verificações manuais DNS/pacotes | 30 verificações aprovadas | Harness temporário compilado junto dos fontes: domínio exato/subdomínio, sufixos parecidos, mensagem DNS e pacote IPv4. Não são testes JUnit nem cobrem execução Android. |
| Testes JUnit do projeto | Não executados | Foram escritos casos para domínio, parser DNS e pacote IPv4; a tarefa Gradle não chegou a executá-los. |
| Build APK debug via Gradle | Bloqueado pelo cache offline | O Wrapper 9.1.0 e o Gradle Plugin começaram a execução, mas o cache não contém `com.android.tools.build:aapt2:9.0.1-14304508` nem `org.jetbrains.kotlin:kotlin-build-tools-impl:2.2.10`. AAPT2 do SDK foi usado somente como override local e não resolveu a dependência Kotlin. Não foi baixada nenhuma dependência e nenhum APK Gradle foi gerado. |
| APK de ensaio local | Gerado, alinhado e assinatura v2/v3 verificada; instalado no aparelho | Montagem manual com Kotlin 2.4.0, stdlib 2.2.10, D8 8.10.9-dev com desugaring padrão e AAPT2/zipalign/apksigner 36.0.0. Inclui `ACCESS_NETWORK_STATE` para obter a rede e DNS anunciados. Não é build Gradle nem artefato de distribuição; assinatura descartável de teste. |
| Inicialização da Activity no aparelho | Aprovada após a montagem corrigida | `adb install` e `am start` concluíram; PID permaneceu ativo e `MainActivity` ficou em primeiro plano na verificação imediata. A primeira montagem sem desugaring falhou e foi substituída. |
| Consentimento e criação da VPN local | Aprovado e ativa | Usuário aprovou o diálogo oficial; estado local `active=true` e serviço Android `isForeground=true`. Always-on e lockdown não foram ativados. |
| DNS permitido e bloqueado no aparelho | Aprovado na versão corrigida | Com VPN ativa no SM-A155M/API 36, `example.org`, `example.net` e `example.edu` resolveram; `example.com` retornou `unknown host`. Com a VPN desligada, `example.org` voltou a resolver pelo DNS normal. |
| Navegação normal e domínio bloqueado | Aprovado no Chrome em um aparelho | Com a configuração Secure DNS/DoH temporariamente desativada pelo usuário e a VPN corrigida ativa, `example.org` carregou no Chrome (o navegador ofereceu tradução); `example.com` não apresentou conteúdo, e a consulta de sistema para ele retornou `unknown host`. Não foram alteradas configurações do navegador pelo agente. |
| Compatibilidade com navegador | Aprovada para o Chrome neste aparelho | Teste direto de `example.org` e `example.com` no Chrome do Samsung Android 16/API 36. Não representa outros navegadores, OEMs ou redes. |
| Estado final da proteção | Desligada após homologação | O botão do app foi usado para parar a VPN. A preferência local ficou `active=false` e `example.org` resolveu novamente. O APK de teste permanece instalado e pode ser removido manualmente. |
| Bateria física e estabilidade prolongada | Não executado; verificação funcional curta passou | Houve sucessão de consultas e páginas de teste sem queda do estado VPN durante a sessão curta. Isso não mede consumo de bateria nem estabilidade prolongada. |
| Reboot/Always-on | Não executado | A PoC não habilita Always-on nem lockdown. O AVD criado não inicializou; a reinicialização do aparelho depende de consentimento VPN e novo ensaio. |
| Chamadas de emergência e funções essenciais | Não executado | Nenhuma alteração de chamadas é feita; homologação em dispositivo real continua necessária. |

## Próxima evolução

1. Disponibilizar as dependências Gradle ausentes em um ambiente autorizado com rede/cache, executar testes JUnit e gerar o APK debug; depois validar em AVD dedicado.
2. Completar proxy DNS com IPv6 e fallback TCP, testes de respostas grandes, timeouts, desconexão, troca Wi-Fi/celular e reinício.
3. Comparar DNS convencional com resolver DoT/DoH configurável, incluindo bootstrap que não dependa de DNS interceptado.
4. Fazer prova de bateria, browser e fabricantes em aparelho de laboratório com autorização específica para esse aparelho.
5. Definir modelo de atualização assinada da lista, política de privacidade, processo de contestação de falsos positivos e catálogo inicial a partir de fonte licenciada.
6. Pesquisar separadamente a experiência DPC/Device Owner e recuperação voluntária antes de decidir se haverá edição gerenciada.
7. Revisar classificação e submissão Play VpnService/FGS, assinatura de produção e registro do package. Não publicar nem distribuir APK nesta fase.

## Missão 002 — Consolidação do motor e homologação

### Build e reprodução

- Ambiente usado: Windows, JDK 25 instalado, compilação de bytecode Java 17, Gradle Wrapper 9.1.0 com SHA-256 conferido, Android Gradle Plugin 9.0.1, Android SDK Platform 36 e Build Tools 36.0.0. Um JDK 17+ atende à reprodução documentada no README.
- Repositórios Gradle configurados: Google Maven, Maven Central e Gradle Plugin Portal. Versões de plugin e JUnit estão fixadas. A Kotlin do AGP 9 usa o suporte Kotlin integrado; não foi adicionada uma dependência de plugin Kotlin separada.
- Comando concluído: `:app:testDebugUnitTest :app:assembleDebug`. Resultado: **BUILD SUCCESSFUL**; 18 testes JUnit passaram e foi produzido `app/build/outputs/apk/debug/app-debug.apk`. Não foi usada compilação manual.
- O ambiente isolou o cache Gradle em `.gradle-home/`, ignorado pelo Git. O Kotlin tentou iniciar daemon em `%LOCALAPPDATA%` e recebeu acesso negado; o compilador Gradle usou sua estratégia de fallback e concluiu build e testes. O plugin também mostrou aviso não fatal ao tentar gravar analytics em `C:\Users\User\.android`; nenhum ACL, proprietário ou configuração global foi alterado.
- A primeira resolução de dependências precisou de acesso de rede autorizado aos repositórios configurados. Em outra máquina, o Wrapper e os artefatos serão baixados normalmente. Os artefatos Gradle e o APK permanecem locais/ignorados; só fontes e dados licenciados entram no commit.

### Base e licença

- `app/src/main/assets/blocklists/gambling-shadowwhisperer.txt` contém o arquivo original `Lists/Gambling`, 9.703 entradas únicas, revisão Git `e91b2da538b64f7cb45d01d4ddaee74ea225eb18`, snapshot de 27/11/2026 e SHA-256 `9d30c925f0880b5da82ce96402e32332cc71bbe2b334903b1e2d5a3e21aea2b1`.
- A licença Unlicense original foi preservada em `docs/licenses/ShadowWhisperer-BlockLists-Unlicense.txt`. É uma lista global de terceiros; seus domínios são tratados apenas como relacionados a jogos de azar, com situação jurídica **não classificada**. A lista pode estar desatualizada ou produzir falsos positivos.
- A base também contém a regra histórica de sufixo `bet.br`, referenciada pela lista anterior do Ministério da Fazenda, e `example.com` para teste reservado. A página do Ministério nomeia sua relação como válida até a vigência da MP 1.394/2026; o resumo oficial diz que a MP de 25/09/2026 proibiu a exploração, oferta, intermediação e publicidade dessas apostas. A implementação não usa os nomes da planilha como parecer de autorização atual.
- A planilha oficial do Ministério está sob CC BY-ND 3.0. Ela não foi copiada nem transformada. Não foi encontrada uma lista oficial pública completa de todos os domínios atualmente não autorizados; portanto, não rotulamos o snapshot global como “ilegal”. Proveniência e limites estão em `docs/BASE_DOMINIOS.md`.

### Motor de domínio e atualização

- Normaliza case e um ponto terminal de DNS; converte Unicode IDN para ASCII com regras STD3; rejeita scheme, porta, wildcard, labels vazios, label acima de 63 caracteres e nome acima de 253 caracteres.
- Faz busca por sufixos em conjunto pré-normalizado. `example.com` bloqueia apenas o domínio e seus subdomínios, não `notexample.com` ou `example.com.attacker.test`.
- O motor aceita conjunto de exceções com precedência sobre o bloqueio, inclusive subdomínios. A versão atual mantém a lista de exceções vazia; nenhuma interface de administração remota existe.
- No início da VPN, o app valida o SHA-256 e as 9.703 entradas do snapshot. A base é embarcada e funciona sem rede/backend. A atualização prevista nesta PoC é por APK novo com versão maior e assinatura compatível, não por download de lista em runtime. A chave de produção ainda não existe e o APK debug não é distribuidor.
- A filtragem DNS é IPv4 UDP/53. Uma callback do Android acompanha redes físicas com Internet, renova os servidores DNS ao mudar LinkProperties, recria o socket protegido e vinculado quando troca a rede subjacente e informa a rede ao VpnService. Sem uma rede/resolvedor convencional, consultas permitidas recebem SERVFAIL; consultas bloqueadas continuam respondendo localmente. Uma troca de rede pode fazer a consulta em andamento expirar (timeout de 2 s).
- Sem rede no início, o serviço ainda cria a VPN com upstream vazio e carrega a lista embarcada. Domínios bloqueados continuam sendo respondidos localmente; consultas permitidas recebem SERVFAIL até surgir um resolvedor. O JUnit confirma filtro e base sem dependência de rede; a inicialização física em modo avião não foi medida.

### Resiliência e matriz de homologação

| Cenário | Resultado da Missão 002 | Limite / observação |
|---|---|---|
| JUnit | **Aprovado: 18/18** | Domínio exato, subdomínio, limite de sufixo, case, ponto final, IDN, entradas inválidas, exceções, hash/contagem do snapshot, parser DNS e pacote IPv4. |
| Lista offline | **Aprovada em teste automatizado** | A base embutida filtra domínio da lista sem consulta externa; início físico sem rede ainda não foi ensaiado. |
| Build Gradle convencional | **Aprovado** | `:app:testDebugUnitTest :app:assembleDebug`, AGP 9.0.1 / Wrapper 9.1.0; APK debug local gerado. |
| Galaxy A15 SM-A155M, Android 16/API 36 | **APK Gradle 0.2.0-poc instalado e executado** | A atualização exigiu remover o APK da Missão 001 por diferença de assinatura; o consentimento VPN foi concedido novamente no Android. |
| Navegação permitida | **Aprovado** | O usuário confirmou `example.org` aberto no Chrome, com DNS seguro temporariamente desativado. |
| Bloqueio seguro do domínio de teste | **Aprovado** | O usuário confirmou `example.com` sem abrir no Chrome; domínio reservado para documentação/testes. |
| Consulta de domínio da lista de apostas | **A validar somente via DNS** | Não navegar até o site; não fazer cadastro ou transação. |
| Wi-Fi/dados móveis e perda temporária de rede | **Usuário reportou “homologado”** | Após ativar a PoC, o usuário alternou para dados móveis, testou `example.org` e informou “homologado”. ADB ficou offline durante a troca, então o resultado não foi capturado independentemente. Após o Wi-Fi voltar, o host confirmou proteção desligada e DNS normal funcionando. |
| Processo do app e VPN em foreground | **Aprovado em verificação curta** | `am kill` não encerrou o serviço VPN foreground; preferência permaneceu ativa e o Android reportou `isForeground=true`. Isso não simula todas as políticas Samsung nem uma suspensão prolongada. |
| Economia de bateria Samsung e bateria consumida | **Não homologado ainda** | Exige intervalo de medição física comparável; build/testes não provam consumo ou comportamento de longo prazo. |
| Always-on antes do reboot | **Ativado pelo usuário para teste; lockdown desligado** | Settings seguro indicou o pacote PoC e `always_on_vpn_lockdown=0`. A opção é temporária e precisa ser desativada depois da reconexão ADB. |
| Always-on após reboot | **Reboot executado; autoinício não confirmado** | A conexão ADB Wi-Fi caiu após o reboot. Antes de reconectar, o usuário desligou Always-on para restaurar o aparelho. Na reconexão, Android reportou Always-on vazio, lockdown `0`, app inativo e a resolução DNS normal passou. Não presumimos que a VPN iniciou automaticamente após o reboot. |
| DNS seguro/DoH, DoT | **Limitação confirmada pela arquitetura** | Transporte DNS criptografado próprio do Android/navegador pode contornar o filtro; o app não tenta interceptá-lo. |
| Device Owner/Profile Owner | **Não provisionado, conforme escopo** | DPC pode configurar Always-on, suspender apps instalados e restringir desinstalação; exige enrollment/ownership e muda a recuperação. Apps comuns não ganham essas políticas. Esta PoC não aplica Device Owner a telefone pessoal. |
| Chamadas de emergência/serviços essenciais | **Nenhuma chamada real executada** | A VPN tem rota somente para o DNS virtual IPv4. Nenhum bloqueio de chamadas ou fluxo de emergência foi implementado. |
| Estado normal final | **Confirmado após a troca móvel** | Depois que o Wi-Fi voltou, o host confirmou Always-on vazio, lockdown `0`, preferência local `active=false`, ausência do serviço foreground e resolução de `example.org` por DNS normal. |

### Limitações e próximos passos

O catálogo não é uma classificação jurídica nem uma promessa de bloqueio total. Os domínios mudam; mirrors podem surgir; listas globais podem incluir material inofensivo. É preciso um processo de revisão humana e contestação antes de ampliar a lista ou chamar qualquer entrada de não autorizada. Respostas DNS grandes, DNS por TCP, IPv6 no TUN, DoH/DoT próprio, proxy e IP direto permanecem fora do escopo. A lista de apps é pesquisa futura: a PoC convencional não suspende apps nem bloqueia instalação.

O APK de homologação deverá ficar no aparelho somente durante o ensaio privado. Não publicar, distribuir ou criar release. A Missão 002 só se encerra após os testes físicos viáveis, restauração do aparelho, auditoria local e commit local sem publicação.

## Missão 003 — robustez, IPv6 e persistência

Build e relatório inicial: 28/11/2026. Homologação física final: 29/11/2026. Esta seção atualiza o estado da PoC depois da Missão 002; os resultados anteriores permanecem históricos.

### Alterações

- A interface TUN agora é configurada em modo bloqueante, coerente com o loop de leitura `FileInputStream`. A API do Android entrega o descritor não bloqueante por padrão; sem configuração explícita, uma leitura sem pacote poderia terminar em erro em vez de aguardar. [Referência `VpnService.Builder.setBlocking`](https://developer.android.com/reference/android/net/VpnService.Builder#setBlocking(boolean)).
- Mantida a rota IPv4 sintética existente e adicionado um DNS sintético IPv6 ULA com rota `/128`. O parser aceita somente cabeçalho IPv6 básico seguido de UDP/53; a resposta inclui o checksum UDP obrigatório para IPv6. Pacotes IPv6 de outros destinos não são roteados pelo TUN.
- A tela agora explica que DNS/TCP, DoH, DoT, outro resolvedor configurado diretamente, IP conhecido e outra VPN podem contornar o filtro. Ela avisa que lockdown não deve ser habilitado porque a PoC não encaminha o restante do tráfego.
- A versão do app foi elevada para `0.3.0-poc` / `versionCode 3`. Não foram alteradas a lista, sua licença, a política de privacidade, o consentimento VPN ou o estado de recuperação.

### Build e testes automatizados

- Build Gradle convencional: `:app:testDebugUnitTest :app:assembleDebug`, Wrapper 9.1.0, Android Gradle Plugin 9.0.1, SDK 36. O comando terminou com `BUILD SUCCESSFUL`; não foi usado build manual.
- JUnit: **21 aprovados, 0 falhas, 0 ignorados**. Os testes cobrem domínio/base, mensagens DNS, pacote IPv4 e pacote IPv6, incluindo porta e protocolo não suportados e checksum da resposta IPv6.
- APK debug: `app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `b383839ea64e6da6ff71c713a607aafbd6ac3c8edd77e1911648d2c1acfc6e57`. Certificado debug SHA-256 `001151561069e6d5fd190555ad6757cf997e1b229688d4a11c256876959c905d`; o APK é local e não está incluído no Git.
- Para atualizar o APK instalado no Samsung, o build usou a chave debug já existente em `.android-user/debug.keystore`; a assinatura foi comparada e `adb install -r` atualizou o pacote sem desinstalar o app nem apagar as preferências. A chave é local/ignorada pelo Git e não deve ser distribuída. Em outro ambiente, uma chave debug nova não atualiza esta instalação.
- O host mostrou avisos não fatais ao gravar analytics em `C:\Users\User\.android` e ao ler metadados SDK XML versão 4. Não foram alterados ACLs, proprietário NTFS, identidade ou configuração global.

### Estado do Samsung nesta missão

O APK 0.3.0 foi instalado por atualização no Samsung SM-A155M / Android 16 / API 36, sem remover o app nem suas preferências. Com o serviço iniciado pelo botão da interface, a preferência local passou a `active=true`. Always-on permaneceu vazio e lockdown `0` durante os testes.

No DNS IPv4 do sistema, `example.com` retornou host desconhecido e `example.org` resolveu. Pelo botão do app no Chrome, `example.com` exibiu `DNS_PROBE_FINISHED_NXDOMAIN` e `example.org` abriu a página de exemplo da documentação. O agente não alterou a configuração Secure DNS do Chrome. Para o percurso IPv6, consultas UDP enviadas diretamente ao DNS sintético pela interface `tun0` receberam NXDOMAIN para `example.com` e respostas NOERROR com registros A e AAAA para `example.org`. A interface TUN expôs o endereço IPv6 sintético configurado pela PoC.

Na troca temporária de Wi-Fi para dados móveis, `mobile_data=1`; uma consulta e ping de `example.org` executados durante o intervalo foram gravados com sucesso, e o marcador do script confirmou a reativação do Wi-Fi. A conexão ADB caiu durante a troca; após o usuário confirmar o Wi-Fi restaurado, uma nova porta ADB foi informada e a sessão foi retomada. O usuário desligou a proteção pelo app; depois da reconexão, o estado local estava `active=false`, Always-on `null`, lockdown `0` e `example.org` voltou a resolver pela rede normal. O teste não alterou configurações de Always-on, lockdown ou bateria.

Não houve reboot nem medição comparativa de bateria. Nenhuma chamada real foi feita. A proteção foi desligada após a homologação e a sessão ADB do host foi encerrada.

### Matriz de evasões e limites

| Caminho | Estado na 0.3.0 | Evidência ou limite |
|---|---|---|
| DNS IPv4 por UDP ao DNS sintético | Implementado e homologado | `example.com` retornou NXDOMAIN e `example.org` resolveu no Android; o teste Chrome confirmou o bloqueio. |
| DNS IPv6 por UDP ao DNS sintético | Implementado e homologado | Consulta UDP direta pela interface TUN: NXDOMAIN para `example.com`; respostas A e AAAA NOERROR para `example.org`. Extensões IPv6 e fragmentação não são analisadas. |
| Navegadores | Chrome homologado nesta configuração | O botão de bloqueio exibiu `DNS_PROBE_FINISHED_NXDOMAIN`; o botão de navegação permitida abriu a página de documentação de `example.org`. Secure DNS não foi alterado durante este ensaio. |
| DNS por TCP | Não interceptado | O app não implementa handshake, retransmissão, sequência TCP ou montagem de fluxo. Uma consulta TCP ao DNS sintético pode expirar; respostas UDP truncadas podem exigir fallback não coberto. |
| DNS direto para outro IP/servidor | Fora da rota do TUN | A VPN encaminha apenas os dois endereços DNS sintéticos. Pacotes destinados a outros resolvedores seguem a rota normal. |
| DoT / DNS privado | Não filtrado | TLS para resolvedores privados não é decifrado. O app não instala certificados nem tenta contornar o transporte privado do Android. |
| DoH | Não filtrado | DNS encapsulado em HTTPS não pode ser classificado por este filtro sem interceptar TLS, o que está fora do escopo. [RFC 8484](https://www.rfc-editor.org/rfc/rfc8484). |
| Acesso direto por endereço IP | Não bloqueado | O filtro classifica nomes DNS; não mantém uma relação confiável e exclusiva entre endereço IP e domínio. |
| IPv6 fora do DNS sintético | Segue a rota do sistema | Não foi adicionada rota IPv6 ampla. O tráfego web IPv6 não é inspecionado pelo app. |
| Wi-Fi ↔ dados móveis / perda de rede | Troca curta homologada | Com dados móveis ativos, `example.org` resolveu e respondeu a ping durante o intervalo sem Wi-Fi; Wi-Fi foi reativado. ADB caiu durante a troca, e a verificação final ocorreu após reconectar. Sem upstream, os permitidos recebem SERVFAIL e bloqueados continuam com resposta local. |
| Always-on / reboot | Disponível pelas Configurações do Android, sem ativação automática pelo app | Android mantém uma VPN always-on após reboot quando o usuário a configura. Não foi ensaiado nesta missão. [Referência `VpnService`](https://developer.android.com/reference/android/net/VpnService#isAlwaysOn()). |
| Lockdown | Não suportado/recomendado pela PoC | Como a VPN não carrega o tráfego comum, “Bloquear conexões sem VPN” pode interromper a conectividade de outros apps. O estado atual verificado é desligado. A documentação alerta para falha de rede com lockdown. [Android Enterprise: VPN e lockdown](https://developer.android.com/work/dpc/network-telephony.html). |
| Outra VPN | Conflito gerenciado pelo sistema | Android permite uma interface VPN ativa por vez para o usuário; conectar outra pode substituir esta sessão. [Referência `VpnService.Builder.establish`](https://developer.android.com/reference/android/net/VpnService.Builder#establish()). |
| Suspensão/bateria Samsung | Não medido nesta missão | O serviço mantém notificação foreground, mas não houve comparação de consumo nem ensaio prolongado. Samsung documenta que apps em Sleeping/Deep sleeping podem ter atividade em segundo plano limitada. [Samsung: limites de uso em segundo plano](https://www.samsung.com/us/support/troubleshoot/TSG10013631/). |
| Recuperação e funções essenciais | Estado normal restaurado | Após desligar pelo app: `active=false`, Always-on `null`, lockdown `0` e resolução normal de `example.org` confirmados. Sem chamadas reais de emergência ou lockdown. O Android documenta revogação e fechamento do descritor como fluxo normal de recuperação. [Referência `VpnService.onRevoke`](https://developer.android.com/reference/android/net/VpnService#onRevoke()). |

### Procedimentos realizados e verificações pendentes

- Homologação física concluída em 29/11/2026: consentimento VPN concedido pelo diálogo do Android, bloqueio DNS IPv4 conferido no Chrome, navegação permitida conferida e consultas UDP IPv6 verificadas diretamente no DNS sintético.
- A troca temporária para dados móveis foi ensaiada com `example.org`; o teste de conectividade terminou com sucesso e o Wi-Fi foi restaurado. ADB perdeu a conexão durante a troca; para reconectar, a proteção foi desligada pelo app e o endereço Wi-Fi real voltou a aparecer. A VPN permaneceu desligada ao encerrar, com Always-on e lockdown desligados.
- O agente não alterou Secure DNS/DoH do Chrome durante a homologação final. Nenhum site real de apostas foi acessado.
- Permanecem pendentes para outra janela de ensaio: medição comparativa de bateria e teste de suspensão prolongada do serviço. Não foi feito reboot nesta Missão 003. Não habilitar Lockdown para esta PoC; ela não encaminha o tráfego geral.

### Próxima etapa do MVP

Manter o modelo DNS restrito e ampliar a cobertura só após ensaio físico IPv6. Para DNS/TCP, escolher entre não prometer suporte e adotar uma biblioteca de rede testada, sem escrever um stack TCP improvisado. DoH/DoT, IP direto e lista de apps devem permanecer limitações documentadas até existir uma arquitetura de túnel compatível com privacidade, políticas da Play e preservação da rede essencial. A proteção contra desativação deve continuar opt-in e acompanhada de recuperação clara; Device Owner não foi provisionado no telefone pessoal.

## Missão 008 — estabilização e assinatura

O diagnóstico da divergência de certificado, a correção do prazo total do encaminhamento DNS, os resultados da regressão e as limitações ainda pendentes estão em [docs/RELATORIO_MISSAO_008.md](RELATORIO_MISSAO_008.md). A assinatura debug de homologação permanece local e não deve ser usada como chave de produção.

## Missão 009 — retomada DNS e homologação prolongada

A análise da falha DNS inicial após reboot, a redução da janela de inicialização do TUN, a retransmissão UDP dentro do orçamento total e os resultados físicos parciais estão em [docs/RELATORIO_MISSAO_009.md](RELATORIO_MISSAO_009.md). O primeiro teste pós-boot foi inconclusivo por erro de grafia; no segundo, o operador relatou o mesmo texto para ambos os domínios, mas o ADB não estava disponível para confirmar as URLs e o estado da VPN. A retomada automática permanece não homologada. Dados móveis com Internet e restauração final do telefone continuam pendentes.

## Missão 004 — proteção administrativa e integridade

Implementação e investigação: 29/11/2026. Este incremento permanece local e não altera o provisionamento do Samsung nem reescreve o histórico Git.

### Administração delegada no app comum

- A ativação continua voluntária. Se não houver PIN, a tela oferece configurar PIN com a pessoa de confiança, ativar sem PIN ou cancelar; depois, o Android ainda solicita o consentimento oficial de VPN.
- O PIN da pessoa de confiança tem 8–12 dígitos numéricos. O app grava apenas sal aleatório de 128 bits, algoritmo e resultado PBKDF2 de 256 bits com 210.000 iterações em preferências privadas. O PIN não é enviado nem armazenado em texto. API 26+ usa PBKDF2-HMAC-SHA-256; API 24–25 usa PBKDF2-HMAC-SHA-1, que é a opção disponível nessa faixa segundo a tabela da plataforma. O hash dificulta leitura casual, mas não transforma o PIN em credencial resistente à extração ou tentativa offline por quem controla o aparelho. [Algoritmos Android `SecretKeyFactory`](https://developer.android.com/reference/javax/crypto/SecretKeyFactory).
- Erros de PIN têm espera progressiva local após a quinta, oitava e décima segunda tentativa. O limite também não é uma política do sistema e pode ser apagado com os dados do app.
- Com PIN configurado, o caminho voluntário registra pedido local e aguarda 24 horas, mantém a proteção ativa e permite cancelar o pedido. Depois do prazo há nova confirmação para desligar. A pessoa de confiança pode autorizar uma exceção imediata com o PIN e uma confirmação separada.
- O prazo usa o relógio do aparelho; alterar a hora, apagar os dados do app, parar a VPN nas Configurações, forçar parada ou desinstalar contorna a espera. O app declara essa limitação na tela. Não promete bloquear remoção nem substituir controles do Android.
- Troca e remoção do PIN exigem validação do PIN atual. A remoção cancela também a espera pendente. Se o PIN for esquecido, a recuperação legítima é pelas Configurações de VPN do Android; o app oferece atalho para a tela do sistema. O caminho de recuperação não exige cadastro, código remoto nem factory reset.
- A orientação de Always-on é opt-in e abre as Configurações VPN. A UI recomenda deixar Lockdown (“Bloquear conexões sem VPN”) desligado, porque esta PoC só roteia DNS sintético. O Android pode iniciar uma VPN Always-on no boot, mas o proprietário do dispositivo pode desligar a VPN; o consentimento de `VpnService` não confere poder administrativo. [Guia Android VPN](https://developer.android.com/develop/connectivity/vpn), [referência `VpnService`](https://developer.android.com/reference/android/net/VpnService).

### Android Enterprise — capacidades e limite do app convencional

| Modelo | Capacidade oficial | Escopo e custo de recuperação |
|---|---|---|
| App convencional + `VpnService` | Solicita consentimento VPN, pode oferecer filtro local e abrir Configurações. A pessoa usuária ainda pode desconectar a VPN, parar ou remover o app. | Não tem `DevicePolicyManager` privilegiado; PIN e reflexão só atuam dentro da interface do app. |
| Device Admin legado | Permissões administrativas declaradas e concedidas pelo fluxo do sistema. | Não equivale automaticamente a Device Owner e não concede as políticas atuais de gerenciamento de pacotes/ownership. Não foi adicionado. |
| Profile Owner | DPC gerencia o usuário/perfil gerenciado, pode aplicar políticas permitidas a esse perfil e configurar Always-on para o escopo correspondente. Perfil de trabalho não bloqueia automaticamente aplicativos instalados no perfil pessoal. Alguns controles adicionais existem em aparelho marcado como propriedade organizacional. | Requer criação e aceite de perfil gerenciado; políticas no perfil pessoal dependem do tipo de dispositivo e da API disponível. [Perfis gerenciados](https://developer.android.com/work/managed-profiles), [`DevicePolicyManager`](https://developer.android.com/reference/android/app/admin/DevicePolicyManager). |
| Device Owner / dispositivo totalmente gerenciado | DPC autorizado pode usar `setAlwaysOnVpnPackage`, `setPackagesSuspended` e `setUninstallBlocked`, sujeitos às regras do sistema e aos pacotes elegíveis. Apps suspensos não iniciam atividades e têm notificações ocultadas; pacote deve estar instalado e há apps essenciais que não podem ser suspensos. | Propriedade do dispositivo e administração ampla. Enrollment totalmente gerenciado usa provisionamento do Android Enterprise; preparação normal do dispositivo inclui restauração de fábrica. O fluxo ADB sem contas é opção de desenvolvimento, não onboarding para o telefone pessoal. [Device Owner e dispositivos dedicados](https://developer.android.com/work/dpc/dedicated-devices), [receitas de provisionamento](https://developer.android.com/work/dpc/dedicated-devices/cookbook), [API DPM](https://developer.android.com/reference/android/app/admin/DevicePolicyManager). |

O Samsung pessoal continua sem Device Owner, Profile Owner criado pela PoC ou política de desinstalação. A Missão 004 não introduz `DeviceAdminReceiver`, permissões de administração, QUERY_ALL_PACKAGES nem coleta de package names. Em Android 11/API 30+, a visibilidade de pacotes de apps comuns é filtrada por padrão; uma eventual consulta ampla também exigiria justificativa e revisão própria no Google Play. O caminho gerenciado deve ser um produto separado, com onboarding, consentimento, inventário limitado, seleção explícita de apps e plano de recuperação. [Visibilidade de pacotes](https://developer.android.com/training/package-visibility).

| Android | Efeito relevante nesta PoC |
|---|---|
| API 24–25 (Android 7.x) | Compatível com `minSdk 24`; Always-on VPN controlada pelo usuário está disponível. Para o PIN local, o app seleciona PBKDF2-HMAC-SHA-1 porque SHA-256 PBKDF2 ainda não é fornecido nessa faixa. |
| API 26 (Android 8.0) | `SecretKeyFactory` passa a oferecer PBKDF2-HMAC-SHA-256; a UI também pode excluir o PIN do autofill. |
| API 27+ (Android 8.1+) | A plataforma reconhece o metadata `SERVICE_META_DATA_SUPPORTS_ALWAYS_ON`; a PoC não opta por desativar Always-on. |
| API 30+ (Android 11+) | Consultas sobre apps instalados são filtradas por padrão. A PoC não pede QUERY_ALL_PACKAGES nem inventaria os apps pessoais. |
| API 36 (Android 16, Samsung SM-A155M) | Aparelho usado na Missão 003; não recebeu DPC, Profile Owner ou restrição de instalação. Fluxos administrativos da Missão 004 não foram testados fisicamente nele. |

O botão de recuperação abre `Settings.ACTION_VPN_SETTINGS` e apresenta instruções para as telas do sistema, que podem variar por fabricante. [Intent de configurações VPN](https://developer.android.com/reference/android/provider/Settings#ACTION_VPN_SETTINGS).

### Telas, estados e fluxo entregue

1. **Tela principal:** estado da VPN, estado do PIN/espera, explicação das limitações do filtro e botões para ativar, desativar, administrar PIN, abrir orientação de Always-on e abrir recuperação do Android.
2. **Ativação sem PIN:** escolha entre configurar PIN delegado, ativar sem PIN ou cancelar; em seguida, diálogo de consentimento VPN oficial.
3. **Configuração/troca de PIN:** campo numérico mascarado, confirmação, orientação para a pessoa de confiança escolher e reter o PIN, sem autofill quando API 26+.
4. **Desativação com PIN:** pedido de espera de 24 h, estado cancelável, indicação do tempo/data de conclusão e confirmação final. A exceção imediata valida PIN em segundo plano e pede confirmação separada.
5. **Gerenciar PIN:** trocar ou remover exige PIN atual; remover cancela solicitação pendente. Erros recebem aviso e limitação progressiva local.
6. **Always-on e recuperação:** instruções acessíveis e atalho para Configurações VPN. A recuperação explica como desligar Always-on/Lockdown e desconectar; também documenta forçar parada/desinstalação pelo Android.

Requisitos para a interface definitiva da Maritaca: não ocultar o status nem os limites administrativos; distinguir PIN local de política Android; exibir prazo e botão de cancelamento; manter confirmação antes de desligar; apresentar claramente o caminho de emergência; não sugerir que o app impede remoção; não coletar contato ou nome da pessoa de confiança.

### Preparação da homologação pendente

| Ensaio | Procedimento seguro e critério |
|---|---|
| Reinicialização/Always-on | Em janela com acesso físico ao Samsung, ativar VPN pela UI; em Configurações ativar somente Always-on e manter Lockdown desligado; reiniciar voluntariamente; confirmar notificação/estado e resolução de `example.org`, depois conferir o bloqueio de `example.com`. Restaurar Always-on ao estado anterior. |
| Espera persistente | Com PIN de teste guardado pelo homologador, iniciar pedido, fechar/abrir app e confirmar que pedido e prazo permanecem; cancelar e repetir; validar liberação somente após 24 h com relógio normal. Não mudar a hora durante uso real. |
| Estabilidade prolongada | Manter VPN ativa por ao menos 8 h em Wi‑Fi controlado; conferir periodicamente navegação permitida e ausência de encerramento/erro persistente, sem visitar apostas. Registrar modelo, build, rede e horários, sem gravar consultas. |
| Bateria | Fazer períodos comparáveis de 24 h com e sem VPN, mesma rede, brilho e uso; registrar somente consumo agregado do Android e estado do serviço, não destinos ou histórico. Não alegar economia/neutralidade sem comparação repetida. |
| Recuperação/falha | Testar desligamento pelo app, revogação via Configurações VPN, perda/restauração de rede e esquecer PIN num aparelho de ensaio; confirmar que a recuperação do Android restaura `example.org`. Nenhum Lockdown ou Device Owner no aparelho pessoal. |
| DNS criptografado/IP direto | Em navegador de teste, comparar DNS seguro ligado/desligado usando somente `example.com` e `example.org`; documentar que DoH/DoT pode contornar. Testar endereço IP apenas com endpoint de documentação/infra de teste controlado; não acessar destino de aposta nem inferir filtragem por domínio a partir de IP. |

Nenhum desses ensaios físicos longos, de reboot ou de consumo foi executado na Missão 004; o Samsung não foi conectado por ADB nesta etapa. A tabela é protocolo futuro, não resultado homologado.

### Build e testes da Missão 004

- Build Gradle convencional, comando `:app:testDebugUnitTest :app:assembleDebug`, usando `GRADLE_USER_HOME`, SDK e chave debug já existentes no diretório da PoC; a opção `-Pkotlin.compiler.execution.strategy=in-process` evita tentar criar arquivos do daemon Kotlin no perfil global sem acesso. Resultado: `BUILD SUCCESSFUL`.
- JUnit: **27 aprovados, 0 falhas, 0 ignorados**; os 6 testes novos cobrem validação de PIN, PBKDF2/sal, hex, algoritmo por API, prazo de reflexão e progressão de espera por erros.
- APK debug 0.4.0-poc: `app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `43940c17868324899a66cfdb52a8c14c0317eff2b3dc8feb6cb891fc81beaaa0`. Certificado debug SHA-256 `001151561069e6d5fd190555ad6757cf997e1b229688d4a11c256876959c905d`. APK local, não instalado no Samsung nesta missão e não distribuído.
- Android Gradle reportou avisos não fatais sobre escrita de analytics em `C:\Users\User\.android` e leitura de SDK XML versão 4. O build não dependeu de modificar esses locais. Não foram alteradas permissões, ACL, propriedade ou configuração global.

### Diagnóstico de integridade e autoria Git

Auditoria GouveaTech Code Audit 1.1.0, política local `git-guard/policy.json`, limite `origin/main..HEAD`: **26 achados HIGH**, compostos por 20 campos de identidade inesperados e 6 trailers de coautoria não autorizados. Os achados estão concentrados nestes 10 commits históricos:

| Commit | Assunto resumido | Autor e committer gravados | Trailer Claude |
|---|---|---|---|
| `c38671d85019` | preparação de venda do VOZLUME Windows | `Angelo Gouvea <atelieangelogouvea@gmail.com>` | Não |
| `e3bb92bb8116` | licença offline do VOZLUME | mesma identidade de e-mail pessoal | Não |
| `8af822239fd6` | política e textos de venda direta | mesma identidade de e-mail pessoal | Não |
| `157dda1821d4` | licenciamento/oferta privada do VOZLUME 0.1.5 | mesma identidade de e-mail pessoal | Não |
| `ba6302a00fbe` | checkout VOZLUME/QR Studio Pro | mesma identidade de e-mail pessoal | Sim |
| `9d12dba056a6` | páginas públicas do VOZLUME | mesma identidade de e-mail pessoal | Sim |
| `791d355f5e32` | padrão de publicação de software | mesma identidade de e-mail pessoal | Sim |
| `473f4e3e3c75` | páginas jurídicas do VOZLUME | mesma identidade de e-mail pessoal | Sim |
| `99f700bed0ae` | URL canônica/sitemap | mesma identidade de e-mail pessoal | Sim |
| `2fca0a1b0a8e` | Analytics com consentimento no site | mesma identidade de e-mail pessoal | Sim |

Em todos os 10, o nome gravado é Angelo Gouvea, mas o e-mail pessoal não coincide com a única identidade autorizada pela política (`256850759+angelogouvea-lab@users.noreply.github.com`). Nos seis indicados, a mensagem contém `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. A auditoria detecta os valores de metadados; sozinha, não verifica identidade civil, contribuição efetiva nem autoria do conteúdo. Os diffs são mudanças de site, legal, checkout/Commerce e licença do VOZLUME, não código do bloqueador. Isso não é, por si só, prova de violação de copyright/licença de dependência externa. Não foram adicionadas nem removidas declarações de licença ou copyright nesta missão.

Os quatro commits da PoC (`625f8e6`, `eb53114`, `86d9553`, `5cb9b83`) não aparecem nesses 26 achados e usam a identidade autorizada. A ref local `origin/missao-093a-vozlume-site` já aponta para `2fca0a1`, contendo os commits históricos acima; ela é uma fotografia do último fetch, não prova do estado atual do servidor. O intervalo `origin/main..HEAD` mistura o histórico da branch do site com as quatro missões locais da PoC. Não houve fetch nem publicação nesta auditoria.

`guard.py status` informa ausentes os hooks `commit-msg`, `pre-commit` e `pre-push`; `core.hooksPath` não está definido. A skill Code Audit foi seguida para scan e metadados. Hooks não foram instalados porque isso não foi pedido. Nenhum histórico foi reescrito: os achados dizem respeito a commits antigos e a ref local conhecida como origin, então uma correção de histórico seria operação separada e poderia alterar histórico compartilhado. Não fazer push, tag ou release enquanto o audit de `origin/main..HEAD` continuar encontrando essas ocorrências.
