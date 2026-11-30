# LIBERTA — minuta de política de privacidade

**Versão:** 1.0 — minuta para aprovação institucional e revisão jurídica<br>
**Revisada em:** 30/11/2026<br>
**Vigência:** não vigente; preencher a data somente após aprovação e publicação<br>
**URL pública:** `[PREENCHER URL OFICIAL ESTÁVEL ANTES DA DISTRIBUIÇÃO]`

> Este documento descreve o candidato Android `0.5.0-rc.1` (`versionCode 5`) verificado no código local. É uma minuta, não uma declaração de conformidade jurídica. Não publicar nem usar como política definitiva até preencher os campos institucionais, confirmar os fluxos e aprovar a revisão jurídica.

## 1. Quem responde pelo LIBERTA

O LIBERTA é uma iniciativa social da GouveaTech. Antes da publicação, deve ser confirmada a entidade que determina as finalidades e os meios do tratamento em cada atividade e preenchidos:

- **Controlador ou responsável a confirmar:** `[RAZÃO SOCIAL/NOME E IDENTIFICAÇÃO]`
- **CNPJ, se aplicável:** `[PREENCHER]`
- **Endereço institucional:** `[PREENCHER]`
- **Canal de privacidade e solicitações LGPD:** `[E-MAIL OU FORMULÁRIO OFICIAL A APROVAR]`
- **Encarregado, se aplicável:** `[IDENTIFICAÇÃO E CANAL, OU JUSTIFICATIVA JURÍDICA PARA DISPENSA]`

Não foram inventados contatos. Sem esses dados e um canal funcional, esta minuta não está pronta para publicação.

## 2. Finalidade e funcionamento

O LIBERTA é um aplicativo Android gratuito que permite à pessoa usuária ativar voluntariamente uma barreira local para determinados domínios relacionados a apostas. Não exige cadastro e, nesta versão, não tem serviço de conta, painel remoto ou backend do projeto. A lista de bloqueio é embarcada no aplicativo e funciona offline; esta versão não envia consultas de atualização da lista ao projeto.

Quando a pessoa autoriza a VPN do Android, o aplicativo processa temporariamente nomes de domínio encontrados em consultas DNS convencionais para compará-los com a lista local. Nomes permitidos são encaminhados ao resolvedor DNS disponibilizado pela rede ativa; consultas correspondentes à lista recebem a resposta de bloqueio implementada pelo aplicativo. Esse processamento transitório não é um histórico de navegação e não é gravado no diagnóstico.

O filtro não inspeciona o conteúdo HTTPS, não instala certificados de inspeção e não acompanha mensagens, conversas, credenciais ou atividade geral do navegador. DNS privado, DNS sobre HTTPS (DoH), outros protocolos não cobertos, outra VPN e acesso direto por IP podem não passar pelo filtro. O LIBERTA não promete bloqueio integral de todas as formas de acesso.

## 3. Informações processadas no aparelho

### 3.1 Configurações e administração local

O armazenamento privado do aplicativo pode manter escolhas e estado necessários ao funcionamento, incluindo configuração inicial e estado da proteção. Se a administração delegada for configurada, o aplicativo mantém localmente o sal e o resultado derivado do PIN (não o PIN em texto), o algoritmo usado, contador de tentativas e dados temporais necessários ao bloqueio temporário e ao período de reflexão. O PIN aceito tem de 8 a 12 dígitos. O código usa preferências privadas do aplicativo; esta minuta não afirma que esses valores sejam criptografados por uma chave do Android Keystore.

O aplicativo não solicita nem armazena nome, telefone, e-mail ou outra identidade da pessoa de confiança. Ela administra o PIN voluntariamente e fora do aplicativo.

### 3.2 Diagnóstico operacional local

O aplicativo pode registrar eventos técnicos para diagnosticar inicialização e estado do serviço VPN, disponibilidade e tipo geral da rede, mudanças do túnel, tentativas de recuperação, falhas, latência agregada e profundidade da fila. Cada linha pode conter horário civil e monotônico, identificador aleatório de sessão, código de evento, contadores, rótulo de transporte/rede e classe simples de exceção.

