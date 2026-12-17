# spesucce-be

Backend di Spesucce (spese personali e condivise). Frontend: `vitalegi/spesucce-fe`.

Contesto complessivo del progetto (decisioni, stato delle issue, indicazioni per le sessioni cloud):
[`docs/CONTEXT.md`](docs/CONTEXT.md), identico nei due repository: aggiornarlo in entrambi.

Documentazione: [`docs/`](docs/README.md) (modello dati, flussi attesi, controllo accessi).

## Stack
Stack standard, architettura e convenzioni comuni (Docker, rilascio, autenticazione) sono in `vitalegi/platform-3`
([`docs/stack.md`](https://github.com/vitalegi/platform-3/blob/main/docs/stack.md),
[`docs/architecture.md`](https://github.com/vitalegi/platform-3/blob/main/docs/architecture.md)): qui la sintesi operativa.
- Quarkus 4.0.1, Java 21, `./mvnw`; Jackson 3 (`tools.jackson.*`, annotazioni in `com.fasterxml.jackson.annotation`)
- PostgreSQL 18, Flyway (`src/main/resources/db/migration`, `V<x.y.z>__descrizione.sql`)
- MyBatis: query statiche in annotazione su `it/vitalegi/spesucce/<dominio>/XMapper.java`; solo SQL dinamico e
  statement con frammenti `<sql>`/`<include>` (es. `allEntries`) in `src/main/resources/it/vitalegi/spesucce/<dominio>/XMapper.xml`.
  Mai lo stesso statement in entrambi, niente provider Java; un `@Select` che non usa il risultato (es. `FOR UPDATE`)
  dichiara comunque un tipo di ritorno. Parametri `#{...}`; `${...}` solo per `<include>` o whitelist (es. `EntrySort`).
- Codice per dominio (`account`, `board`, `entry`, `stats`, ...): resource, service, mapper e DTO insieme.
- OIDC (Cognito) solo per validare gli access token; Hibernate Validator; Lombok

<!-- standard:inizio — copia di platform-3/docs/claude-md-standard.md: modificare lì, non qui -->
## Regole comuni

**Richieste**
- Richieste non chiare: **fermarsi e chiedere prima di lavorare**, con una domanda breve e le opzioni, anche se una
  lettura sembra la più probabile. Sui dettagli con una scelta ovvia si procede e si dice quale scelta è stata fatta.
  Le attività automatiche (es. l'aggiornamento delle librerie) non hanno nessuno a cui chiedere: scelgono l'opzione
  più prudente e la segnalano nel riepilogo.

**Git**
- Prima di staccare un branch: `git fetch` e allineare a `origin/main`. Un branch già mergiato non si riusa: si riparte da `main`.
- Prima di aprire una PR: `git fetch` e controllare di essere allineati a `origin/main` (rebase o merge), poi rilanciare i controlli.
- Preferire **un solo argomento per PR**; la PR segue il template del repository. Il merge lo fa il proprietario.
- Messaggi di commit in inglese.

**Test**
- **TDD**: prima il test che fallisce, poi il codice.
- Un test verifica un **effetto** del codice (risposta, stato del database, calcolo, chiamata con parametri calcolati,
  gestione di un errore), con asserzioni sensate; mai solo i dati preparati dal test, mai scritto per alzare la coverage.
  Ogni test ha almeno un'asserzione.
- Mai saltare, disabilitare o mettere in quarantena un test per avere la CI verde: si corregge il test o il codice.
- Prima di ogni commit si eseguono i controlli locali del repository (comandi in questo file).

**Dipendenze, documentazione, segreti**
- Nuove librerie o estensioni: **chiedere prima** (licenza MIT o Apache-2.0, nessuna chiave di licenza).
- La documentazione di una funzionalità va nello stesso commit.
- Mai segreti nei file. Nei repository pubblici nessuna informazione sull'infrastruttura (host, domini, ID, percorsi).
- Date in UTC; gli orari dati al proprietario sono in Europe/Rome (con CET/CEST).
<!-- standard:fine -->

## Regole specifiche
- Nomi dei test `given_X_when_Y_then_Z`, corpo diviso nei blocchi `// given`, `// when`, `// then`.
- Asserzioni con AssertJ.
- **Ogni funzionalita' va documentata** in `docs/` (modello dati, flussi, controllo accessi) nello stesso commit.
- Branch principale: `main`.

## Autenticazione
- Token Cognito validati da `quarkus-oidc` (application-type `service`, claim `token_use=access` e `client_id` da
  `quarkus.oidc.client-id`).
- Login, refresh e logout non sono nel backend: li fa il servizio condiviso `auth` (`/api/auth/*`, vedi `docs/flows.md`).
- Il `sub` dell'utente corrente si legge da `CurrentUser`, mai direttamente dal principal.
- **Login simulato (solo sandbox di Claude):** `./mvnw quarkus:dev -Dquarkus.profile=dev,sandbox`, poi header
  `X-Sandbox-User: <sub>`. E' governato dalla proprieta' di build `spesucce.auth.sandbox.enabled`: nelle build normali
  il bean non esiste. In locale si usa un'utenza reale su Cognito.

## API (prefisso `/api` lato frontend, rimosso dal proxy)
| Risorsa | Endpoint | Chi |
|---|---|---|
| Utente | `GET /users/me` (creato al primo accesso), `PUT /users/me` `{displayName}` (max 100, vuoto = username) | autenticato |
| Board | `POST/GET /boards` (`features: {goals}`), `GET/PUT/DELETE /boards/{id}` (delete logica, purge dopo 30 gg all'avvio), `PUT .../features` `{goals, confirmDataLoss?}` (409 con conteggio se ci sono dati), `PUT .../color` `{color}` (personale, palette Tailwind, null = nessuno) | membri; modifica/cancella owner |
| Inviti | `POST /boards/{id}/invites` (monouso, 7 gg), `POST /invites/{token}/accept` (404/410) | owner / autenticato |
| Membri | `GET /boards/{id}/members`, `DELETE /boards/{id}/members/{userId}` | membri / owner |
| Account | `GET/POST /boards/{id}/accounts`, `PUT/DELETE .../{accountId}` (409 se ha entry, trasferimenti o ricorrenze), `POST .../{accountId}/close` `{closedAt?}` / `reopen` | membri / owner |
| Preferito | `GET/PUT /boards/{id}/favourite-account` (`{accountId}`, null = nessuno) | membri |
| Categorie | `GET/POST /boards/{id}/categories`, `PUT` (solo nome) `/DELETE` (409 se ha entry), `POST .../{categoryId}/archive` / `restore` | membri / owner |
| Tag | `GET/POST /boards/{id}/tags`, `PUT/DELETE .../{tagId}` | membri / owner |
| Entry | `GET /boards/{id}/entries` (search, tagIds, accountId, categoryId, from, to, sort=date/amount/description/tag, dir, page, size), `POST`, `GET/PUT/DELETE .../{entryId}` | membri |
| Trasferimenti | `GET /boards/{id}/transfers` (accountId, from, to, page, size), `POST`, `GET/PUT/DELETE .../{transferId}` | membri |
| Statistiche | `GET /boards/{id}/balances?date`, `GET .../stats/summary?from&to`, `.../stats/trend?from&to&granularity&groupBy`, `.../stats/balance-trend?from&to&granularity` | membri |
| Obiettivi | `GET/POST /boards/{id}/goals`, `GET/PUT/DELETE .../{goalId}`, `GET .../goals/applicable?date&categoryId` (204 se nessuno), `GET .../goals/status?from&to` (periodo + cumulato); 404 se disabilitati sulla board | membri / owner |
| Ricorrenze | `GET/POST /boards/{id}/recurrences`, `GET/PUT/DELETE .../{recurrenceId}` (`?scope=ALL\|FUTURE&from`), `GET .../recurrences/occurrences?from&to`; le occorrenze compaiono in entry, saldi, statistiche e obiettivi | membri |
| Trasferimenti ricorrenti | `GET/POST /boards/{id}/transfer-recurrences`, `GET/PUT/DELETE .../{recurrenceId}` (`?scope=ALL\|FUTURE&from`); le occorrenze compaiono in trasferimenti, saldi, statistiche per account e obiettivi, mai tra le spese | membri |
| Cashflow | `GET /boards/{id}/cashflow?from&to&groupBy=NONE\|CATEGORY` (entry con `cashflowMonths` spalmate su N mesi) | membri |
| Audit log | `GET /boards/{id}/audit?entityType&entityId&action&page&size` (scritto da tutti i service, `AuditService.log`) | membri |
| CSV | `GET /boards/{id}/export/entries\|transfers` (membri), `POST .../import/entries\|transfers` (owner, atomico, 400 con `errors`) | membri / owner |
| Bulk | `POST /boards/{id}/entries/bulk-delete` `{entryIds}`, `bulk-update` `{entryIds, accountId?, categoryId?, addTagIds?, removeTagIds?, description?}` (atomiche) | membri |

Convenzioni: account chiusi e categorie archiviate non si usano in operazioni nuove (409); chi non e' membro riceve 404; un member su azioni da owner 403; duplicati 409; importi `NUMERIC(19,6)`
positivi (il segno dipende dal tipo di categoria).

## Test
- `./mvnw test` avvia Postgres 18.7 con Dev Services (serve Docker).
- **Maven Central e 429**: CI e Dockerfile lanciano Maven con `scripts/mvn-retry.sh` (ripete solo i download rifiutati; con `MVN_CMD=./mvnw` per il wrapper) e la CI usa `actions/cache` su `~/.m2/repository` con chiave di ripiego. Test dello script: `scripts/test-mvn-retry.sh` (gira in CI).
- Nei test l'autenticazione si simula con `@TestSecurity` / `@OidcSecurity`; il tenant OIDC e' disattivato nel profilo `test`.
- Test delle API: estendere `support.ApiTest` con `@QuarkusTest @TestProfile(SandboxProfile.class)`; `as("utente")`
  sceglie l'utente via `X-Sandbox-User`, il database viene pulito prima di ogni test.

## Dipendenze
- `node scripts/bump-deps.mjs` (report) / `--apply` (patch e minor verificati con `mvnw verify` e OSV.dev; major solo
  riportate). Dettagli in [`docs/dependencies.md`](docs/dependencies.md); test con `node --test scripts/__tests__/*.test.mjs`.

## Deploy
- Versione unica per BE e FE: `deploy/script/bump-version.ps1 X.Y.Z` (il frontend è la cartella `spesucce-fe` accanto, oppure `-FrontendDir`; `-DryRun` per provare) (commit,
  tag `vX.Y.Z` e release GitHub in entrambi i repository).
- Immagine: il tag avvia `release.yml` (CI, build `linux/arm64`, Trivy, push su `ghcr.io/vitalegi/spesucce-be:X.Y.Z`,
  senza `latest`) con il workflow condiviso di `platform-3-workflows` (`docker/Dockerfile`, contesto = radice).
- Sul Raspberry `/opt/stacks/spesucce/release.sh X.Y.Z` (stack versionato in platform-3 `stacks/spesucce`). Dettagli in
  [`docs/release.md`](docs/release.md).
