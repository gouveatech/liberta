# Plano de distribuição — pendente de aprovação

## Canais preparados

- Repositório pretendido: `github.com/gouveatech/liberta`.
- Download futuro: página oficial GouveaTech ainda a ser definida.
- Google Play: avaliar elegibilidade e política para o uso de `VpnService`; não presumir aprovação.
- Artefato futuro: APK `release` assinado, checksum SHA-256, certificado e instruções de instalação/atualização.

Nenhum canal está ativo e nenhum APK ou repositório foi publicado.

## Nome e identificador — checagem preliminar

Checagem em 29/11/2026: a busca do GitHub para `liberta` dentro de `gouveatech` retornou zero repositórios. Isso não reserva o nome nem exclui repositório privado. A amostra da Play Store encontrou homônimos, incluindo [Liberta Play](https://play.google.com/store/apps/details?id=com.liberta.LibertaPlay), de educação financeira. A amostra não demonstra disponibilidade nem substitui busca por categoria.

O [portal de busca do INPI](https://servicos.busca.inpi.gov.br/marcas) está acessível, mas esta execução não concluiu uma pesquisa por radical e classe para `LIBERTA`; não há conclusão de disponibilidade jurídica. O INPI recomenda pesquisa por radical, aproximação fonética e classe de atividade ([orientação oficial](https://www.gov.br/inpi/pt-br/plataforma-integrada-de-atendimento/logica-dos-servicos)). Portanto, o nome aprovado **LIBERTA** permanece inalterado, mas a disponibilidade de marca continua não liberada; realizar busca completa no INPI/TMview e análise jurídica antes de investir em distribuição.

Identificador Android: `br.com.gouveatech.liberta`, coerente com o domínio institucional e já usado pelo pacote local. Alterar package name depois de publicação criaria outro aplicativo.

## Checklist de release

- Confirmar a aprovação final da licença PolyForm Noncommercial 1.0.0 preparada em LICENSE, aviso de copyright e escopo do código próprio.
- Aprovar a política de privacidade em português e inglês, definir bases legais e público etário, confirmar que liberta@gouveatech.dev.br e privacidade@gouveatech.dev.br estão operacionais e publicar a URL estável prevista.
- Preservar THIRD_PARTY_NOTICES.md e os textos de licença de terceiros; a licença PolyForm não se aplica a bibliotecas ou à lista de domínios.
- Definir apoio oficial e segurança de produto com canais monitorados.
- Gerar chave exclusiva, proteger backups e validar recuperação; nenhuma chave ainda foi criada.
- Executar revisão independente de segurança e revisão jurídica do filtro/lista.
- Homologar em aparelhos reais, TalkBack, OEM, troca de rede, Always-on, reinicialização, bateria e recuperação.
- Declarar o uso do `VpnService` na ficha e justificar o tipo de foreground service no Play Console; passar pela revisão específica da Play.
- Reconfirmar target API e declaração de dados imediatamente antes do envio.
- Assinar release, verificar certificado e pacote, calcular SHA-256, anexar notas e publicar só após aprovação expressa.
- Oferecer canal de atualização oficial e processo de retirada de build vulnerável.

O candidato atual não satisfaz os requisitos de publicação. Na consulta de 29/11/2026, a Play determina target API 36 para novos apps e atualizações desde 31/08/2026; o candidato usa API 36, mas isso não garante elegibilidade. A política de `VpnService` requer que a função VPN seja central e declarada, com divulgação e consentimento apropriados; apps com target API 34+ também devem declarar os tipos de foreground service no Play Console. A classificação Android `systemExempted` tem como caso previsto uma VPN configurada nas Configurações do sistema. Revalidar todos esses requisitos próximo da submissão.

## Fontes consultadas em 29/11/2026

- [Google Play — política de VpnService](https://support.google.com/googleplay/android-developer/answer/12564964?hl=pt-BR)
- [Google Play — política de privacidade](https://support.google.com/googleplay/android-developer/answer/18265346?hl=pt-BR)
- [Google Play — target API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=pt-BR)
- [Android — tipos de foreground service](https://developer.android.com/develop/background-work/services/fgs/service-types#system_exempted)
- [Android — backup automático e transferências entre dispositivos](https://developer.android.com/identity/data/autobackup)
- [Android — requisitos de target SDK para Google Play](https://developer.android.com/google/play/requirements/target-sdk)
- [Android — build para release](https://developer.android.com/build/build-for-release)
- [Android — assinatura de aplicativos](https://developer.android.com/studio/publish/app-signing)
- [INPI — guia básico de marcas e busca prévia](https://www.gov.br/inpi/pt-br/servicos/marcas/guia-basico)