O log não aceita nomes consultados, URLs, endereços IP, conteúdo de pacotes, texto de exceção ou credenciais. O arquivo é limitado a 200 eventos e 64 KiB e, normalmente, descarta registros com mais de 14 dias conforme o relógio do aparelho. Uma mudança do relógio para o passado pode fazer registros com data futura permanecerem até a rotação por quantidade/tamanho. A exportação só ocorre se a pessoa tocar na ação correspondente e escolher um destino no seletor de arquivos do Android. O arquivo exportado contém dados operacionais e horários; a pessoa deve revisá-lo antes de compartilhá-lo. Depois da exportação, o destino escolhido aplica sua própria retenção e controles.

### 3.3 Dados de rede tratados em memória

Durante a proteção, o nome presente em uma consulta DNS pode ser lido em memória para a decisão local. O aplicativo não o acrescenta ao log nem mantém uma lista de sites visitados. Para nomes permitidos, o resolvedor DNS escolhido pelo Android/rede e a operadora ou administradora dessa rede podem receber a consulta e dados técnicos de rede necessários à resposta, segundo seus próprios serviços e políticas. O LIBERTA não controla nem escolhe necessariamente esse resolvedor.

## 4. Dados que o projeto não recebe

Na versão descrita, o projeto não recebe um fluxo de telemetria do aplicativo. O LIBERTA não envia ao backend do projeto histórico de navegação, domínios consultados, URLs, endereços IP, conteúdo HTTPS, mensagens, credenciais, PIN, nome/contato da pessoa usuária ou da pessoa de confiança. Não há conta obrigatória, anúncios, assinatura, analytics ou comercialização de dados.

O uso de uma VPN local não significa que o tráfego web seja enviado a um servidor do LIBERTA. A permissão de Internet é usada pelo motor DNS coberto pela implementação e para abrir páginas externas quando a pessoa solicita ajuda.

## 5. Compartilhamentos e serviços de terceiros

O projeto não recebe nem compartilha rotineiramente os dados locais descritos acima. Há comunicações iniciadas pelo sistema ou pela própria pessoa usuária:

- Android e o fabricante do aparelho fornecem o sistema VPN, a conectividade e os controles do aplicativo, sob as políticas próprias deles.
- O resolvedor DNS da rede ativa e a operadora/rede podem receber consultas DNS permitidas e metadados de conexão necessários.
- Ao tocar em Ajuda, o aplicativo pode abrir no navegador a página oficial do Ministério da Saúde sobre apostas e saúde. Ao tocar em CVV 188, abre o discador do Android; o aplicativo não inicia a chamada. Navegador, site e serviço telefônico são independentes e aplicam suas próprias regras.
- Se a pessoa exportar o diagnóstico, o provedor escolhido no seletor Android recebe o arquivo por ação explícita da pessoa.

Esta versão não declara transferência internacional feita pelo projeto. O tratamento eventualmente realizado por Android, fabricante, rede, navegador, resolvedor, destino escolhido ou serviço externo depende desses provedores e pode ocorrer segundo as condições e a localização dos respectivos serviços.

## 6. Permissões, segurança e limitações

O aplicativo declara permissões de Internet e estado da rede e usa o serviço oficial `VpnService`. A proteção só é iniciada após a solicitação e o consentimento apresentados pelo Android. O ícone/indicador de VPN e a notificação do sistema podem tornar a proteção visível. A pessoa pode revogar a autorização pelas configurações do Android.

Os dados do app ficam na área privada gerenciada pelo Android. O manifesto desativa backup do aplicativo e as regras de backup/transferência excluem os domínios de dados declarados; o comportamento não foi homologado em todos os fabricantes e fluxos de migração. Isso não impede cópia de um arquivo que a pessoa exportou, captura de tela, acesso por aparelho comprometido ou processamento feito pelo sistema e por serviços externos.

O PIN e o período de reflexão são barreiras internas à interface; não impedem o proprietário do aparelho ou o Android de forçar parada, limpar dados, revogar a VPN ou desinstalar o app. Uma pessoa com acesso privilegiado ao aparelho, malware ou outro aplicativo VPN pode afetar a proteção. O LIBERTA não substitui tratamento médico ou psicológico nem garante que todo acesso a apostas será bloqueado.

