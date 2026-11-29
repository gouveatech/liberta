# Roadmap do LIBERTA

## 1. Consolidação técnica

- Separar e manter o repositório Android independente.
- Manter build Gradle convencional e testes de regressão.
- Fechar lacunas funcionais do PIN e do prazo de reflexão com testes simulados.
- Manter lista local, licença, hash esperado e procedimento de revisão das atualizações.
- Documentar as limitações de DNS, tráfego, bateria, Android convencional e Samsung.

## 2. Interface e identidade visual

- Entregar o briefing de UI/UX à Maritaca.
- Projetar a identidade definitiva e protótipo navegável mantendo LIBERTA, slogan e assinatura aprovados.
- Validar acessibilidade, mensagens de erro, consentimento e recuperação com pessoas usuárias e de confiança.

## 3. Homologação completa

- Instalação limpa em aparelho de teste, ativação inicial e recuperação sem ADB no fluxo da pessoa usuária.
- Validar reinicialização e VPN sempre ativa com Lockdown desligado.
- Testar troca Wi-Fi/dados móveis e recuperação de rede após falha.
- Executar estabilidade prolongada e comparação de consumo de bateria.
- Exercitar PIN, tentativas, cancelamento, persistência após recriação do processo e prazo usando relógio simulado.
- Manter ensaio real de 24 horas sem manipular o relógio, em dispositivo de teste e com registro apenas de estado agregado.
- Testar DoH/DoT e IP direto sem visitar sites de apostas nem alegar cobertura que não exista.

## 4. Auditoria de segurança

- Revisão independente de arquitetura, parsing de pacotes, ciclo de vida da VPN e armazenamento local.
- Análise de dependências, permissões, privacidade, atualização da lista e recuperação.
- Resolver achados antes de qualquer distribuição; manter evidência reproduzível.

## 5. APK assinado para distribuição

- Definir processo institucional de gestão e recuperação da chave de assinatura.
- Gerar APK de release reproduzível após auditoria e homologação.
- Revisar política de privacidade, conteúdo, requisitos de VPN e declarações de dados do canal de distribuição.
- Não reutilizar chave debug de homologação.

## 6. GitHub público

- Revisar autorização de publicação, licença do projeto e proveniência de todas as listas/dependências.
- Executar Code Audit e política de autoria antes da publicação.
- Publicar apenas após decisão expressa da GouveaTech; esta missão não faz push.

## 7. Página oficial no site GouveaTech

- Preparar página institucional com finalidade, limitações, privacidade, recuperação e canal de suporte.
- Validar acessibilidade, conteúdo e privacidade antes de publicar.
- Publicação depende de autorização própria.

## 8. Campanha de conscientização pela Maritaca

- Desenvolver campanha “Sua vida vale mais que qualquer aposta.”
- Revisar linguagem de apoio e referências a serviços públicos por fontes atuais antes da veiculação.
- Não usar publicidade, segmentação baseada em comportamento ou promessa de tratamento.

## 9. Avaliação de publicação no Google Play

- Avaliar elegibilidade de uso de `VpnService`, declaração em Play Console, formulário de segurança e política de dados vigentes.
- Confirmar disponibilidade de nome, pacote, classificação etária e materiais de loja.
- Submeter somente após auditoria, APK assinado e aprovação específica para publicação.

## Portões de decisão

- Nenhuma etapa de publicação é automática.
- Nenhum APK público, repositório público, página publicada ou campanha veiculada foi criado nesta fase.
- Mudança para Device Owner/Profile Owner é produto e implantação separados; não provisionar aparelho pessoal.
