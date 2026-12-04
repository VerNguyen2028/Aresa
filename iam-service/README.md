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
