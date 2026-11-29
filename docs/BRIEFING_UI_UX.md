# Briefing de UI/UX — LIBERTA

## Identidade aprovada

- **Nome:** LIBERTA
- **Slogan:** Sua vida vale mais.
- **Assinatura:** Uma iniciativa social da GouveaTech.
- **Campanha:** Sua vida vale mais que qualquer aposta.
- **Modelo:** gratuito, sem anúncios, assinaturas ou comercialização de dados.
- **Direção visual provisória:** conceito de escudo com cadeado aberto, para comunicar apoio e autonomia. A identidade visual definitiva será criada pela Maritaca; este briefing não define logotipo, paleta ou sistema visual final.

## Princípios de experiência

- Instalação voluntária e consentimento explícito no diálogo VPN do Android.
- Configuração guiada em português brasileiro, sem ADB, depuração USB ou depuração Wi-Fi para a pessoa usuária.
- Explicar em linguagem direta o alcance do filtro DNS e suas limitações antes da ativação.
- Estado da proteção sempre visível, com indicador textual e acessível.
- Não sugerir que o PIN impede desinstalação, que o app controla todo o tráfego ou que substitui o Android Enterprise.
- Não coletar cadastro, histórico de navegação, credenciais, contatos ou identidade da pessoa de confiança.
- Apresentar recuperação pelas Configurações do Android em todos os estados relevantes.

## Fluxo de configuração inicial

1. **Boas-vindas:** LIBERTA, slogan, finalidade de apoio e gratuidade.
2. **Como funciona:** explicar que uma VPN local filtra DNS convencional UDP/53 e que DoH/DoT, IP direto, outra VPN e desativação pelo sistema podem contornar o filtro.
3. **Pessoa de confiança (opcional):** oferecer configuração de PIN com a pessoa escolhida, ativação sem PIN ou cancelamento. Não pedir nome, telefone ou conta dessa pessoa.
4. **Consentimento Android:** solicitar o diálogo oficial de conexão VPN somente após ação explícita. Informar que o sistema mostrará o ícone/notificação de VPN.
5. **Confirmação:** mostrar proteção ativa ou explicar o erro com próximo passo claro.

## Painel de proteção

- Nome LIBERTA e assinatura institucional.
- Estado: “Proteção ativa”, “Proteção desativada”, “Aguardando consentimento” ou mensagem específica de falha.
- Ações: ativar, solicitar desativação, cancelar solicitação, gerenciar PIN, orientação opcional para VPN sempre ativa e recuperação nas Configurações.
- Aviso persistente de que o filtro não bloqueia todo o tráfego e não impede a remoção do app.
- Evitar listas de domínios visitados; o produto não mantém histórico.

## Administração por pessoa de confiança

- Configuração e alteração do PIN devem ocorrer com a pessoa de confiança presente, em campo numérico mascarado, sem registro em analytics ou logs.
- Mostrar que o PIN é uma barreira dentro do LIBERTA, não uma credencial de administração do Android.
- Confirmar criação, troca e remoção do PIN sem exibir o valor digitado novamente.
- Informar o limite de tentativas e o tempo restante de bloqueio local com texto claro.
- Esquecimento do PIN não deve levar a recuperação remota, coleta de identidade ou promessa de bloqueio do sistema: oferecer as Configurações VPN e explicar a consequência.

## Solicitação de desativação e contagem regressiva

- Com PIN configurado, explicar antes da confirmação que a espera voluntária é de 24 horas.
- Exibir data/hora estimada, tempo restante legível e botão “Cancelar solicitação”.
- Após o prazo, solicitar confirmação final e validação prevista pelo fluxo atual.
- Oferecer o caminho de exceção da pessoa de confiança conforme a implementação; apresentar esse caminho separadamente do pedido de reflexão.
- Avisar que mudar a hora do aparelho pode alterar o prazo e que limpar dados, forçar parada ou desligar a VPN nas Configurações pode contornar a barreira local.

## Estados de erro

- **Consentimento negado:** “A proteção não foi ativada. Você pode tentar novamente quando quiser.”
- **VPN ocupada por outro app:** explicar que o Android aceita uma VPN ativa por perfil/usuário e orientar a verificar Configurações; não desativar a outra VPN automaticamente.
- **Sem rede ou sem DNS disponível:** distinguir proteção ativa de resolução indisponível; orientar reconexão e apresentar recuperação do sistema.
- **Falha ao iniciar serviço:** manter diagnóstico local sem registrar destinos, oferecer nova tentativa e atalho para recuperação.
- **PIN incorreto/bloqueado:** não repetir nem revelar PIN; mostrar tentativa recusada ou tempo de espera restante.
- **Falha ao gravar pedido:** informar que o prazo não foi salvo e não apresentar contagem regressiva como ativa.
- **Always-on/Lockdown:** explicar que Always-on é uma opção do Android e voluntária; alertar para não ligar “Bloquear conexões sem VPN” nesta PoC, pois ela não encaminha todo o tráfego.

## Orientações de recuperação

- Atalho visível para Configurações de VPN do Android e passos em português brasileiro.
- Explicar como desconectar a VPN, desligar Always-on quando configurado e restaurar conectividade.
- Orientar a pessoa a conferir que “Bloquear conexões sem VPN” permaneça desligado para esta PoC.
- Nunca esconder o app, impedir acesso às Configurações ou dificultar recuperação legítima.
- Não recomendar factory reset para recuperar um app convencional.

## Acessibilidade

- Compatibilidade com TalkBack, nomes acessíveis para controles e anúncio de mudanças de estado.
- Ordem de foco lógica e navegação por teclado/switch access.
- Alvos de toque de pelo menos 48 dp, espaçamento adequado e nenhuma ação dependente de gesto exclusivo.
- Contraste conforme WCAG 2.2 AA para texto e componentes; estado não comunicado apenas por cor ou ícone.
- Respeitar escala de fonte e tamanho de exibição do Android; evitar texto cortado em português.
- Linguagem simples, frases curtas, datas locais e prazos com unidade explícita.
- Diálogos de consentimento e desativação sem pressão, culpa ou padrões enganosos.

## Entrega da Maritaca

Este documento descreve conteúdo, fluxos e requisitos. A Maritaca pode propor sistema visual, tipografia, paleta, ilustrações e protótipo navegável, preservando a identidade aprovada, a transparência da proteção e os caminhos de recuperação.
