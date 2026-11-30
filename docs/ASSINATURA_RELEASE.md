# LIBERTA — proposta de custódia e assinatura de produção

**Status: procedimento preparado; não aprovado nem executado.** Nenhuma chave de produção foi gerada, copiada, importada ou versionada. Nenhuma senha foi solicitada ou armazenada.

## 1. Estado técnico existente

- O pacote usa o identificador `br.com.gouveatech.liberta`.
- Os builds debug usam a chave debug do Android e não são aptos para distribuição como release.
- A configuração `release` lê `LIBERTA_RELEASE_STORE_FILE`, `LIBERTA_RELEASE_STORE_PASSWORD`, `LIBERTA_RELEASE_KEY_ALIAS` e `LIBERTA_RELEASE_KEY_PASSWORD` do ambiente e recusa configuração incompleta ou caminho de keystore dentro do checkout.
- Sem esses valores, `assembleRelease` produz APK não assinado. Não converter a chave debug em chave de produção.
- A assinatura de produção deve permanecer a mesma para atualizações diretas futuras do pacote. Perda ou comprometimento da chave exige plano de recuperação/rotação e pode impedir atualização compatível de instalações já distribuídas.

## 2. Destino definitivo proposto

### Keystore primário

**Recomendação:** armazenar o arquivo PKCS#12 no cofre corporativo oficial de segredos da GouveaTech, em um registro dedicado chamado `LIBERTA / Produção / Assinatura Android`. O registro deve permitir custódia controlada do arquivo, trilha de acesso e acesso de recuperação limitado aos responsáveis formalmente designados. O serviço concreto e os custodiante(s) ainda precisam ser aprovados; nenhum cofre específico foi presumido como existente.

Durante um build autorizado, usar uma cópia de trabalho temporária e protegida fora do Git, em diretório local dedicado como:

```text
%LOCALAPPDATA%\GouveaTech\Secrets\LIBERTA\liberta-release.p12
```

Esse caminho é apenas um destino proposto para cópia de trabalho, não local de custódia mestre. Não foi criado. Só poderá ser usado depois de confirmar criptografia integral do volume, exclusão de sincronização em nuvem, acesso restrito e eliminação da cópia temporária após o build.

### Backup criptografado

Manter uma segunda cópia cifrada, verificada e recuperável em meio/serviço de backup controlado pela GouveaTech, separado do cofre primário. Caminho de arquivo proposto para uma cópia offline cifrada:

```text
G:\CAPIVARA\Backups\GouveaTech\LIBERTA\Release\liberta-release.p12.enc
```

Esse destino é candidato, não foi criado nem verificado como mídia independente. A criptografia de volume e as permissões de C: e G: não puderam ser confirmadas nesta sessão: a consulta Windows ao BitLocker foi negada por falta de privilégio administrativo; a pasta antiga `D:\seguro\liberta` não existe. Por isso, **não colocar a chave real nesses caminhos ainda**. Antes de uso, o responsável deve confirmar que G: é um destino corporativo aprovado e suficientemente separado do primário, escolher método de criptografia revisado, custodiar separadamente a senha/chave de recuperação e testar a restauração. Não alterar criptografia, ACL, backup ou unidade G: para viabilizar esta proposta sem autorização específica.

Guardar as senhas do keystore e do arquivo cifrado no cofre de segredos aprovado, como itens separados do respectivo arquivo e com responsáveis de recuperação definidos. Não gravar senhas na mesma pasta, em documentos, no Git, em argumentos de comando, histórico do PowerShell, logs, e-mail ou conversa. Uma cópia cifrada sem recuperação testada não é um backup válido.

## 3. Procedimento de geração e custódia, após aprovação

1. Aprovar por escrito titular/custodiante, local primário, destino de backup, procedimento de recuperação, algoritmo, validade do certificado e uso de distribuição direta. A identidade do certificado deve refletir a entidade titular aprovada, não uma identidade de IA ou de commit.
2. Confirmar o pacote `br.com.gouveatech.liberta`, a estratégia de canal e a validade adequada ao ciclo esperado do aplicativo. A proposta inicial é RSA de 4096 bits; a validade deve ser aprovada contra os requisitos Android atuais antes da geração.
3. Em estação autorizada, atualizada e com disco cifrado verificado, gerar o arquivo PKCS#12 com `keytool` do JDK. Executar em sessão interativa para que o utilitário solicite segredos sem colocá-los na linha de comando:

