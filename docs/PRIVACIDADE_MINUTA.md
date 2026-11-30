# LIBERTA — política de privacidade

- **Status:** minuta integral para aprovação; não vigente e não pronta para publicação.
- **Versão:** 1.0 — Missão 015.
- **Revisada em:** 30/11/2026.
- **Vigência:** definir somente após aprovação e publicação.
- **URL prevista:** https://gouveatech.dev.br/liberta/privacidade — planejada, ainda não publicada.

> Este texto descreve o candidato Android 0.5.0-rc.1 (versionCode 5) conferido no código local. Os canais de suporte e privacidade estão sendo criados e ainda não foram confirmados como operacionais. Não publicar esta minuta antes de confirmar os canais, disponibilizar a URL, definir as bases legais e o público etário, validar os fluxos e concluir a revisão jurídica.

## 1. Quem responde pelo LIBERTA

O LIBERTA é uma iniciativa social da GouveaTech. A entidade responsável prevista para o projeto é **GOUVEATECH SOLUCOES EM SOFTWARE LTDA**, nome comercial **GouveaTech**, CNPJ **67.918.261/0001-66**, município de **Indaiatuba/SP, Brasil**.

Para fins desta minuta, a GOUVEATECH SOLUCOES EM SOFTWARE LTDA é a controladora proposta dos tratamentos relacionados ao próprio aplicativo. A atribuição de controladora e as bases legais de cada finalidade ainda devem ser confirmadas na aprovação jurídica.

### Canais institucionais em implantação

- Suporte do LIBERTA: **liberta@gouveatech.dev.br** — endereço em criação; não confirmado como operacional.
- Privacidade e direitos de titulares: **privacidade@gouveatech.dev.br** — endereço em criação; não confirmado como operacional.
- Página desta política: https://gouveatech.dev.br/liberta/privacidade — URL planejada, não publicada.

Até confirmação expressa de funcionamento, estes endereços e a URL não devem ser apresentados como canais disponíveis. Esta política não designa os canais do KAFLOW como canais do LIBERTA.

## 2. O que o aplicativo faz

O LIBERTA é gratuito, sem anúncios, assinaturas, cadastro obrigatório ou monetização de dados. A pessoa usuária decide se ativa a proteção e concede a autorização do serviço VPN pelo diálogo oficial do Android.

Quando a VPN local está ativa, o aplicativo lê temporariamente nomes de domínio presentes em consultas DNS convencionais que passam pelo túnel e compara esses nomes com uma lista incluída no próprio aplicativo. A lista funciona offline e, nesta versão, não é atualizada por um servidor do projeto. Uma consulta permitida é encaminhada aos servidores DNS disponibilizados pela rede Android ativa; uma consulta bloqueada recebe uma resposta local de bloqueio.

O aplicativo não inspeciona conteúdo HTTPS, não instala certificado de interceptação, não monitora mensagens ou conversas e não captura credenciais. DNS criptografado, outra VPN, proxy, servidor DNS escolhido diretamente e acesso direto por endereço IP podem não passar por este filtro.

## 3. Informações processadas localmente

### 3.1 Configuração e proteção

O armazenamento privado do aplicativo mantém escolhas de configuração e o estado necessário para a proteção. Se a administração delegada for configurada, o app guarda localmente um salt e o resultado derivado do PIN, o algoritmo, tentativas incorretas, bloqueio temporário, horário e estado de um pedido de desativação. O PIN tem de 8 a 12 dígitos; o app não guarda o PIN em texto simples. O código usa preferências privadas do aplicativo. Esta minuta não afirma que essas preferências sejam criptografadas por uma chave do Android Keystore.

O aplicativo não pede nem armazena nome, telefone ou e-mail da pessoa de confiança. A combinação e o compartilhamento do PIN são feitos voluntariamente fora do aplicativo.

### 3.2 Diagnóstico operacional

