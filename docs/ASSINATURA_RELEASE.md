# Assinatura de release

A versão 1.0.0 foi assinada com uma chave RSA-4096 em formato PKCS#12. A chave e suas credenciais ficam fora do repositório, protegidas separadamente. Há um backup criptografado independente; sua restauração e integridade foram verificadas antes da publicação.

- Package: `br.com.gouveatech.liberta`.
- `versionName`: `1.0.0`; `versionCode`: `6`.
- Alias: `liberta-release`.
- Fingerprint SHA-256 do certificado público: `9C0C1379235ECEF026FCA1A5A44B0F50BDEFA44DAFF60A598C6FF1A3A9C6F4B5`.
- SHA-256 do APK: `6AC2750FBEE22804EF4FA39B8C25AFA4D132AE91B9D88BACC6B54860F1E48A6F`.

A assinatura do APK foi verificada, e o pacote e a versão correspondem ao release. Builds feitos sem a chave oficial não são atualizações válidas e não devem ser distribuídos. Para futuras versões, preserve a mesma chave e aumente o `versionCode`. Nunca registre, publique ou envie senhas ou a chave privada ao repositório, a logs ou a canais de suporte.