```powershell
keytool -genkeypair -v `
  -keystore "$env:LOCALAPPDATA\GouveaTech\Secrets\LIBERTA\liberta-release.p12" `
  -storetype PKCS12 `
  -alias liberta-release `
  -keyalg RSA `
  -keysize 4096 `
  -validity $libertaCertValidityDays
```

Definir `$libertaCertValidityDays` no processo interativo a partir do número de dias formalmente aprovado. O nome é um parâmetro do exemplo, não um segredo. Confirmar suporte e parâmetros com a versão do JDK aprovada; nunca executar com validade não aprovada.

4. Registrar no inventário restrito o alias, custodiante, data, algoritmo, validade, SHA-256 do certificado público e procedimento de recuperação. O fingerprint/certificado público pode ser armazenado separadamente; a chave privada e suas senhas não.
5. Criar o backup cifrado no destino aprovado; verificar seu hash, testar restauração em ambiente temporário não conectado a publicação e registrar o resultado sem revelar segredos. Manter a chave/senha de recuperação em custódia separada e com acesso de contingência aprovado.
6. Remover com segurança a cópia temporária de build após validar a restauração e o processo. Não alterar o arquivo mestre durante builds normais.

## 4. Build assinado após aprovação

Fornecer os quatro valores `LIBERTA_RELEASE_*` ao processo Gradle autorizado, usando o cofre corporativo ou um mecanismo efêmero aprovado. As variáveis são lidas pelo build atual, mas variáveis de ambiente não isolam segredos de outros processos executados pelo mesmo usuário. Não imprimir valores nem usar propriedades Gradle em arquivo versionado.

```powershell
.\gradlew.bat --no-daemon --max-workers=1 `
  '-Pkotlin.compiler.execution.strategy=in-process' `
  :app:assembleRelease
```

Verificações obrigatórias antes de aprovar qualquer APK:

1. Definir `$apkPath` para o APK e executar `apksigner verify --verbose --print-certs $apkPath`; confirmar a validade da assinatura e o fingerprint aprovado.
2. Conferir package name, versionCode, versionName e permissões do manifesto; não usar APK unsigned como distribuição.
3. Calcular `Get-FileHash -Algorithm SHA256 -LiteralPath $apkPath` e guardar o checksum junto às notas do artefato.
4. Comparar certificado do APK com o inventário e, em futura instalação de teste autorizada, verificar atualização sobre o mesmo pacote sem remover dados. Não usar `adb uninstall` como parte do procedimento de atualização.
5. Só assinar, copiar para o destino final ou distribuir depois das aprovações independentes de conteúdo, release e publicação.

## 5. Incidente e recuperação

Se houver suspeita de exposição, interromper builds/publicação, preservar evidências sem copiar o segredo para logs, revogar acessos ao cofre e seguir o plano de resposta aprovado. Se a chave for perdida, primeiro testar a restauração da cópia cifrada conforme procedimento de custódia. Se comprometida, a recuperação não é simplesmente trocar arquivo: avaliar suporte de linhagem de assinatura Android quando aplicável, compatibilidade de atualização instalada e necessidade de novo identificador/canal. Registrar a decisão e homologar a estratégia antes de qualquer distribuição.

## 6. Aprovações pendentes

- Entidade titular e identidade do certificado.
- Cofre corporativo primário e custodiante(s).
- Confirmação de criptografia e exclusão de sync do diretório temporário local.
- Destino corporativo de backup separado, criptografia, senha/chave e ensaio de restauração.
- Algoritmo, tamanho de chave e validade aprovados.
- Processo de acesso temporário, build, checksum, recuperação e resposta a comprometimento.

As orientações Android sobre assinatura destacam a necessidade de manter a chave privada segura e preservá-la para futuras atualizações: [Assinar seu app — Android Developers](https://developer.android.com/studio/publish/app-signing) e [Preparar o app para lançamento — Android Developers](https://developer.android.com/studio/publish/preparing).
