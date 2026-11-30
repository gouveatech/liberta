# LIBERTA — privacy policy

- **Status:** complete draft for approval; not in force and not ready for publication.
- **Version:** 1.0 — Mission 015.
- **Reviewed:** 2026-11-30.
- **Effective date:** to be set only after approval and publication.
- **Planned URL:** https://gouveatech.dev.br/liberta/privacidade — planned, not published.

> This draft describes Android candidate 0.5.0-rc.1 (versionCode 5), reviewed in the local source code. LIBERTA support and privacy email addresses are being created and have not been confirmed as operational. Do not publish this draft until the addresses work, the URL is available, legal bases and intended age group are defined, data flows are validated, and legal review is complete.

## 1. Who is responsible for LIBERTA

LIBERTA is a social initiative by GouveaTech. The entity expected to be responsible for the project is **GOUVEATECH SOLUCOES EM SOFTWARE LTDA**, trade name **GouveaTech**, Brazilian CNPJ **67.918.261/0001-66**, municipality of **Indaiatuba, São Paulo, Brazil**.

For this draft, GOUVEATECH SOLUCOES EM SOFTWARE LTDA is the proposed controller of processing related to the app itself. The controller role and legal basis for each purpose still require confirmation during legal approval.

### Institutional channels being set up

- LIBERTA support: **liberta@gouveatech.dev.br** — being created; not confirmed as operational.
- Privacy and data-subject requests: **privacidade@gouveatech.dev.br** — being created; not confirmed as operational.
- Policy page: https://gouveatech.dev.br/liberta/privacidade — planned, not published.

Until their operation is expressly confirmed, these addresses and the URL must not be presented as available channels. This policy does not designate KAFLOW support channels for LIBERTA.

## 2. What the app does

LIBERTA is free, has no ads, subscriptions, mandatory account, or data monetization. The user decides whether to activate protection and grants VPN permission through Android's official consent dialog.

While its local VPN is active, the app temporarily reads domain names in conventional DNS queries that pass through the tunnel and compares them with a list bundled in the app. The list works offline and is not updated by a project server in this version. An allowed query is forwarded to the DNS servers provided by the active Android network; a blocked query receives a local blocking response.

The app does not inspect HTTPS content, install interception certificates, monitor messages or conversations, or capture credentials. Encrypted DNS, another VPN, a proxy, a directly selected DNS server, and direct IP access may not pass through this filter.

## 3. Information processed locally

### 3.1 Settings and protection

The app's private storage keeps configuration choices and the state needed for protection. If delegated administration is configured, the app locally stores a salt and a derived PIN result, the algorithm, failed attempts, temporary lockout, and times and state for a deactivation request. The PIN is 8 to 12 digits; the app does not store it in plain text. The code uses the app's private preferences. This draft does not claim these values are encrypted with an Android Keystore key.

The app does not ask for or store the trusted person's name, phone number, or email address. The PIN is agreed and shared voluntarily outside the app.

### 3.2 Local operational diagnostics

The app may keep local diagnostics for operational events such as service startup, random session identifier, general network availability and type, tunnel state and changes, failures, recovery, aggregate latency, and queue depth.

Each entry contains civil and monotonic time, a random session identifier, event code, numeric counters, a simple network/transport label, and, when an error occurs, only the exception class. The log does not accept queried domains, URLs, IP addresses, packet contents, exception text, or credentials.

The file retains up to 200 entries and 64 KiB and discards entries older than 14 days according to the device clock. Setting the clock backwards may leave a future-dated entry until rotation by count or size. The user may export the file through an explicit action in Android's file picker; the selected destination controls its own retention. Review the file before sharing it.

### 3.3 DNS queries in memory

A domain in a DNS query may be processed temporarily in memory for the local decision. It is not written to diagnostics or used to create browsing history. Allowed queries are forwarded to a resolver available on the active network. That resolver, carrier, or network administrator may receive the queried domain and technical data needed to answer it under their own services and policies; they are not controlled by the LIBERTA project.

## 4. Information the project does not receive

In the described version, LIBERTA has no account or backend and does not transmit telemetry, DNS queries, browsing history, URLs, HTTPS content, messages, credentials, PIN, or the user's name or contact information to the project. There are no ads, analytics, subscriptions, or data monetization. The app does not send the local list or diagnostics to a project server.

Allowed DNS queries go to the network's resolver so domain names can be resolved. This is network communication needed for DNS, not transmission of browsing history to the project.

## 5. Sharing and external services

