# spesucce-be

Backend Quarkus di Spesucce.

## Sviluppo

```shell
./mvnw quarkus:dev
```

Richiede un PostgreSQL 18 raggiungibile (variabili `QUARKUS_DATASOURCE_*`) e la configurazione Cognito
(`QUARKUS_OIDC_AUTH_SERVER_URL`, `QUARKUS_OIDC_CLIENT_ID`, `QUARKUS_OIDC_TOKEN_ISSUER`).

## Test

```shell
./mvnw test
```

Serve Docker: Postgres viene avviato automaticamente da Quarkus Dev Services.

## Immagine

```shell
./mvnw package
docker build -f docker/Dockerfile target/   # usa docker/Dockerfile.dockerignore
```

Sul Raspberry il contesto di build e' la cartella con `quarkus-app/` e `Dockerfile`, copiata dal PC.
