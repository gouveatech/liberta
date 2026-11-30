# Minuta de política de privacidade — LIBERTA

**Status:** minuta para revisão jurídica e aprovação institucional. Não é uma política publicada nem substitui a validação de privacidade da Google Play.

## Quem somos e finalidade

LIBERTA é uma iniciativa social gratuita da GouveaTech para apoiar, de forma voluntária, pessoas que desejam criar uma barreira técnica local ao acesso a sites relacionados a apostas. Antes de uma distribuição pública, a GouveaTech deverá preencher e aprovar sua identificação institucional e canal de contato.

## Dados tratados

O aplicativo não exige cadastro e não envia dados a um backend do projeto. Não coleta mensagens, conteúdo HTTPS, credenciais, nome, telefone ou contato da pessoa de confiança, nem mantém histórico de navegação.

No aparelho, pode manter configurações escolhidas pela pessoa usuária, hash com sal do PIN opcional, estado do período de reflexão e um registro operacional local limitado a 200 eventos ou 14 dias. O registro descreve apenas operação técnica da VPN, rede, sessão, falha/recuperação, latência agregada e fila. Não armazena domínios consultados, URLs, endereços IP ou conteúdo de pacotes. A exportação é iniciada voluntariamente no seletor de arquivos do Android.

O filtro encaminha consultas DNS convencionais permitidas ao resolvedor configurado pela rede ativa. O resolvedor e a rede do dispositivo podem receber informações necessárias à resolução de nomes conforme as próprias políticas. O LIBERTA não controla esses serviços de terceiros e não intercepta HTTPS.

## Permissões e VPN

O aplicativo solicita `VpnService` para aplicar o filtro local após o diálogo de consentimento oficial do Android. Não instala certificados de inspeção e não transmite tráfego web geral por um servidor do LIBERTA. A VPN local apenas captura o DNS convencional coberto pela implementação. Android exibe o indicador de VPN enquanto ativa.

## Compartilhamento, publicidade e retenção

O projeto não vende dados, não exibe anúncios e não integra analytics ou publicidade. Dados locais permanecem no aparelho até serem apagados pelo sistema ou pela pessoa usuária. Um arquivo de diagnóstico só sai do app quando a própria pessoa escolhe exportá-lo e seleciona um destino Android.

O manifesto desativa backup e declara regras explícitas para Android 11 ou anterior (`fullBackupContent`) e Android 12 ou posterior (`dataExtractionRules`), excluindo os dados locais de backup na nuvem e transferência Android direta entre dispositivos. Transferências multiplataforma do Android 16 QPR2 não foram homologadas; o projeto não mantém app correspondente para outra plataforma.

## Apoio externo

A tela de ajuda abre páginas oficiais do Ministério da Saúde ou o discador do aparelho para CVV 188, mediante toque. Esses serviços são independentes, aplicam suas próprias regras de privacidade e podem exigir processamento de dados necessário ao atendimento. O LIBERTA não inicia chamadas por conta própria.

## Direitos, exclusão e contato

As configurações e os dados locais podem ser apagados por Configurações do Android, inclusive removendo o aplicativo. Antes da publicação, a GouveaTech deve incluir canal de contato, controlador/responsável, base legal e processo de atendimento a titulares conforme revisão jurídica e LGPD.

## Crianças e adolescentes

O público, faixa etária, classificação e tratamento de dados de crianças/adolescentes precisam ser definidos e revisados antes de publicação. Esta minuta não declara conformidade final nem uma faixa etária autorizada.

## Alterações

Qualquer versão pública deverá ter data, versão, URL estável, identificação do responsável e processo para comunicar atualizações. Esta minuta foi preparada em 29/11/2026 e não está publicada.
