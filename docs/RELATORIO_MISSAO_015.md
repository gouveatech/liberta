# Relatório — Missão 015

- **Projeto:** LIBERTA
- **Data:** 30/11/2026
**Escopo:** retificação da identidade institucional e preparação documental da licença source-available.

## Resultado

A razão social canônica adotada é **GOUVEATECH SOLUCOES EM SOFTWARE LTDA**; o nome comercial continua **GouveaTech**. CNPJ: **67.918.261/0001-66**. Município: **Indaiatuba/SP**.

Os documentos correntes do LIBERTA foram preparados com essa identificação. A antiga minuta MIT foi marcada como rejeitada e seu texto não é oferecido. O código próprio está preparado sob **PolyForm Noncommercial License 1.0.0**. A classificação é **source-available com licença não comercial**; o projeto não é apresentado como open source aprovado pela OSI.

## Origem histórica da forma incorreta

O histórico Git aponta estas primeiras introduções localizadas da expressão `GOUVEATECH LTDA`:

| Projeto e arquivo | Commit de introdução | Data |
|---|---|---|
| GouveaTech: `docs/architecture/P4-COMMERCE-PRODUCAO-E-NFSE.md` | `0441cb3ae49430faf51d9b932b77e3843fc58d83` | 05/11/2026 |
| GouveaTech: `tools/estudio/estudio-app/termo-voz-modelo.json` | `628b511204f674154406c105c61c894a6bcfbfa3` | 01/11/2026 |
| KAFLOW: quatro arquivos públicos em `themes/kaflowweb/` | `a1909855233acbd09baf37682c06099c39673e17` | 12/07/2026 |
| KAFLOW: documentos de integração Pagar.me em `docs/integrations/pagarme/` | `626b25a7b6f6feaefcfee3a2e4da9a463e32fd1f` | 06/08/2026 |
| GouveaTech Agency: documentos atuais de registro/inventário e um relatório de missão | `5b9c762363181b17668b7314c775048eae4b06d0` | 27/11/2026 |

As datas e commits vêm de `git log -S`/`-G` nos arquivos citados. A grafia já correta em páginas institucionais ativas não foi alterada sem necessidade.

## Correções e ocorrências preservadas

- **GouveaTech monorepo:** corrigidos os dois arquivos da tabela acima.
- **KAFLOW:** corrigidos `_theme.php`, `terms.php`, `privacy.php` e `contact.php`, além dos documentos correntes de integração Pagar.me: `README.md`, `01-termos-de-uso.md`, `02-politica-de-privacidade.md`, `03-politica-de-cancelamento.md`, `04-politica-de-reembolso.md`, `05-contato.md` e `08-rodape.md`.
- **GouveaTech Agency:** corrigidos `docs/registro-inpi/README.md` e a identificação D2 em `docs/registro-inpi/INVENTARIO-E-TITULARIDADE.md`.
- **LIBERTA:** corrigidos os documentos correntes de privacidade, copyright, licença, distribuição e assinatura. O adendo datado da Missão 014 em `docs/RELATORIO_MISSAO_013.md` foi preservado como registro histórico.
- Páginas atuais examinadas do site institucional, QR Studio, QR Studio Android, VOZLUME, Commerce, GouveaTech Code Audit e `.github` já usam a razão social correta ou não a declaram. Nenhum arquivo desses projetos precisou de alteração nesta missão.

Relatórios de missões e pendências históricas foram mantidos intactos, inclusive `docs/propriedade-intelectual/RELATORIO-PI-001.md` no monorepo e os relatos da Agency que descrevem decisões passadas. Também permanecem intocados dois snapshots de recuperação, identificados pelos branches `recovery/git-rescue-20261101-gouveatech` e `recovery/git-rescue-20261101-kaflow-m025`; eles contêm cópias antigas, mas não são as árvores ativas corrigidas. Não se reescreveu histórico Git.

## Banco de dados

Nenhuma linha de banco foi alterada. A configuração local consultada pelo KAFLOW aponta para ambientes de desenvolvimento/recuperação e emite aviso; além disso, os registros `companies` são dados de empresas clientes isolados por `company_id`, não um cadastro institucional global. Sem uma identificação segura de um registro exclusivamente institucional, atualizar essas tabelas poderia alterar dados de cliente.