## 7. Retenção, acesso e exclusão

- **Configurações e administração:** permanecem na área privada do app enquanto forem necessárias à configuração e proteção, até a pessoa limpar os dados do aplicativo, desinstalá-lo ou o sistema removê-los. Não há conta remota para sincronização.
- **Diagnósticos:** a rotação mantém no máximo 200 entradas e 64 KiB e descarta registros com mais de 14 dias conforme o relógio do aparelho; data futura causada por ajuste do relógio pode permanecer até o limite de quantidade/tamanho. A pessoa também pode remover os dados do app pelas configurações Android.
- **Exportações:** depois de salvar, a exclusão depende do destino escolhido pela pessoa, que deve administrar o arquivo nesse destino.

Limpar os dados ou desinstalar o LIBERTA também remove configurações e administração delegada e pode interromper a proteção. A pessoa deve conferir a tela VPN do Android e utilizar o procedimento de recuperação do próprio aparelho. O sistema operacional pode manter temporariamente dados técnicos fora do controle do app segundo suas próprias regras.

## 8. Direitos da pessoa titular

Solicitações relacionadas a dados pessoais devem ser encaminhadas ao canal institucional a preencher no início desta política. Conforme aplicável ao caso e à legislação, a pessoa poderá solicitar confirmação de tratamento, acesso, correção, anonimização, bloqueio ou eliminação de dados desnecessários/excessivos ou tratados em desconformidade, portabilidade conforme regulamentação, eliminação de dados tratados com consentimento nas hipóteses legais, informações sobre compartilhamento, informação sobre consequências de não fornecer consentimento e revogação de consentimento.

Como os dados funcionais e diagnósticos desta versão permanecem localmente e não são enviados ao projeto, algumas solicitações podem ser atendidas pela própria pessoa no Android; isso não substitui um canal institucional para dúvidas e direitos aplicáveis. As respostas, verificações de identidade e eventuais limitações devem ser definidas pela entidade responsável e pela revisão jurídica. A ANPD informa que pedidos de titulares devem ser dirigidos primeiro ao controlador; isso não limita outros direitos previstos na legislação.

## 9. Crianças e adolescentes

O público pretendido, a faixa etária, a classificação indicativa e a abordagem para crianças e adolescentes ainda precisam ser definidos e revisados antes da distribuição. Esta minuta não afirma autorização para uso por menores, não estabelece base legal específica para esse público e não declara conformidade final. O projeto não deve iniciar distribuição pública antes dessa decisão.

## 10. Alterações e contato

Uma versão pública deverá informar a data de vigência, versão, URL estável e entidade responsável. Alterações materiais serão comunicadas no canal oficial definido pela GouveaTech. A entidade deverá decidir como informar pessoas que já instalaram o app, considerando que esta versão não possui cadastro nem canal de contato dentro do aplicativo.

**Contato de privacidade:** `[PREENCHER ANTES DA PUBLICAÇÃO]`<br>
**Responsável/controlador:** `[CONFIRMAR E PREENCHER]`<br>
**Encarregado, se aplicável:** `[PREENCHER OU REGISTRAR A DECISÃO JURÍDICA]`

## 11. Aprovação necessária

Antes de publicar, aprovar: identidade e papel jurídico do responsável; base legal de cada tratamento; canal LGPD e fluxo de atendimento; público etário; URL, data e versão; texto de retenção; descrição definitiva de DNS/backup após revisão de código; e revisão jurídica final. Consentimento do Android para a VPN é uma autorização técnica do sistema e não deve ser apresentado automaticamente como definição da base legal da LGPD.

## Referências oficiais

- [Lei nº 13.709/2018 — texto compilado (Planalto)](https://planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm).
- [ANPD — informações para titulares de dados](https://www.gov.br/anpd/pt-br/assuntos/titular-de-dados).
- [ANPD — Guia orientativo para definições dos agentes de tratamento e do encarregado](https://www.gov.br/anpd/pt-br/centrais-de-conteudo/materiais-educativos-e-publicacoes/guia_agentes_de_tratamento_e_encarregado___defeso_eleitoral.pdf).
