# spesucce-be

Backend di Spesucce (spese personali e condivise). Frontend: `vitalegi/spesucce-fe`.

Contesto complessivo del progetto (decisioni, stato delle issue, indicazioni per le sessioni cloud):
[`docs/CONTEXT.md`](docs/CONTEXT.md), identico nei due repository: aggiornarlo in entrambi.

Documentazione: [`docs/`](docs/README.md) (modello dati, flussi attesi, controllo accessi).

## Stack
- Quarkus 4.0, Java 21, Maven wrapper (`./mvnw`); JSON con Jackson 3 (`tools.jackson.*`, annotazioni ancora in
  `com.fasterxml.jackson.annotation`)
- PostgreSQL 18, Flyway (`src/main/resources/db/migration`, versioni `V<x.y.z>__descrizione.sql`)
- MyBatis (`quarkus-mybatis`), `map-underscore-to-camel-case` attivo, stesso criterio di pathfinder: **query statiche
  in annotazione** (`@Select`/`@Insert`/`@Update`/`@Delete`, text block anche per quelle lunghe) sull'interfaccia
  `it/vitalegi/spesucce/<dominio>/XMapper.java`; **solo l'SQL dinamico** (`<if>`, `<foreach>`, `<choose>`, `<where>`,
  `<bind>`) **in XML** in `src/main/resources/it/vitalegi/spesucce/<dominio>/XMapper.xml` (caricato per convenzione).
  In XML restano anche gli statement che usano frammenti `<sql>`/`<include>` condivisi (es. `allEntries`, colonne),
  per non duplicarli. Lo stesso statement mai in entrambi; niente provider Java. Un `@Select` che non usa il risultato
  (es. `FOR UPDATE`) dichiara comunque un tipo di ritorno.
- Parametri: sempre `#{...}` (bind JDBC). `${...}` solo per testo SQL interno: proprieta' di `<include>` o valori da
  whitelist (es. `EntrySort`), mai input dell'utente.
- Codice organizzato per dominio (`account`, `board`, `entry`, `stats`, ...): resource, service, mapper e DTO insieme.
- OIDC (AWS Cognito) per validare gli access token; Hibernate Validator; Lombok

## Regole di lavoro
- Richieste non chiare: **fermarsi e chiedere prima di lavorare**. Se una richiesta si puo' leggere in piu' modi che
  porterebbero a lavoro diverso, fare una domanda breve con le opzioni, anche se una lettura sembra la piu' probabile.
  Sui dettagli con una scelta ovvia si procede e lo si dice. Eccezione: le attivita' automatiche (es. l'aggiornamento
  librerie del sabato) non hanno nessuno a cui chiedere: scelgono l'opzione piu' prudente e la segnalano nel riepilogo.
- **TDD**: prima il test che fallisce, poi il codice.
- Nomi dei test `given_X_when_Y_then_Z`, corpo diviso nei blocchi `// given`, `// when`, `// then`.
- Asserzioni con AssertJ. Ogni test ha **almeno un'asserzione** e verifica un comportamento del codice (risposte,
  stato del DB, calcoli), mai solo i dati preparati dal test stesso.
- **Nuove librerie o estensioni: chiedere prima** di aggiungerle al `pom.xml`.
- **Ogni funzionalita' va documentata** in `docs/` (modello dati, flussi, controllo accessi) nello stesso commit.
- Branch principale: `main`.

## Autenticazione
- Token Cognito validati da `quarkus-oidc` (application-type `service`).
- `/auth/callback`, `/auth/refresh`, `/auth/logout`, `/auth/me` in `auth/resource/AuthResource`; refresh token in cookie
  httpOnly `refresh_token` (path `/api/auth`).
- Il `sub` dell'utente corrente si legge da `CurrentUser`, mai direttamente dal principal.
- **Login simulato (solo sandbox di Claude):** `./mvnw quarkus:dev -Dquarkus.profile=dev,sandbox`, poi header
  `X-Sandbox-User: <sub>`. E' governato dalla proprieta' di build `spesucce.auth.sandbox.enabled`: nelle build normali
  il bean non esiste. In locale si usa un'utenza reale su Cognito.

## API (prefisso `/api` lato frontend, rimosso dal proxy)
| Risorsa | Endpoint | Chi |
|---|---|---|
| Utente | `GET /users/me` (creato al primo accesso) | autenticato |
| Board | `POST/GET /boards` (`features: {goals}`), `GET/PUT/DELETE /boards/{id}` (delete logica, purge dopo 30 gg all'avvio), `PUT .../features` `{goals, confirmDataLoss?}` (409 con conteggio se ci sono dati) | membri; modifica/cancella owner |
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
| Cashflow | `GET /boards/{id}/cashflow?from&to&groupBy=NONE\|CATEGORY` (entry con `cashflowMonths` spalmate su N mesi) | membri |
| Audit log | `GET /boards/{id}/audit?entityType&entityId&action&page&size` (scritto da tutti i service, `AuditService.log`) | membri |
| CSV | `GET /boards/{id}/export/entries\|transfers` (membri), `POST .../import/entries\|transfers\|cosucce\|budget-buddy` (owner, atomico, 400 con `errors`) | membri / owner |
| Bulk | `POST /boards/{id}/entries/bulk-delete` `{entryIds}`, `bulk-update` `{entryIds, accountId?, categoryId?, addTagIds?, removeTagIds?, description?}` (atomiche) | membri |

Convenzioni: account chiusi e categorie archiviate non si usano in operazioni nuove (409); chi non e' membro riceve 404; un member su azioni da owner 403; duplicati 409; importi `NUMERIC(19,6)`
positivi (il segno dipende dal tipo di categoria).

## Test
- `./mvnw test` avvia Postgres 18.6 con Dev Services (serve Docker).
- Nei test l'autenticazione si simula con `@TestSecurity` / `@OidcSecurity`; il tenant OIDC e' disattivato nel profilo `test`.
- Test delle API: estendere `support.ApiTest` con `@QuarkusTest @TestProfile(SandboxProfile.class)`; `as("utente")`
  sceglie l'utente via `X-Sandbox-User`, il database viene pulito prima di ogni test.

## Dipendenze
- `node scripts/bump-deps.mjs` (report) / `--apply` (patch e minor verificati con `mvnw verify` e OSV.dev; major solo
  riportate). Dettagli in [`docs/dependencies.md`](docs/dependencies.md); test con `node --test scripts/__tests__/*.test.mjs`.

## Deploy
- Versione unica per BE e FE: `deploy/script/bump-version.ps1 -baseDir <cartella dei due repo> -version X.Y.Z` (commit,
  tag `vX.Y.Z` e release GitHub in entrambi i repository).
- Immagine: `deploy/script/build-and-push-backend.ps1 -baseDir ... -version X.Y.Z` compila sul PC e pubblica
  `vitalegi/spesucce-be:X.Y.Z` (+ `latest`) su Docker Hub per amd64 e arm64 (`docker/Dockerfile`, contesto = radice).
- Sul Raspberry solo `pull` + `up -d` (compose di produzione da definire con BE-19). Dettagli in
  [`docs/release.md`](docs/release.md).