O app pode manter um diagnóstico local para identificar eventos operacionais como início do serviço, identificador aleatório da sessão, disponibilidade e tipo geral de rede, estado e mudanças do túnel, falhas, recuperação, latência agregada e profundidade da fila.

Cada entrada contém horário civil e monotônico, identificador aleatório da sessão, código de evento, contadores numéricos, rótulo simples de rede/transporte e, quando houver erro, somente a classe da exceção. O registro não aceita domínios consultados, URLs, endereços IP, conteúdo de pacotes, texto da exceção ou credenciais.

O arquivo retém até 200 entradas e 64 KiB e descarta entradas com mais de 14 dias conforme o relógio do aparelho. Ajustar o relógio para o passado pode fazer um registro com data futura permanecer até a rotação por quantidade ou tamanho. A pessoa pode exportar o arquivo por ação voluntária no seletor de arquivos do Android; o destino escolhido controla sua própria retenção. Revise o arquivo antes de compartilhá-lo.

### 3.3 Consultas DNS em memória

O domínio de uma consulta DNS pode ser processado temporariamente em memória para a decisão local. Ele não é gravado no diagnóstico nem usado para criar histórico de navegação. Consultas permitidas são encaminhadas ao resolvedor disponível na rede ativa. Esse resolvedor, a operadora ou a administração da rede podem receber o domínio consultado e dados técnicos necessários à resposta, conforme seus próprios serviços e políticas; eles não são controlados pelo projeto LIBERTA.

## 4. Informações que o projeto não recebe

Na versão descrita, o LIBERTA não mantém conta ou backend e não transmite ao projeto telemetria, consultas DNS, histórico de navegação, URLs, conteúdo HTTPS, mensagens, credenciais, PIN, nome ou contato da pessoa usuária. Não há anúncios, analytics, assinatura nem comercialização de dados. O aplicativo não envia a lista local ou o diagnóstico a um servidor do projeto.

As consultas DNS permitidas seguem para o resolvedor da rede para que nomes de domínio possam ser resolvidos. Isso é comunicação de rede necessária ao funcionamento do DNS, não envio de histórico ao projeto.

## 5. Compartilhamentos e serviços externos

- Android e o fabricante fornecem a VPN, a conectividade e os controles do aparelho, segundo seus próprios termos e políticas.
- O resolvedor DNS, a operadora ou a rede ativa podem receber consultas DNS permitidas e metadados técnicos de conexão.
- Ao tocar em Ajuda, o aplicativo pode abrir a orientação do Ministério da Saúde sobre apostas e saúde no navegador. O navegador e o site aplicam suas próprias políticas.
- Ao tocar na opção CVV, o app abre o discador Android; não inicia a chamada. A operadora e o serviço telefônico aplicam seus próprios termos.
- Ao exportar o diagnóstico, a pessoa escolhe um destino no seletor Android e inicia a cópia. Esse destino recebe o arquivo e controla sua retenção.
- Quando os canais LIBERTA entrarem em operação, mensagens enviadas voluntariamente para o suporte ou privacidade serão recebidas pelo serviço de e-mail e pela equipe responsável. A configuração, acesso, retenção e resposta desses canais ainda estão pendentes e devem ser definidos antes da publicação desta política.

O projeto não declara uma transferência internacional própria de dados na versão examinada. O tratamento por Android, fabricante, rede, resolvedor, navegador, provedor de e-mail, destino escolhido ou serviço externo depende desses terceiros e de suas práticas.

## 6. Finalidades e bases legais

As finalidades técnicas identificadas são aplicar localmente a lista de bloqueio, manter as escolhas de proteção e permitir diagnóstico operacional local. A base legal adequada a cada tratamento, a função da autorização técnica do Android e os procedimentos para solicitações de titulares devem ser confirmados na revisão jurídica. O diálogo VPN do Android é consentimento técnico do sistema e, por si só, não define a base legal da LGPD.

## 7. Armazenamento, retenção e exclusão

