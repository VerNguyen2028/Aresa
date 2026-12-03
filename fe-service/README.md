# Feed Service

Feed owns public posts, likes and comments in PostgreSQL. ORG verifies permissions for company posts. IAM identifies accounts for writing. Shared links open the public post detail screen on Aresa.

## Local setup

1. Create a PostgreSQL database named `aresa_feed` and grant its application user permission to create tables in the public schema.
2. Copy `.env.example` to `.env` and configure the database and JWT settings to match the local IAM and ORG services.
3. Run `mvn spring-boot:run` with JDK 21. Startup applies `src/main/resources/schema.sql`.
4. If the existing ORG catalog contains the local demo companies, run `psql -h 127.0.0.1 -U aresa_feed -d aresa_feed -f seed-local.sql` to add demo posts.
5. Use the web API mode. The web BFF defaults to `http://127.0.0.1:8084`. Set `FEED_API_URL` when using a different address.
