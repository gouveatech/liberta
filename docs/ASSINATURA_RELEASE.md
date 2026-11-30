# LIBERTA — proposta de armazenamento e assinatura de produção

**Status:** procedimento preparado para decisão; nenhuma chave foi gerada, copiada, importada ou versionada. Nenhuma senha foi solicitada ou armazenada.

## 1. Estado técnico

- Identificador Android: br.com.gouveatech.liberta.
- A configuração release do Gradle já lê LIBERTA_RELEASE_STORE_FILE, LIBERTA_RELEASE_STORE_PASSWORD, LIBERTA_RELEASE_KEY_ALIAS e LIBERTA_RELEASE_KEY_PASSWORD do ambiente.
- A configuração recusa keystore dentro do checkout e falha se o conjunto de variáveis estiver incompleto.
- Sem esses valores, o APK release não é assinado e não serve para distribuição.
- Uma distribuição direta futura depende de conservar a mesma chave para permitir atualizações do pacote.

## 2. Destino definitivo proposto

Não é necessário contratar um cofre corporativo. A proposta é manter duas cópias em mídias removíveis cifradas, sob controle físico do proprietário e sem sincronização em nuvem:

### Cópia primária

- Mídia removível dedicada, cifrada com BitLocker To Go.
- Rótulo proposto para o volume: LIBERTA-KEY-PRIMARY.
- Caminho do arquivo: GouveaTech/LIBERTA/release/liberta-release.p12.
- A mídia fica guardada pelo proprietário, separada do computador usado para compilar.

### Backup independente

- Segunda mídia removível física, distinta da primária, também cifrada com BitLocker To Go.
- Rótulo proposto para o volume: LIBERTA-KEY-BACKUP.
- Mesmo caminho relativo: GouveaTech/LIBERTA/release/liberta-release.p12.
- Guardar a mídia em local físico separado do volume primário. Usar chave de recuperação BitLocker própria e manter credenciais fora das duas mídias.

Os rótulos e caminhos são uma proposta, não uma constatação de que as mídias existam. Não foi identificada nesta estação uma mídia primária e outra de backup com criptografia e separação física confirmadas. Não criar pastas, não ativar criptografia e não gerar a chave antes da confirmação do proprietário.

Guardar a senha exclusiva do PKCS#12 e as chaves de recuperação BitLocker em um gerenciador de senhas sob controle do proprietário, com recuperação independente e testável. Se esse meio não estiver disponível, definir e proteger uma alternativa offline antes da geração. Não exigir serviço de cofre empresarial. A senha do arquivo não deve ficar junto às mídias.

## 3. Parâmetros e geração após confirmação

Parâmetros propostos: RSA-4096, PKCS#12, alias liberta-release e validade de 10.950 dias (30 anos). O certificado deve identificar a titular GOUVEATECH SOLUCOES EM SOFTWARE LTDA, conforme a identidade institucional aprovada, sem identidade de agente ou ferramenta de IA.

Depois que o proprietário confirmar as duas mídias, a criptografia, a guarda física e a recuperação das credenciais, definir LIBERTA_PRIMARY_ROOT para o volume primário e executar keytool em sessão interativa, para que as senhas não apareçam na linha de comando:

```powershell
keytool -genkeypair -v `
  -keystore "$env:LIBERTA_PRIMARY_ROOT\GouveaTech\LIBERTA\release\liberta-release.p12" `
  -storetype PKCS12 `
  -alias liberta-release `
  -keyalg RSA `
  -keysize 4096 `
  -validity 10950
```

Usar senha forte, aleatória e exclusiva. Para compatibilidade PKCS#12, verificar no JDK escolhido se a senha da chave deve ser igual à senha do arquivo; não registrar nenhuma senha em documentação, Git, argumentos, histórico do PowerShell, logs ou conversa.

## 4. Cópia de segurança e recuperação

1. Registrar, em inventário restrito, custodiante, alias, data, algoritmo, validade, fingerprint do certificado público e procedimento de recuperação. Não registrar chave privada ou senha.
2. Copiar o PKCS#12 para LIBERTA-KEY-BACKUP e confirmar igualdade por SHA-256, sem imprimir segredos.
3. Testar restauração a partir do backup em ambiente temporário e confirmar que keytool consegue ler o arquivo com a credencial recuperada.
4. Manter cópias e chaves de recuperação em locais físicos distintos. Uma cópia cifrada cuja restauração nunca foi testada não é backup confirmado.
5. Interromper o uso e avaliar resposta a incidente se houver suspeita de exposição. Perda ou comprometimento pode impedir atualização compatível de instalações existentes.

## 5. Build assinado futuro

Obter os valores do gerenciador de senhas somente no processo PowerShell dedicado ao build. Definir as quatro variáveis LIBERTA_RELEASE_* no escopo desse processo, apontar LIBERTA_RELEASE_STORE_FILE para a cópia aprovada fora do checkout, compilar e remover as variáveis do processo ao final. Não persistir segredos em variáveis de usuário/máquina, arquivos .env, gradle.properties, scripts, argumentos ou Git.

Antes de qualquer distribuição futura:

1. Executar apksigner verify --verbose --print-certs no APK e comparar o certificado com o inventário.
2. Conferir package name, versão e permissões do manifesto.
3. Calcular SHA-256 do APK.
4. Validar atualização em instalação de teste assinada pelo mesmo certificado, sem desinstalar nem apagar dados.
5. Publicar ou distribuir somente após aprovações separadas de conteúdo e distribuição.

## 6. Decisões pendentes

- Confirmar que existem duas mídias físicas separadas e aprovar seus rótulos, locais de guarda e caminhos.
- Confirmar BitLocker To Go ativo nas duas mídias e definir recuperação independente de suas chaves.
- Aprovar o meio de guarda e recuperação da senha PKCS#12.
- Aprovar os parâmetros RSA-4096, PKCS#12 e 10.950 dias.
- Aprovar a identidade do certificado e o canal de distribuição direta.

As orientações Android recomendam validade de 25 anos ou mais para o certificado usado em atualizações e a preservação da mesma chave. Referências: [Android — assinatura de apps](https://developer.android.com/studio/publish/app-signing), [Android — preparar para lançamento](https://developer.android.com/studio/publish/preparing) e [Java keytool](https://docs.oracle.com/en/java/javase/25/docs/specs/man/keytool.html).