- Configurações e administração permanecem no armazenamento privado do app enquanto forem necessárias, até a pessoa limpar os dados, desinstalar o aplicativo ou o sistema removê-los. Não há sincronização com conta remota.
- O manifesto desativa o backup Android do app. As regras de extração também excluem dados declarados pelo aplicativo; isso não foi homologado em todos os fabricantes e fluxos de migração.
- Diagnósticos seguem o limite de 200 entradas, 64 KiB e 14 dias descrito acima.
- Depois que um diagnóstico é exportado, a pessoa administra a cópia no destino escolhido.

Limpar os dados ou desinstalar o app remove a configuração e a administração local e pode interromper a proteção. A pessoa deve conferir as configurações VPN do Android e usar o procedimento de recuperação do aparelho.

## 8. Direitos das pessoas titulares

Quando aplicável, a LGPD prevê direitos como confirmação de tratamento, acesso, correção, anonimização, bloqueio ou eliminação de dados desnecessários ou tratados em desconformidade, informação sobre compartilhamentos, revogação de consentimento e demais direitos legais.

Como os dados funcionais e os diagnósticos desta versão permanecem no aparelho e não são enviados ao projeto, algumas ações podem ser feitas pela própria pessoa nas configurações do Android. Para solicitações dirigidas à controladora, use o canal de privacidade depois que **privacidade@gouveatech.dev.br** for confirmado como operacional e esta política estiver publicada. O canal ainda não está disponível; esta pendência impede a publicação do texto definitivo.

## 9. Crianças e adolescentes

A faixa etária, a classificação indicativa e a abordagem jurídica para crianças e adolescentes ainda precisam ser definidas. Esta minuta não afirma que o uso por menores esteja autorizado nem estabelece base legal específica para esse público. A distribuição pública deve aguardar essa decisão.

## 10. Segurança

Os dados do app ficam na área privada administrada pelo Android e a permissão de VPN depende de autorização oficial do sistema. O aplicativo não promete resistência contra pessoa proprietária do aparelho, malware ou outra VPN: o Android pode parar o serviço, revogar a VPN, limpar dados ou desinstalar o app. As barreiras de PIN e reflexão são internas ao aplicativo e não são controles administrativos do Android.

O LIBERTA não intercepta HTTPS, não instala certificados e não transmite histórico de navegação ao projeto. A lista pode ficar desatualizada ou conter falsos positivos e não declara o status jurídico de cada domínio. O aplicativo é apoio tecnológico e não substitui atendimento médico ou psicológico.

## 11. Apoio à saúde

A tela Ajuda aponta para a orientação oficial do Ministério da Saúde “Não Aposte Sua Saúde” e disponibiliza uma ação que abre o discador para o CVV. O Ministério orienta a busca por atendimento de saúde; o CVV oferece escuta emocional. São serviços externos, distintos do suporte técnico e do canal de privacidade do LIBERTA. Em uma emergência, procure atendimento de urgência ou SAMU pelo 192. O app não inicia chamadas.

## 12. Alterações e aprovação

Uma versão pública deverá exibir data de vigência, versão, URL estável, canal de privacidade em funcionamento e identificação aprovada da controladora. Alterações materiais serão descritas na página oficial quando ela estiver publicada.

Antes de tornar esta política vigente, aprovar: identificação da controladora; bases legais por finalidade; e-mails ativos e monitorados; URL publicada; fluxo de atendimento a titulares; faixa etária e classificação; retenção de mensagens recebidas pelos canais; e revisão jurídica final.

## Referências

- Lei nº 13.709/2018 — LGPD, texto compilado: https://planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm
- ANPD — informações para titulares: https://www.gov.br/anpd/pt-br/assuntos/titular-de-dados
- ANPD — guia sobre agentes de tratamento e encarregado: https://www.gov.br/anpd/pt-br/centrais-de-conteudo/materiais-educativos-e-publicacoes/guia_agentes_de_tratamento_e_encarregado___defeso_eleitoral.pdf
- Ministério da Saúde — Não Aposte Sua Saúde: https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude
- CVV — telefone 188: https://www.cvv.org.br/
