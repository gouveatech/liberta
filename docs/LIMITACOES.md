# Limitações técnicas e de proteção

**Candidato local:** `0.5.0-rc.1`. A cobertura depende da versão do Android, das redes e das aplicações instaladas.

## Cobertura do filtro

| Tráfego/cenário | Estado | Consequência |
|---|---|---|
| Consulta DNS convencional UDP/53 para os endereços sintéticos da VPN, IPv4/IPv6 | Implementado; cobertura de código automatizada | Os nomes são comparados à lista local; sem conteúdo web inspecionado. |
| HTTPS e HTTP permitidos | Conexão sai do aparelho normalmente; HTTPS exercitado em AVD por teste instrumentado | O LIBERTA não lê nem altera páginas e certificados TLS. |
| DNS TCP/53 e TCP/853 | Fora do motor; não homologado como filtrado | Pode contornar a barreira de domínio. |
| DNS privado do Android / DoT | A configuração estrita conhecida gera estado “proteção limitada”; não é alterada pelo app | Consultas criptografadas não são filtradas pelo motor local. |
| DoH em navegador/aplicativo | Não interceptado nem universalmente detectável | Pode contornar a lista; políticas variam por aplicativo. |
| IP direto, proxy, outra VPN | Fora da cobertura | Pode contornar o filtro ou substituir a rota. Android permite uma VPN ativa por perfil/usuário. |
| Domínios fora da lista ou novos aliases | Não garantido | A lista pode ficar desatualizada ou conter falsos positivos. |
| Evasão por bloqueio de tráfego sem VPN | Não suportada com segurança | A VPN captura DNS, não transporta todo o tráfego; Lockdown pode interromper a conectividade. |

## Administração e recuperação

O consentimento e a ativação são voluntários. O sistema, a pessoa proprietária e as Configurações Android podem parar a VPN, revogar consentimento, limpar dados ou desinstalar o aplicativo. PIN e espera de 24 horas são controles locais da interface; não protegem contra administrador do aparelho, reinstalação, limpeza dos dados, restauração ou alteração deliberada de relógio. A recuperação oficial é pelas Configurações do Android; não há mecanismo clandestino ou recuperação remota.

Backup em nuvem e transferência Android direta entre dispositivos estão excluídos por `allowBackup=false`, `fullBackupContent` (Android 11 ou anterior) e `dataExtractionRules` (Android 12 ou posterior), inclusive para proteger PIN e pedidos locais de desativação. Transferência multiplataforma introduzida no Android 16 QPR2 não foi testada; não há app LIBERTA para iOS.

Device Owner e Profile Owner não são aplicados. Restrições de pacote só existem para DPC devidamente provisionado e dentro do escopo de gerenciamento. Não se deve inferir que a PoC convencional impede instalação ou execução de outros aplicativos.

## Compatibilidade e homologação

Configuração de build: `minSdk 24`, `targetSdk 36`, Java 17. Testes JVM/Robolectric e AVD cobrem apenas as imagens listadas no relatório da Missão 012. AVD não representa OEMs, operadoras, consumo de bateria, TalkBack com áudio ou comportamento físico de reinicialização. Esses pontos dependem de homologação física autorizada futura.

O filtro deve preservar chamadas e funções essenciais do aparelho. O código não faz chamadas de emergência de teste nem possui regra de bloqueio de tráfego geral.
