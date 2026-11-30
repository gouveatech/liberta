# Assinatura de release — procedimento proposto

O projeto não contém chave de produção. A variante `release` é minificada e reduz recursos; sem as quatro variáveis `LIBERTA_RELEASE_*`, o Gradle gera um APK **não assinado**. Se receber configuração parcial, ausência de arquivo, ou caminho de chave dentro do checkout, a configuração falha. O build não cria uma chave automaticamente.

## Preparação após aprovação

1. Obter aprovação formal de responsável GouveaTech para criar a chave exclusiva de produção e registrar custodiante e procedimento de recuperação.
2. Criar um keystore PKCS12 fora de qualquer checkout, em armazenamento criptografado e com acesso restrito. O `keytool` deve solicitar senhas interativamente; não coloque senha em argumentos, histórico PowerShell, arquivo versionado ou log.

```powershell
keytool -genkeypair -v -keystore 'D:\seguro\liberta\liberta-release.p12' -storetype PKCS12 -alias liberta-release -keyalg RSA -keysize 4096 -validity 10000
```

3. Manter cópias de recuperação criptografadas, em locais controlados e separados; documentar responsáveis, verificação periódica e teste de recuperação sem expor o segredo. Não guardar a senha junto à única cópia do arquivo.
4. Fornecer o caminho, alias e senhas apenas ao processo de build controlado, por gerenciador de segredos ou ambiente efêmero protegido. Variáveis de ambiente evitam arquivos no Git, mas ainda podem ser acessíveis a processos do mesmo usuário.
5. Conferir SHA-256 do certificado público, registrá-lo em canal restrito, compilar e verificar o APK com `apksigner verify --print-certs`. Nunca versionar o keystore, senhas, propriedades secretas ou certificado privado.

## Build assinado após aprovação

Em sessão protegida, definir `LIBERTA_RELEASE_STORE_FILE`, `LIBERTA_RELEASE_STORE_PASSWORD`, `LIBERTA_RELEASE_KEY_ALIAS` e `LIBERTA_RELEASE_KEY_PASSWORD` no ambiente do Gradle, sem imprimir seus valores. Em seguida:

```powershell
.\gradlew.bat --no-daemon '-Pkotlin.compiler.execution.strategy=in-process' :app:assembleRelease
```

O build atual exige que todas as variáveis estejam completas e que o arquivo existente fique fora da raiz Git. O resultado assinado, se configurado, fica em `app/build/outputs/apk/release/`. O resultado deste candidato sem credenciais é `app-release-unsigned.apk` e não pode ser instalado como release.

Perda da chave impede atualizações sobre instalações já assinadas com ela. Qualquer rotação exige estratégia compatível com Android/Play e revisão específica. Não reutilizar chave debug como produção.
