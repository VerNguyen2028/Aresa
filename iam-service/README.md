![This describe components and which protocols and api they interact.](C4_Component.drawio.png)

### Google sign-in for the local environment

Use a Google Cloud OAuth client of type **Web application**. Configure the Google
provider in Keycloak with alias `google`. Its authorized redirect URI is
`http://127.0.0.1:8180/realms/aresa-iam/broker/google/endpoint` for this local
installation. Google credentials belong in the Keycloak identity provider.

Enable **Trust Email** and set **Sync Mode** to **Force** for Google. Keep
**Confirm Link Existing Account** and the existing-account verification steps
in the first broker login flow. After the user verifies their existing Aresa
account, Keycloak can send the verified Google email claim to IAM on the same
callback.

On the Keycloak client `aresa-bff`, add a **User Session Note** protocol mapper
from `identity_provider` to `identity_provider` (String, included in the ID
token). Then set `KEYCLOAK_GOOGLE_IDP_ALIAS=google` in the IAM service environment
and restart IAM.

The first use must be **Đăng ký bằng Google**. IAM records the registration for
the Keycloak identity after a verified Google callback. **Đăng nhập bằng Google**
checks this record before issuing an Aresa session.

### Gmail addresses for form registration

For self-registration, build the provider with
[registration-validation/build.ps1](Init_KeyCloak/registration-validation/build.ps1).
Run it with JDK 21, the installed Keycloak directory as `-KeycloakHome`, and a
JAR path as `-OutputJar`. Place the JAR in Keycloak's `providers` directory and
restart Keycloak. Copy the built-in **Registration** flow and add **Aresa
Gmail registration** as the first required execution inside its registration
form. Bind that copy as the realm's registration flow. The provider checks
for Gmail and rejects whitespace in both registration forms.

### Password changes from Settings

Open **Cài đặt → Tài khoản → Đổi mật khẩu** while signed in. IAM sends a six-digit
code to the signed-in account's email. The code is bound to the session and email
version, expires in five minutes and allows five attempts. Requests are limited
to one per minute per account. A successful verification consumes the code and
opens Keycloak's `UPDATE_PASSWORD` action. Keycloak handles both password fields
and may require a fresh login. Enable this required action and keep the OIDC
callback on the same host as the web app so it receives the transaction cookie.

Flyway applies V11 at startup. IAM uses its own SMTP settings for OTP delivery.
For local testing use the Mailpit values in `.env.example` and read the messages
at [Mailpit](http://127.0.0.1:8025). For external delivery set `spring.mail.host`,
`spring.mail.port`, `spring.mail.username`, `spring.mail.password` and
`IAM_MAIL_FROM` in private configuration. For a STARTTLS relay, set
`spring.mail.properties.mail.smtp.auth=true`,
`spring.mail.properties.mail.smtp.starttls.enable=true` and
`spring.mail.properties.mail.smtp.starttls.required=true`. Keycloak's SMTP
settings still apply to the separate forgotten-password and verification links.
