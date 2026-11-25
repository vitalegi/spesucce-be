# spesucce-be

Backend di Spesucce (spese personali e condivise). Frontend: `vitalegi/spesucce-fe`.

## Stack
- Quarkus 3.40, Java 21, Maven wrapper (`./mvnw`)
- PostgreSQL 18, Flyway (`src/main/resources/db/migration`, versioni `V<x.y.z>__descrizione.sql`)
- MyBatis (`quarkus-mybatis`), `map-underscore-to-camel-case` attivo
- OIDC (AWS Cognito) per validare gli access token; Hibernate Validator; Lombok

## Regole di lavoro
- **TDD**: prima il test che fallisce, poi il codice.
- Nomi dei test `given_X_when_Y_then_Z`, corpo diviso nei blocchi `// given`, `// when`, `// then`.
- Asserzioni con AssertJ.
- **Nuove librerie o estensioni: chiedere prima** di aggiungerle al `pom.xml`.
- Branch principale: `main`.

## Autenticazione
- Token Cognito validati da `quarkus-oidc` (application-type `service`).
- `/auth/callback`, `/auth/refresh`, `/auth/logout`, `/auth/me` in `auth/resource/AuthResource`; refresh token in cookie
  httpOnly `refresh_token` (path `/api/auth`).
- Il `sub` dell'utente corrente si legge da `CurrentUser`, mai direttamente dal principal.
- **Login simulato (solo sandbox di Claude):** `./mvnw quarkus:dev -Dquarkus.profile=dev,sandbox`, poi header
  `X-Sandbox-User: <sub>`. E' governato dalla proprieta' di build `spesucce.auth.sandbox.enabled`: nelle build normali
  il bean non esiste. In locale si usa un'utenza reale su Cognito.

## Test
- `./mvnw test` avvia Postgres 18.6 con Dev Services (serve Docker).
- Nei test l'autenticazione si simula con `@TestSecurity` / `@OidcSecurity`; il tenant OIDC e' disattivato nel profilo `test`.

## Deploy
- La build avviene sul PC (`./mvnw package`), l'artefatto `target/quarkus-app/` viene copiato sul Raspberry
  insieme a `docker/Dockerfile` e l'immagine si costruisce li'.
- Aggiornare solo l'immagine padre: `docker compose build --pull && docker compose up -d`, senza rifare la build.
