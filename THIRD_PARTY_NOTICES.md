# Third-party notices

This file records third-party materials used by LIBERTA. The project license applies only to original material owned by GOUVEATECH SOLUCOES EM SOFTWARE LTDA. It does not replace or restrict a third-party license.

## Included in the application

| Component | Scope | License and preserved notice |
|---|---|---|
| AndroidX Core KTX 1.17.0, AppCompat 1.8.0, Core Splashscreen 1.2.0, Google Material 1.14.0 and their AndroidX support dependencies | Application runtime | Apache License 2.0. The complete license text is in docs/licenses/Apache-2.0.txt. |
| Kotlin Standard Library 2.2.10, kotlinx.coroutines 1.8.1, Guava support artifacts, JSpecify and Error Prone annotations resolved by Gradle | Application runtime and transitive support | Their upstream Apache License 2.0 notices remain separate from the LIBERTA license. See docs/licenses/Apache-2.0.txt and each component's upstream distribution. |
| ShadowWhisperer/BlockLists, Lists/Gambling, revision e91b2da538b64f7cb45d01d4ddaee74ea225eb18 | Bundled snapshot app/src/main/assets/blocklists/gambling-shadowwhisperer.txt | Unlicense. The original license text is preserved unchanged in docs/licenses/ShadowWhisperer-BlockLists-Unlicense.txt. The snapshot remains third-party material. |

The Gradle release runtime dependency graph was resolved offline from the repository's existing cache. The declared AndroidX, Google Material, Kotlin and coroutine runtime components use Apache 2.0-family terms. This notice does not grant a commercial license to the LIBERTA source code.

## Build and test dependencies

These are development or test dependencies and are not packaged in the release APK. They remain under their respective upstream terms:

| Component family or artifact | License identified in upstream metadata |
|---|---|
| AndroidX Test | Apache License 2.0 |
| JUnit 4.13.2 | Eclipse Public License 1.0 |
| Robolectric 4.18.1 | MIT License |
| ASM 9.11.1 | BSD 3-Clause |
| Bouncy Castle provider used by tests | Bouncy Castle License |
| ICU4J used by tests | Unicode License v3 |
| Conscrypt used by tests | Apache License 2.0 |
| javax.annotation-api 1.3.2, test graph only | CDDL 1.1 and GPLv2 with Classpath Exception, as declared upstream |
| Other test transitives, including Guava, Hamcrest, sqlite4java, SnakeYAML and test support | Their respective Apache 2.0, BSD or upstream notices; not included in the release APK |

The resolved JVM test graph contains 100 component coordinates. Components used only for tests must not be described as part of the application runtime. Recheck this inventory whenever Gradle dependencies change and retain the license and NOTICE files delivered by each dependency.

## Government reference data

The Ministry of Finance authorization spreadsheet was consulted as a reference but was not copied, transformed or bundled. Its published CC BY-ND 3.0 terms therefore remain separate and do not apply to the bundled ShadowWhisperer snapshot. The app's bet.br suffix rule is documented as a historical reference, not an endorsement or legal classification.

## Upstream references

- Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
- PolyForm Noncommercial 1.0.0: https://polyformproject.org/licenses/noncommercial/1.0.0/
- ShadowWhisperer/BlockLists pinned revision: https://github.com/ShadowWhisperer/BlockLists/tree/e91b2da538b64f7cb45d01d4ddaee74ea225eb18
- Unlicense: https://unlicense.org/
- Ministry of Finance authorization data and license: https://www.gov.br/fazenda/pt-br/composicao/orgaos/secretaria-de-premios-e-apostas/transparencia-ativa-processos-de-autorizacao-de-apostas-de-quota-fixa/planilha-de-autorizacoes-1.csv/view
