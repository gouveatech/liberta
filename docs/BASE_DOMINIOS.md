# Base de domínios — versão 2026112701

## Conteúdo incorporado

- **Lista de apostas/cassinos/jogos de azar:** snapshot de 9.703 domínios de `ShadowWhisperer/BlockLists`, arquivo `Lists/Gambling`, revisão `e91b2da538b64f7cb45d01d4ddaee74ea225eb18`, publicada no upstream em 27/11/2026. O arquivo original está em `app/src/main/assets/blocklists/gambling-shadowwhisperer.txt` e a licença original em `docs/licenses/ShadowWhisperer-BlockLists-Unlicense.txt`.
- **Integridade:** SHA-256 do snapshot: `9d30c925f0880b5da82ce96402e32332cc71bbe2b334903b1e2d5a3e21aea2b1`. O app valida o hash e a contagem antes de iniciar o filtro.
- **Origem oficial brasileira:** adicionamos a regra de sufixo `bet.br`, sem copiar a planilha de empresas. A página atual do Ministério da Fazenda identifica sua relação como válida “até a vigência da MP nº 1.394/2026”; a MP de 25/09/2026 proibiu a exploração, oferta, intermediação e publicidade de apostas de quota fixa no território nacional. A regra é, portanto, **referência histórica de domínio**, não atestado de autorização atual nem parecer jurídico. O Android bloqueia também qualquer subdomínio terminado nesse sufixo.
- **Teste seguro:** `example.com` é permitido em todas as variantes. O canário reservado `blocked.example` existe somente no build debug e não integra a lista de produção.

## Licenças e classificação

O snapshot de terceiro é distribuído sob Unlicense; o aviso recebido foi preservado junto ao projeto. A lista é global, compilada por terceiros, descrita como sites de cassino, apostas e poker. Ela não informa situação legal por jurisdição nem garante ausência de falsos positivos ou domínios obsoletos. Os seus 9.703 nomes são tratados no app somente como **relacionados a jogos de azar; situação jurídica não classificada**. Não os rotulamos como ilegais ou não autorizados.

A página/CSV do Ministério é publicada sob Creative Commons Atribuição–SemDerivações 3.0 Não Adaptada. Não incorporamos nem transformamos essa planilha. A página consultada passou a apresentar a relação como histórica, e não encontramos uma lista oficial nominal completa de domínios hoje não autorizados. Casos judiciais e atualizações regulatórias exigem revisão humana antes de qualquer classificação.

Não há sincronização de rede nem backend. A base funciona offline e é embarcada no APK. Cada mudança deve criar uma nova versão da base e do app, atualizar o SHA-256 esperado e elevar `versionCode`; o Package Manager do Android valida a assinatura do pacote nas atualizações normais. Não se gera nem se inclui chave de assinatura de produção nesta PoC. O APK debug tem assinatura local de desenvolvimento e não é canal de distribuição.

## Fontes

- [Arquivo Gambling na revisão fixada](https://github.com/ShadowWhisperer/BlockLists/blob/e91b2da538b64f7cb45d01d4ddaee74ea225eb18/Lists/Gambling)
- [Repositório e Unlicense](https://github.com/ShadowWhisperer/BlockLists/tree/e91b2da538b64f7cb45d01d4ddaee74ea225eb18)
- [Empresas autorizadas até a MP 1.394/2026 — Ministério da Fazenda](https://www.gov.br/fazenda/pt-br/composicao/orgaos/secretaria-de-premios-e-apostas/transparencia-ativa-processos-de-autorizacao-de-apostas-de-quota-fixa/empresas-autorizadas)
- [Resumo oficial da MP 1.394/2026 — Ministério da Fazenda](https://www.gov.br/fazenda/pt-br/composicao/orgaos/secretaria-de-premios-e-apostas/medida-provisoria-ndeg-1-394-2026-entenda-as-novas-regras-para-as-apostas-de-quota-fixa)
- [Planilha oficial e licença CC BY-ND 3.0](https://www.gov.br/fazenda/pt-br/composicao/orgaos/secretaria-de-premios-e-apostas/transparencia-ativa-processos-de-autorizacao-de-apostas-de-quota-fixa/planilha-de-autorizacoes-1.csv/view)
