# spesucce-be

Backend Quarkus di Spesucce.

## Sviluppo

```shell
./mvnw quarkus:dev
```

Richiede un PostgreSQL 18 raggiungibile (variabili `QUARKUS_DATASOURCE_*`) e la configurazione Cognito
(`QUARKUS_OIDC_AUTH_SERVER_URL`, `QUARKUS_OIDC_CLIENT_ID`, `QUARKUS_OIDC_TOKEN_ISSUER`).

### Variabili Cognito

| Variabile | Uso |
|---|---|
| `QUARKUS_OIDC_AUTH_SERVER_URL`, `QUARKUS_OIDC_CLIENT_ID`, `QUARKUS_OIDC_TOKEN_ISSUER` | validazione access token |
| `COGNITO_DOMAIN` | dominio Hosted UI (token exchange e logout) |
| `COGNITO_CLIENT_ID` | client id dell'app client |
| `COGNITO_REDIRECT_URI` | redirect URI del frontend (default `http://localhost:5173/callback`) |
| `COGNITO_LOGOUT_URI` | pagina dopo il logout (default `http://localhost:5173/`) |

## Test

```shell
./mvnw test
```

Serve Docker: Postgres viene avviato automaticamente da Quarkus Dev Services.

## Immagine

```shell
docker build -f docker/Dockerfile .   # contesto = radice, compila nell'immagine (docker/Dockerfile.dockerignore)
```

Rilascio (versione, tag, release, immagini `linux/arm64` su GHCR costruite da GitHub Actions): [`docs/release.md`](docs/release.md).