## Licenças e dependências

- `LICENSE` contém a linha `Required Notice:` do titular, seguida do texto integral da PolyForm Noncommercial 1.0.0, sem edição do corpo oficial. A URL informada pelo proprietário retorna 404 nesta consulta; a cópia foi conferida com a [versão 1.0.0 do repositório oficial PolyForm](https://github.com/polyformproject/polyform-licenses/blob/1.0.0/PolyForm-Noncommercial-1.0.0.md).
- `COPYRIGHT.md` registra titular, ano e escopo. `THIRD_PARTY_NOTICES.md` separa expressamente código próprio e material de terceiros.
- A lista `ShadowWhisperer/BlockLists` continua sob Unlicense, com o texto original preservado. A planilha do Ministério da Fazenda foi apenas consultada e não foi incorporada; seus termos CC BY-ND não se aplicam à lista incluída.
- A resolução offline de `releaseRuntimeClasspath` terminou sem falhas. Os componentes AndroidX, Google Material e Kotlin usados pelo APK têm termos Apache 2.0 e permanecem identificados como material de terceiros; o texto Apache está em `docs/licenses/Apache-2.0.txt`.
- O grafo de testes tem dependências com licenças próprias — incluindo MIT, BSD, EPL, Unicode, Bouncy Castle e CDDL/GPL com Classpath Exception — não equivalentes à licença do aplicativo. A exceção CDDL/GPL está somente na configuração de testes e não no runtime de release observado. Os avisos originais de cada dependência permanecem aplicáveis.

As dependências não concedem direitos comerciais sobre o código próprio do LIBERTA. Antes de distribuir, revisar o pacote e os avisos de terceiros do artefato final. A restrição de uso comercial da PolyForm é incompatível com a definição OSI de open source, que não permite restringir um campo de atuação; por isso, a descrição aprovada é source-available, não OSI-approved open source.

## Privacidade

`docs/PRIVACIDADE_MINUTA.md` e `docs/PRIVACY_POLICY_DRAFT.md` são minutas completas, em português e inglês, vinculadas ao candidato local 0.5.0-rc.1. Elas descrevem processamento local, DNS, diagnóstico exportável, terceiros, retenção, limitações, direitos, apoio à saúde e recuperação.

Os endereços `liberta@gouveatech.dev.br` e `privacidade@gouveatech.dev.br` ainda não foram confirmados como operacionais; a URL de privacidade também não está publicada. As minutas não devem ser declaradas vigentes nem publicadas até que esses canais e a página estejam funcionais e a revisão defina bases legais, público etário, atendimento de titulares e retenção das mensagens recebidas.

## Assinatura de produção

`docs/ASSINATURA_RELEASE.md` propõe duas mídias removíveis independentes, ambas protegidas por BitLocker To Go, em locais físicos distintos, com senha e recuperação guardadas separadamente. É uma proposta sem contratação de cofre corporativo. Não foi confirmada a existência das mídias, a criptografia, o mecanismo de recuperação ou a custódia; nenhuma keystore foi gerada.

Antes de gerar a chave, o proprietário precisa aprovar os destinos e a recuperação, confirmar que a senha PKCS#12 terá guarda e recuperação testáveis e aprovar o certificado RSA-4096/PKCS#12 com validade de 30 anos. O procedimento usa variáveis no processo de build e não versiona credenciais.

## Pendências de aprovação

1. Aprovar ou solicitar ajustes no texto oficial PolyForm preparado em `LICENSE`, no aviso de copyright e no escopo de aplicação apenas ao código próprio.
2. Aprovar as duas minutas de privacidade e decidir identificação do controlador, bases legais, faixa etária/classificação e fluxo de atendimento LGPD.
3. Confirmar quando os e-mails estiverem criados e monitorados e quando a URL estiver publicada.
4. Aprovar as mídias removíveis cifradas propostas, sua custódia física e a estratégia de recuperação antes de qualquer geração de chave.
5. Aprovar os parâmetros e a identificação do certificado de produção.

## Homologação física

O Samsung não foi acessado nesta missão e a VPN não foi alterada. O ciclo real de 24 horas permanece sem resultado novo nesta execução; seu término deve ser registrado a partir da observação já autorizada, sem reiniciar o ensaio.
