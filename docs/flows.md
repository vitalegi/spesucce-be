# Flussi attesi

## Autenticazione (Cognito Hosted UI + PKCE, servizio condiviso `auth`)

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant C as Cognito Hosted UI
    participant A as Servizio auth
    participant BE as Backend
    FE->>A: GET /api/auth/config (dominio e client id, scelti dall'host)
    FE->>FE: genera code_verifier, salva in sessionStorage
    FE->>C: redirect /oauth2/authorize (code_challenge S256)
    C-->>FE: redirect /callback?code=...
    FE->>A: POST /api/auth/callback {code, code_verifier}
    A->>C: POST /oauth2/token (authorization_code)
    C-->>A: access, id, refresh token
    A-->>FE: access_token + cookie httpOnly di refresh (path /api/auth)
    FE->>BE: API con Authorization: Bearer access_token
    Note over FE,A: su 401 il FE chiama POST /api/auth/refresh (cookie) e ritenta una volta
    FE->>A: GET /api/auth/logout
    A-->>FE: 303 verso il logout Cognito, cookie scaduto
```

- Il backend non espone più `/auth/*`: valida solo gli access token con `quarkus-oidc` (application type `service`,
  claim `token_use=access` e `client_id` uguale a `QUARKUS_OIDC_CLIENT_ID`).
- Il refresh token sta in un cookie httpOnly, Secure, SameSite=Strict con path `/api/auth`: il frontend non lo vede mai.
- **Login simulato (solo sandbox di Claude)**: con il profilo `sandbox` l'header `X-Sandbox-User` identifica l'utente
  senza verifiche. Il bean esiste solo se la build è fatta con `spesucce.auth.sandbox.enabled=true`.

## Primo accesso

Alla prima richiesta autenticata che ha bisogno dell'utente (`UserService.current()`), si cerca `app_user` per `sub`;
se manca viene creato (`INSERT ... ON CONFLICT DO NOTHING`, sicuro con richieste concorrenti). Il risultato è
memorizzato per la durata della richiesta. `GET /users/me` restituisce l'utente `{id, sub, username, displayName}`.

## Nome visualizzato

`PUT /users/me {displayName}` (l'utente stesso): il nome viene salvato senza spazi iniziali e finali, al massimo 100
caratteri (altrimenti 400); vuoto o `null` torna allo username di Cognito. Il nome visualizzato (o lo username, se non
impostato) è quello che compare ovunque si mostra un utente: `displayName` nell'elenco dei membri, `user` nell'audit
log, `createdBy`/`updatedBy` di movimenti, trasferimenti e ricorrenze. Il nome si legge al momento della richiesta,
quindi un cambio vale anche per le righe già scritte. La modifica non è legata a una board e non entra nell'audit log.

## Ciclo di vita della board

1. `POST /boards {name, currency, features?: {goals}}`: crea la board e l'utente ne diventa **owner** (stessa
   transazione). Senza `features` tutte le funzionalità opzionali sono abilitate.
2. `GET /boards`: board non cancellate di cui l'utente è membro, con il suo ruolo, `features` e il suo `color`.
3. `PUT /boards/{id}` (owner): nome e valuta (le funzionalità non cambiano).
4. `DELETE /boards/{id}` (owner): **cancellazione logica**; la board sparisce per tutti.
5. All'avvio dell'applicazione le board cancellate da più di 30 giorni vengono eliminate con tutti i dati.

### Colore personale

`PUT /boards/{id}/color {color}` (qualsiasi membro): il colore con cui **l'utente** vuole riconoscere la board, per
distinguere più board a colpo d'occhio. È una preferenza personale: ogni membro ha il suo, gli altri non lo vedono, non
entra nell'audit log (anche l'istantanea della board nell'audit non lo contiene). Valori: i 17 colori della palette di
Tailwind (vedi `board_member.color`), `null` = nessun colore; altri valori → 400. Restituisce la board aggiornata.

### Funzionalità della board

Movimenti, ricorrenze e trasferimenti sono sempre attivi; gli **obiettivi** sono opzionali (`features.goals`).

- `PUT /boards/{id}/features {goals, confirmDataLoss?}` (owner) restituisce la board aggiornata.
- Abilitare non richiede conferme. Disabilitare una funzionalità **senza dati** neanche.
- Disabilitare gli obiettivi quando ne esistono: senza `confirmDataLoss: true` risponde **409** con
  `{message, goals: <quanti verrebbero cancellati>}` e non cambia nulla; con la conferma cancella tutti gli
  obiettivi (audit `GOAL DELETE` per ciascuno) e disabilita la funzionalità nella stessa transazione.
- Con gli obiettivi disabilitati tutti gli endpoint `/boards/{id}/goals/**` rispondono **404**, per owner e member.
- Ogni modifica è registrata nell'audit log (`BOARD UPDATE`).

## Inviti e membri

```mermaid
sequenceDiagram
    participant O as Owner
    participant BE as Backend
    participant U as Invitato
    O->>BE: POST /boards/{id}/invites
    BE-->>O: {token, expiresAt = +7 giorni}
    O-->>U: condivide il link /invite/{token}
    U->>BE: POST /invites/{token}/accept
    alt token sconosciuto o board cancellata
        BE-->>U: 404
    else gia' membro
        BE-->>U: 200 board (invito NON consumato)
    else scaduto o gia' usato
        BE-->>U: 410
    else valido
        BE->>BE: aggiunge MEMBER, marca l'invito come usato (lock FOR UPDATE)
        BE-->>U: 200 board
    end
```

- `GET /boards/{id}/members`: elenco `{userId, username, displayName, role, joinedAt}`.
- `DELETE /boards/{id}/members/{userId}` (owner): l'owner non è rimovibile (409); account e movimenti restano.

## Anagrafiche

- **Account** (`/boards/{id}/accounts`, gestione owner): saldo iniziale opzionale (default 0); nome univoco.
  Cancellazione rifiutata (409) se l'account ha movimenti.
- **Account preferito** (`GET/PUT /boards/{id}/favourite-account`, ogni membro per sé): `accountId: null` lo azzera.
- **Categorie** (`/boards/{id}/categories`, gestione owner): tipo `INCOME`/`EXPENSE` fissato alla creazione, `PUT`
  rinomina soltanto. Cancellazione rifiutata (409) se ha entry.
- **Tag** (`/boards/{id}/tags`, gestione owner): cancellarlo lo toglie dalle entry.

## Account chiusi e categorie archiviate

Un account non più usato (conto estinto) si **chiude** e una categoria si **archivia**, invece di eliminarli: restano
nello storico, nei filtri, nell'elenco dei movimenti, nelle statistiche, negli obiettivi e nell'export.

- `POST /boards/{id}/accounts/{accountId}/close` `{closedAt?}` (owner; senza data = oggi) e `.../reopen`;
  `POST /boards/{id}/categories/{categoryId}/archive` e `.../restore` (owner). Rispondono con l'elemento aggiornato e
  lasciano una riga nell'audit log.
- La chiusura è **rifiutata (409)** se l'account ha ricorrenze (di entry o di trasferimenti) che generano ancora occorrenze dopo la data di
  chiusura (senza fine o con fine successiva): prima vanno terminate o spostate.
- Alla chiusura l'account smette di essere il **preferito** di chiunque l'avesse scelto; non può tornare preferito
  finché è chiuso (409).
- **Operazioni nuove** con un account chiuso o una categoria archiviata sono rifiutate con **409**: nuove entry,
  trasferimenti, ricorrenze, spostamenti in blocco (`bulk-update`). In **modifica** restano ammessi l'account e la
  categoria già usati dall'elemento (si può correggere un vecchio movimento senza cambiarne l'account); passare a un
  account chiuso o a una categoria archiviata è rifiutato. L'**import CSV** risponde 400 con le righe che li nominano.
- Le quote degli obiettivi e il saldo cumulato restano invariati.
- **Andamento del saldo** (`stats/balance-trend`): la linea di un account chiuso si ferma al periodo che contiene la
  data di chiusura.

## Movimenti (entry)

### Inserimento e modifica
`POST /boards/{id}/entries` e `PUT .../{entryId}` (ogni membro, su qualunque account):
1. verifica che l'utente sia membro;
2. verifica che account, categoria e tag appartengano alla board (altrimenti 404);
3. salva l'entry (autore in `created_by`/`updated_by`) e **sostituisce** l'insieme dei tag;
4. restituisce l'entry con `categoryType`, tag e nomi degli autori.

### Ricerca
`GET /boards/{id}/entries` con parametri opzionali:

| Parametro | Effetto |
|---|---|
| `search` | sottostringa della descrizione, senza distinguere maiuscole (`%` e `_` trattati come testo) |
| `tagIds` (ripetibile) | entry con **almeno uno** dei tag |
| `accountId`, `categoryId` | filtro esatto |
| `from`, `to` | intervallo di date incluso |
| `sort` | `date` (default, decrescente), `amount`, `description`, `tag` (primo tag in ordine alfabetico, entry senza tag in fondo) |
| `dir` | `asc` / `desc` |
| `page`, `size` | paginazione, `size` 1–200 (default 50) |

Risposta: `{items, total, page, size}`. L'ordinamento arriva nell'SQL solo da una whitelist (`EntrySort`).

### Operazioni in blocco
- `POST /boards/{id}/entries/bulk-delete {entryIds}`
- `POST /boards/{id}/entries/bulk-update {entryIds, accountId?, categoryId?, addTagIds?, removeTagIds?, description?}`
  (almeno una modifica): account e categoria nuovi (utilizzabili, vedi account chiusi), tag da **aggiungere** (quelli
  già presenti restano una volta sola) e da **togliere** (gli altri tag di ogni entry restano), descrizione uguale per
  tutte (`null` o assente = invariata, stringa vuota = nessuna descrizione). Lo stesso tag in `addTagIds` e
  `removeTagIds` → 400; tag di altre board → 404. Una riga di audit log per entry, con i valori aggiornati

Sono **atomiche**: se anche una sola entry non appartiene alla board non cambia nulla (404). Da 1 a 500 entry.

## Trasferimenti

`/boards/{id}/transfers` (ogni membro, su qualunque account):
- `POST` / `PUT .../{transferId}`: data, `fromAccountId`, `toAccountId` (diversi, altrimenti 400; della stessa board,
  altrimenti 404), importo > 0, descrizione opzionale. Autore in `created_by` / `updated_by`.
- `GET`: elenco paginato (`page`, `size` ≤ 200), più recenti prima; filtri `accountId` (trasferimenti in cui l'account
  è origine **o** destinazione), `from`, `to`. Comprende le occorrenze dei trasferimenti ricorrenti (vedi sotto).
- `DELETE .../{transferId}`.

Un account con trasferimenti non è cancellabile (409), come per le entry.

## Ricorrenze

`/boards/{id}/recurrences` (ogni membro, come le entry): `{frequency: WEEKLY|MONTHLY, startDate, endDate?, accountId,
categoryId, amount, description?, tagIds?}`; riferimenti di altre board 404, `endDate < startDate` 400.

- `GET` (elenco, più recenti prima), `GET/POST`, `PUT .../{recurrenceId}`, `DELETE .../{recurrenceId}`.
- **Modifica stile Google Calendar** con `?scope=ALL|FUTURE&from=<data occorrenza>`:
  - `ALL` (default): cambia tutta la serie, comprese le occorrenze passate;
  - `FUTURE`: la serie attuale finisce il giorno prima di `from` e ne nasce una nuova con i dati della richiesta che
    parte da `from` (lo `startDate` della richiesta viene ignorato); la risposta è la **nuova** serie. Se `from` coincide
    con l'inizio della serie equivale ad `ALL`. `from` mancante → 400.
- **Cancellazione**: `ALL` elimina la serie; `FUTURE&from` la fa finire il giorno prima di `from`.
- `GET /boards/{id}/recurrences/occurrences?from&to` (obbligatori, al massimo ~10 anni): occorrenze di tutte le serie
  nell'intervallo, con la forma di una entry (`id` null, `recurrenceId`, data, account, categoria, importo, tag).

**Le occorrenze contano come entry** ovunque si leggono i movimenti categorizzati, senza job né righe salvate:
- `GET /entries`: compaiono con `id` null e `recurrenceId`, fino a `to` (senza `to` fino a oggi: le occorrenze future
  non si vedono); filtri, ricerca e ordinamenti valgono anche per loro (i tag sono quelli della serie). Le operazioni
  in blocco e `GET/PUT/DELETE /entries/{id}` riguardano solo le entry reali;
- saldi, statistiche (senza `to`: fino a oggi) e stato degli obiettivi.

### Trasferimenti ricorrenti

`/boards/{id}/transfer-recurrences` (ogni membro): `{frequency: WEEKLY|MONTHLY, startDate, endDate?, fromAccountId,
toAccountId, amount, description?}`; account uguali o `endDate < startDate` 400, account di altre board 404.
`GET` (elenco), `GET/POST`, `PUT/DELETE .../{recurrenceId}` con `?scope=ALL|FUTURE&from` come le ricorrenze delle
entry. Audit log con `entityType=TRANSFER_RECURRENCE`.

**Le occorrenze contano come trasferimenti**, mai come spese:
- `GET /transfers`: compaiono con `id` null e `recurrenceId`, fino a `to` (senza `to` fino a oggi); `GET/PUT/DELETE
  /transfers/{id}` riguardano solo i trasferimenti reali;
- saldi e andamento del saldo, statistiche per account (`transfersIn`, `transfersOut`, `netExpense`) e stato degli
  obiettivi (anche il cumulato, fino a oggi);
- non entrano nei totali per categoria, nell'andamento di entrate/uscite, nel cashflow e nell'export CSV.

## Cashflow

Una spesa annuale (assicurazione, bollo…) pesa su un solo mese nelle statistiche; il cashflow la distribuisce. Sulla
entry si imposta `cashflowMonths` (2–120, opzionale; `POST/PUT /entries`): nella vista cashflow l'importo diventa N quote
mensili da `amount / N` (6 decimali, l'ultima assorbe il resto) a partire dal mese della entry. Le entry senza
`cashflowMonths` e le occorrenze delle ricorrenze contano per intero nel loro mese; i trasferimenti non entrano.
**Statistiche, saldi e obiettivi continuano a usare la entry intera.**

`GET /boards/{id}/cashflow?from&to&groupBy` (membri; `from`/`to` obbligatori, al massimo 240 mesi):
- `groupBy=NONE` (default): un punto per **ogni** mese dell'intervallo, anche a zero:
  `[{month, income, expense, net}]` (`month` = primo giorno del mese);
- `groupBy=CATEGORY`: solo le combinazioni mese/categoria con quote, con `categoryId` e `categoryType`.

Le quote di entry precedenti a `from` che cadono nell'intervallo vengono contate.

## Audit log

Ogni scrittura su board (modifica/cancellazione), membri (ingresso con invito, rimozione), account, categorie, tag,
entry (anche in blocco), trasferimenti, ricorrenze e obiettivi aggiunge una riga all'audit log, con l'autore e
l'istantanea JSON dell'elemento.

`GET /boards/{id}/audit?entityType&entityId&action&page&size` (tutti i membri): righe più recenti prima,
`{items: [{id, createdAt, user, entityType, entityId, action, data}], total, page, size}`; `size` 1–200 (default 50),
valori di `entityType`/`action` sconosciuti → 400. Con `entityType` + `entityId` si ottiene la storia di un elemento.

## Import / export CSV

**Export** (membri), testo `text/csv` separato da `;` con intestazione, RFC 4180 (campi con `;`, virgolette o a capo
tra virgolette), date ISO, importi con il punto e senza zeri finali:
- `GET /boards/{id}/export/entries`: `date;account;category;type;amount;description;tags;cashflowMonths` (tag separati
  da `|`), solo entry reali (non le occorrenze delle ricorrenze), in ordine di data;
- `GET /boards/{id}/export/transfers`: `date;fromAccount;toAccount;amount;description`.

**Import** (owner, perché crea anagrafiche): corpo `text/plain` o `text/csv`, risposta
`{entries, transfers, createdAccounts, createdCategories, createdTags}`.
- `POST /boards/{id}/import/entries` e `.../import/transfers`: gli stessi formati dell'export (l'intestazione è
  facoltativa, date ISO). I formati di cosucce e budget-buddy, usati per le migrazioni, sono stati rimossi
  (issue #48): i relativi endpoint rispondono 404.

Regole comuni: importi `1250.15` o all'italiana `1.250,15 €` (con la virgola i punti sono separatori delle migliaia),
al massimo 6 decimali; account, categorie (nome + tipo) e tag si cercano per nome senza distinguere maiuscole e
vengono **creati** se mancano (saldo iniziale 0). L'import è **atomico**: con anche un solo errore risponde 400
`{error, errors: [{line, message}]}` (al massimo 100 errori, `line` = riga del file, 0 = file intero) e non modifica
nulla. Ogni entry, trasferimento e anagrafica creati finiscono nell'audit log. Al massimo 20.000 righe.

## Saldi e statistiche

Tutti gli endpoint sono per i membri della board. "Entry" comprende anche le occorrenze delle ricorrenze fino alla
data considerata, "trasferimenti" le occorrenze dei trasferimenti ricorrenti. Convenzioni di calcolo:
- **saldo di un account** a una data = saldo iniziale + entrate − uscite + trasferimenti in entrata − trasferimenti
  in uscita, considerando i movimenti fino a quella data inclusa;
- **totali della board e per categoria**: solo entry (i trasferimenti non sono spese né entrate);
- **per account**: entrate, uscite, trasferimenti in entrata/uscita e **uscite nette** = uscite + trasferimenti in
  uscita − trasferimenti in entrata (modello B, base degli obiettivi).

| Endpoint | Parametri | Risposta |
|---|---|---|
| `GET /boards/{id}/balances` | `date` (default oggi) | `[{date, accountId, balance}]` |
| `GET /boards/{id}/stats/summary` | `from`, `to` opzionali (senza = tutta la storia) | `{income, expense, net, byCategory: [{categoryId, categoryType, total}], byAccount: [{accountId, income, expense, transfersIn, transfersOut, netExpense}]}` |
| `GET /boards/{id}/stats/trend` | `from`, `to` obbligatori; `granularity` `DAY`/`WEEK`/`MONTH` (default)/`YEAR`; `groupBy` `NONE` (default)/`CATEGORY`/`ACCOUNT` | `[{periodStart, categoryId?, categoryType?, accountId?, income, expense, transfersIn?, transfersOut?, netExpense?}]` |
| `GET /boards/{id}/stats/balance-trend` | `from`, `to`, `granularity` | `[{date, accountId, balance}]`: saldo a fine di ogni periodo (l'ultimo si ferma a `to`) |

- Con `groupBy=NONE` tutti i periodi dell'intervallo compaiono, anche a zero (asse continuo per i grafici); con
  `CATEGORY`/`ACCOUNT` solo le combinazioni con movimenti.
- Le settimane iniziano il lunedì. Al massimo 1000 periodi per richiesta (altrimenti 400); `from` > `to` → 400.
- SQL in `stats/StatsMapper.xml`: frammenti riusati con `<sql>` / `<include>` e proprietà con nome; nessun valore
  dell'utente concatenato, l'unità di tempo arriva solo dall'enum `Granularity`.

## Obiettivi

Gli obiettivi dicono come le **uscite** della board vanno ripartite tra gli account (es. Giorgio 60%, Federica 40%).
Gestione owner, lettura per tutti i membri.

- `POST /boards/{id}/goals` / `PUT .../{goalId}` con `{categoryId?, validFrom?, validTo?, shares: [{accountId,
  percentage}]}`:
  1. date entrambe presenti (con `validFrom <= validTo`) o entrambe assenti (default), altrimenti 400;
  2. categoria della board (404) e di tipo `EXPENSE` (400);
  3. una quota per ogni account della board: account estraneo 404, duplicato o mancante 400, percentuale fuori da
     0–100 o somma diversa da 100 (tolleranza 0,01) 400;
  4. nello stesso ambito un secondo default o un intervallo sovrapposto (anche di un solo giorno) danno 409;
     intervalli adiacenti sono ammessi. In modifica l'obiettivo non entra in conflitto con sé stesso;
  5. in modifica le quote vengono **sostituite**.
- `GET /boards/{id}/goals`: tutti gli obiettivi (globali prima, poi per categoria; default prima degli intervalli),
  ciascuno con le quote di **tutti** gli account attuali (0 per quelli senza quota).
- `GET /boards/{id}/goals/{goalId}`, `DELETE .../{goalId}`.
- `GET /boards/{id}/goals/applicable?date&categoryId`: l'obiettivo che vale alla data per la categoria (senza
  `categoryId` solo i globali), secondo la precedenza categoria con intervallo > default di categoria > globale con
  intervallo > default globale. 204 se nessuno vale; `date` obbligatoria (400).

### Stato degli obiettivi

`GET /boards/{id}/goals/status?from&to` (membri; date opzionali, `from` > `to` → 400). Per ogni uscita del periodo si
cerca l'obiettivo che vale alla sua data per la sua categoria (stessa precedenza di `applicable`). Le **entrate**
contano come **uscite negative** (rimborsi, regali: riducono la spesa da dividere, come in cosucce); gli obiettivi di
categoria esistono solo per le uscite, quindi a un'entrata si applica solo un obiettivo globale:

- **atteso** di un account = somma delle uscite coperte (entrate in negativo) × la sua percentuale nell'obiettivo
  applicato;
- **speso** di un account = uscite coperte pagate dall'account − entrate coperte ricevute dall'account + trasferimenti
  in uscita − trasferimenti in entrata
  (modello B: chi paga per un altro o pareggia un debito si avvicina al proprio obiettivo);
- **differenza** = speso − atteso: positiva, "gli altri ti devono X"; negativa, "devi Y"; zero, "sei in pari". La
  somma delle differenze di tutti gli account è zero.

I movimenti senza alcun obiettivo applicabile non entrano né nello speso né nell'atteso; le sole uscite tra questi
sono riportate in `uncoveredExpense`.

Risposta: `{from, to, uncoveredExpense, accounts: [{accountId, spent, expected, difference}], cumulative: [...]}`, dove
`accounts` è il periodo richiesto e `cumulative` è il saldo su **tutta la storia della board**, indipendente dal
periodo, come il riepilogo di cosucce: tutte le entry e i trasferimenti, anche con data futura, e le occorrenze delle
ricorrenze (di entry e di trasferimenti) solo fino a oggi (quelle future non sono ancora avvenute). Importi arrotondati a 6 decimali; tutti gli account della board compaiono,
anche a zero.