- Android and the device manufacturer provide the VPN, connectivity, and device controls under their own terms and policies.
- The DNS resolver, carrier, or active network may receive allowed DNS queries and technical connection metadata.
- When the user taps Help, the app may open the Ministry of Health's official gambling and health guidance in a browser. The browser and website apply their own policies.
- When the user taps the CVV option, the app opens Android's dialer; it does not start a call. The carrier and phone service apply their own terms.
- When the user exports diagnostics, they choose a destination in Android's picker and initiate the copy. That destination receives the file and controls its retention.
- After LIBERTA email channels become operational, messages voluntarily sent to support or privacy will be received by the email provider and responsible staff. Channel configuration, access, retention, and response procedures are still pending and must be defined before this policy is published.

The project does not declare its own international data transfer in the reviewed version. Processing by Android, the manufacturer, network, resolver, browser, email provider, selected file destination, or an external service depends on those third parties and their practices.

## 6. Purposes and legal bases

The identified technical purposes are applying the blocklist locally, keeping protection choices, and enabling local operational diagnostics. The legal basis appropriate to each purpose, the role of Android's technical consent, and procedures for data-subject requests must be confirmed in legal review. Android's VPN consent dialog is technical system authorization and does not by itself determine the legal basis under Brazil's LGPD.

## 7. Storage, retention, and deletion

- Settings and administration remain in the app's private storage while needed, until the user clears app data, uninstalls the app, or the system removes it. There is no remote account synchronization.
- The manifest disables Android app backup. Extraction rules also exclude app-declared data; this has not been validated on every manufacturer and migration path.
- Diagnostics follow the 200-entry, 64 KiB, and 14-day limits described above.
- After diagnostics are exported, the user manages the copy in the selected destination.

Clearing app data or uninstalling the app removes local settings and delegated administration and may stop protection. The user should check Android VPN settings and use the device's recovery procedure.

## 8. Data-subject rights

Where applicable, Brazil's LGPD provides rights such as confirmation of processing, access, correction, anonymization, blocking or deletion of unnecessary or unlawfully processed data, information about sharing, consent withdrawal, and other legal rights.

Because this version keeps functional data and diagnostics on the device and does not send them to the project, users can perform some actions in Android settings. To contact the proposed controller, use the privacy channel once **privacidade@gouveatech.dev.br** is confirmed as operational and this policy is published. The channel is not yet available; this prevents publication of a final policy.

## 9. Children and teenagers

The intended age range, age rating, and legal approach for children and teenagers have not yet been defined. This draft does not claim that minors are authorized to use the app and does not establish a specific legal basis for them. Public distribution must wait for that decision.

## 10. Security

App data stays in storage managed privately by Android, and VPN permission depends on official system authorization. The app does not promise resistance against the device owner, malware, or another VPN: Android can stop the service, revoke the VPN, clear app data, or uninstall the app. The PIN and reflection period are in-app barriers, not Android administrative controls.

LIBERTA does not intercept HTTPS, install certificates, or transmit browsing history to the project. The list may become stale or contain false positives and does not determine the legal status of each domain. The app is a technological support tool, not a replacement for medical or psychological care.

## 11. Health support

The Help screen links to the Ministry of Health's official “Não Aposte Sua Saúde” guidance and offers an action that opens Android's dialer for CVV. The Ministry points users toward health care; CVV offers emotional listening. These are external services, separate from LIBERTA technical support and privacy channels. In an emergency, seek urgent care or call SAMU at 192. The app does not initiate calls.

## 12. Changes and approval

A public policy must display its effective date, version, stable URL, working privacy channel, and approved controller identification. Material changes will be described on the official page after it is published.

Before this policy takes effect, approve the controller identification; legal bases by purpose; active and monitored email addresses; published URL; data-subject request handling; age range and rating; retention of messages received by support channels; and final legal review.

## References

- Brazil's Law 13,709/2018 (LGPD), consolidated text: https://planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm
- ANPD — data-subject information: https://www.gov.br/anpd/pt-br/assuntos/titular-de-dados
- ANPD — guide to processing agents and data-protection officers: https://www.gov.br/anpd/pt-br/centrais-de-conteudo/materiais-educativos-e-publicacoes/guia_agentes_de_tratamento_e_encarregado___defeso_eleitoral.pdf
- Ministry of Health — Não Aposte Sua Saúde: https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/s/saude-mental/nao-aposte-sua-saude
- CVV — 188: https://www.cvv.org.br/
