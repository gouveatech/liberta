# Limitações técnicas do LIBERTA

O LIBERTA oferece uma barreira local e voluntária no Android. A cobertura depende da rede, das configurações do aparelho e do caminho usado por cada aplicativo. Não há proteção absoluta.

| Situação | Comportamento e limite |
| --- | --- |
| DNS convencional UDP/53 que passa pela VPN | O domínio é comparado à lista local; consultas bloqueadas recebem uma resposta local. |
| Conteúdo HTTPS, páginas, mensagens e credenciais | Não são inspecionados pelo LIBERTA. |
| DNS por TCP, DNS privado/DoT e DNS sobre HTTPS/DoH | Podem não passar pelo filtro e contornar a lista. |
| Servidor DNS configurado diretamente, proxy, outra VPN ou acesso por IP | Podem desviar ou substituir a rota filtrada. |
| Domínios novos ou alterações nas plataformas | A lista local pode estar desatualizada, deixar domínios de fora ou bloquear um domínio por engano. |
| Parada da VPN ou remoção do aplicativo | Android e a pessoa proprietária podem interromper a proteção, revogar sua autorização, limpar os dados ou desinstalar o app. |

O PIN e a espera de 24 horas são controles da interface do aplicativo; não são controles administrativos do Android. Limpar os dados, desinstalar o app ou desativar a VPN pode interromper a proteção. Você pode recuperar o controle nas configurações de VPN do Android e reinstalar o aplicativo pelo canal oficial.

O LIBERTA requer Android 7.0 ou superior. A ativação é voluntária e a permissão técnica da VPN pode ser revogada nas configurações do sistema. O aplicativo não bloqueia todo o tráfego de rede; por isso, não ative “Bloquear conexões sem VPN” para depender deste filtro.

O LIBERTA é apoio tecnológico e não substitui acompanhamento médico, psicológico ou atendimento de emergência. Consulte [INSTALACAO.md](INSTALACAO.md) para instalar e [PRIVACIDADE.md](PRIVACIDADE.md) para entender os dados processados.