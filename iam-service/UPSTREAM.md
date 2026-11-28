# IAM service origin and local integration

This directory was imported from branch `vu` of
`https://github.com/VerNguyen2028/Aresa` at commit
`f6aa50fe3413286fb372b49b78ede30d7b4e07a7`.

Local integration changes are intentionally small:

- load local values from `.env`;
- run on port `8087` while ORG and REC use `8082` and `8083`;
- fix the new-database Flyway dependency so audit events reference the IAM
  account table rather than Keycloak's private database schema;
- share the IAM HS256 application-token key with ORG and REC resource servers.

The checked-in `Init_KeyCloak` directory contains Kubernetes operator YAML; it
does not start a local Keycloak instance. A Keycloak realm/client and Google
identity provider still have to be configured before the browser login can
complete.
