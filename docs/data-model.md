# Modello dati

Schema PostgreSQL 18 gestito da Flyway (`src/main/resources/db/migration`). Accesso con MyBatis: interfacce
`*Mapper` in Java: query statiche in annotazione, SQL dinamico (e statement che usano frammenti condivisi) in file XML
con lo stesso percorso sotto `src/main/resources` (`map-underscore-to-camel-case`). Tutte le chiavi primarie sono `BIGINT GENERATED ALWAYS AS IDENTITY`.

## Diagramma

```mermaid
erDiagram
    app_user ||--o{ board_member : "partecipa"
    board ||--o{ board_member : "ha"
    board ||--o{ board_invite : "ha"
    board ||--o{ account : "contiene"
    board ||--o{ category : "contiene"
    board ||--o{ tag : "contiene"
    board ||--o{ entry : "contiene"
    app_user ||--o{ favourite_account : "sceglie"
    account ||--o{ favourite_account : "e' preferito"
    account ||--o{ entry : "usato da"
    category ||--o{ entry : "classifica"
    entry ||--o{ entry_tag : "ha"
    tag ||--o{ entry_tag : "etichetta"
    board ||--o{ transfer : "contiene"
    account ||--o{ transfer : "origine / destinazione"
    board ||--o{ goal : "contiene"
    category |o--o{ goal : "ambito"
    goal ||--o{ goal_share : "ripartisce"
    account ||--o{ goal_share : "quota"
    board ||--o{ recurrence : "contiene"
    recurrence ||--o{ recurrence_tag : "ha"
    board ||--o{ transfer_recurrence : "contiene"
    account ||--o{ transfer_recurrence : "origine / destinazione"
    board ||--o{ audit_log : "storico"
    app_user ||--o{ audit_log : "autore"
```

## Tabelle

### `app_user`
Utente applicativo, creato al primo accesso autenticato (vedi [flows.md](flows.md#primo-accesso)).

| Colonna | Note |
|---|---|
| `sub` | identificativo Cognito (claim `sub`), univoco |
| `username` | claim `username` / `cognito:username`, solo per visualizzazione |
| `display_name` | nome visualizzato scelto dall'utente (max 100); `NULL` = si mostra `username` |

### `board`
Contenitore di tutto il resto. Una board ha **una sola valuta** (`currency`, ISO 4217, 3 lettere maiuscole).

| Colonna | Note |
|---|---|
| `deleted_at` | cancellazione logica: se valorizzata la board non è più visibile a nessuno |
| `goals_enabled` | funzionalità opzionale **obiettivi** (default `true`, anche per le board esistenti prima di BE-24); esposta come `features.goals` |

Le board cancellate da più di **30 giorni** vengono eliminate fisicamente (`BoardPurgeService`, all'avvio
dell'applicazione); la cancellazione si propaga a tutti i figli con `ON DELETE CASCADE`.

### `board_member`
Partecipazione di un utente a una board, PK `(board_id, user_id)`. `role` è `OWNER` o `MEMBER`. Il creatore della
board è l'owner; l'owner non può essere rimosso. `color` è il colore della board scelto dal membro per sé (uno dei
17 colori di Tailwind: red, orange, amber, yellow, lime, green, emerald, teal, cyan, sky, blue, indigo, violet, purple,
fuchsia, pink, rose; `NULL` = nessuno).

### `board_invite`
Link d'invito **monouso** con `token` casuale (32 byte, base64url) valido **7 giorni** (`expires_at`). Quando viene
accettato si valorizzano `accepted_by` e `accepted_at`.

### `account`
Account della board, definito a mano. Può rappresentare:
- un **conto** (Intesa, contanti, Directa…) nelle board personali, per sapere quale conto è stato usato;
- una **persona** nelle board condivise, per sapere chi ha speso.

L'account **non è legato a un utente**; un partecipante può avere più account. `closed_at` (data, opzionale) marca
l'account come **chiuso** da quella data (BE-20): vedi [flows.md](flows.md#account-chiusi-e-categorie-archiviate). Ha un `initial_balance`
(`NUMERIC(19,6)`, default 0). Il nome è univoco nella board senza distinzione di maiuscole
(`account_board_name_uq` su `lower(name)`).

### `favourite_account`
Account preferito di un utente in una board, PK `(board_id, user_id)`: serve a precompilare l'inserimento dei
movimenti. Si azzera se l'account viene eliminato.

### `category`
Categoria di tipo `INCOME` (entrata) o `EXPENSE` (uscita). Il nome è univoco per board **e tipo** (case-insensitive),
quindi "Regali" può esistere sia come entrata sia come uscita. `archived` (default `false`) marca la categoria come
**archiviata** (BE-20). **Il tipo non si modifica** dopo la creazione: cambierebbe
il significato di tutte le entry esistenti.

### `tag`
Etichette libere della board (max 50 caratteri), nome univoco case-insensitive.

### `entry` e `entry_tag`
Movimento categorizzato (entrata o uscita).

| Colonna | Note |
|---|---|
| `entry_date` | data del movimento (`DATE`, senza orario) |
| `amount` | `NUMERIC(19,6)`, **sempre > 0**: il segno dipende dal tipo della categoria |
| `account_id`, `category_id` | devono appartenere alla stessa board (verificato nel service) |
| `description` | opzionale, max 500 caratteri, oggetto della ricerca testuale |
| `cashflow_months` | opzionale, 2–120: spalma l'importo su N mesi nella sola vista cashflow (BE-16) |
| `created_by` / `updated_by` | autore della creazione e dell'ultima modifica (base per l'audit log) |

`entry_tag` collega le entry ai tag (N:N). Eliminare un tag lo toglie dalle entry (`ON DELETE CASCADE`).

### `transfer`
Trasferimento tra due account della stessa board (`from_account_id` → `to_account_id`, diversi tra loro), **senza
categoria**. Campi: `transfer_date`, `amount` (`NUMERIC(19,6)`, > 0), `description` opzionale, autori come per le entry.

**Modello B**: i trasferimenti contano nelle uscite nette per account (chi paga per un altro, o pareggia un debito, si
avvicina al proprio obiettivo) ma non entrano nelle statistiche per categoria né nel totale della board.

### `goal` e `goal_share`
Obiettivo di ripartizione delle uscite tra gli account della board (BE-13).

| Colonna | Note |
|---|---|
| `category_id` | null = obiettivo **globale**; altrimenti una categoria di **uscita** della board |
| `valid_from`, `valid_to` | entrambe null = obiettivo di **default** (vale sempre); altrimenti intervallo di date esatte, estremi inclusi, `valid_from <= valid_to` |

`goal_share` (PK `(goal_id, account_id)`) contiene la percentuale (`NUMERIC(9,6)`, 0–100) di ogni account. Alla
creazione serve una quota per **ogni** account della board e la somma deve essere 100% (tolleranza 0,01); gli account
creati dopo valgono 0% finché l'obiettivo non viene modificato.

Nello stesso ambito (globale o una categoria) non possono esistere due default (`goal_default_uq`) né due intervalli
sovrapposti (controllo nel service, con lock sulla riga della board). Eliminare una categoria elimina i suoi obiettivi;
eliminare un account (possibile solo senza movimenti) elimina le sue quote.

**Precedenza** per una data e una categoria: obiettivo della categoria con intervallo > default della categoria >
globale con intervallo > default globale.

### `recurrence` e `recurrence_tag`
Serie ricorrente di entry (BE-15): stessi campi di una entry (account, categoria, importo > 0, descrizione, tag in
`recurrence_tag`, autori) più `frequency` (`WEEKLY` / `MONTHLY`), `start_date` e `end_date` opzionale
(`end_date >= start_date`).

Le **occorrenze non sono salvate**: si calcolano al volo nelle query (frammenti `occurrences` / `allEntries` di
`RecurrenceMapper.xml`). Settimanali: ogni 7 giorni da `start_date`; mensili: `start_date` + n mesi, con il giorno
ridotto alla lunghezza del mese (31/01 → 28/02 → 31/03 → 30/04). Non esiste una tabella di eccezioni: le modifiche
"da qui in poi" chiudono la serie e ne creano una nuova (vedi [flows.md](flows.md#ricorrenze)).

### `transfer_recurrence`
Serie ricorrente di trasferimenti: stessi campi di un trasferimento (`from_account_id`, `to_account_id` diversi,
importo > 0, descrizione, autori) più `frequency`, `start_date` e `end_date` opzionale, con le stesse regole di
`recurrence`. È una **tabella separata** apposta: statistiche di spesa e cashflow leggono solo `recurrence`, quindi un
trasferimento ricorrente non può mai finire tra le spese. Le date delle occorrenze vengono dal frammento comune
`series` di `RecurrenceMapper.xml`; i frammenti `occurrences` / `allTransfers` di `TransferRecurrenceMapper.xml`
uniscono trasferimenti reali e occorrenze per l'elenco dei trasferimenti, i saldi, le statistiche per account e gli
obiettivi.

### `audit_log`
Storico delle modifiche di una board (BE-17), una riga per elemento creato, modificato o eliminato.

| Colonna | Note |
|---|---|
| `user_id` | chi ha fatto la modifica |
| `created_at` | istante della modifica (`clock_timestamp()`) |
| `entity_type` | `BOARD`, `MEMBER`, `ACCOUNT`, `CATEGORY`, `TAG`, `ENTRY`, `TRANSFER`, `RECURRENCE`, `TRANSFER_RECURRENCE`, `GOAL` |
| `entity_id` | id dell'elemento (per `MEMBER` l'id dell'utente) |
| `action` | `CREATE`, `UPDATE`, `DELETE` |
| `data` | `JSONB`: l'elemento come lo restituiscono le API, **dopo** la modifica (o **prima** dell'eliminazione) |

Le righe si scrivono nella stessa transazione della modifica (`AuditService.log`) e spariscono solo con la board.
Le operazioni in blocco registrano una riga per entry; la modifica "da qui in poi" di una ricorrenza registra
l'`UPDATE` della serie chiusa e il `CREATE` della nuova.

## Vincoli di cancellazione

| Elemento | Regola | Implementazione |
|---|---|---|
| Board | logica, poi definitiva dopo 30 giorni | `deleted_at` + `BoardPurgeService` |
| Account con movimenti (entry, trasferimenti o ricorrenze) | non cancellabile (409) | controllo nel service + FK `entry.account_id`, `transfer.*_account_id`, `recurrence.account_id`, `transfer_recurrence.*_account_id` |
| Categoria con entry o ricorrenze | non cancellabile (409): vanno prima spostate o cancellate | controllo nel service + FK |
| Tag | cancellabile, sparisce dalle entry | `ON DELETE CASCADE` su `entry_tag` |
| Obiettivo | cancellabile; sparisce con la sua categoria | `ON DELETE CASCADE` su `goal.category_id` e `goal_share` |
| Membro | rimovibile (non l'owner); account ed entry restano | `board_member` |

## Convenzioni

- **Importi**: `BigDecimal` in Java, `NUMERIC(19,6)` nel DB: fino a 13 cifre intere e **6 decimali** (validazione
  `@Digits`), in vista della parte finanziaria. Il frontend mostra e inserisce 2 decimali.
- **Segno**: le entry hanno importo positivo; entrata/uscita si legge da `category.type`.
- **Unicità**: indici univoci su `lower(name)`; una violazione (SQLSTATE 23505) diventa **409** tramite
  `UniqueViolationMapper`.
- **Righe DB**: classi Lombok `@Data` (mappate da MyBatis); richieste e risposte API sono `record` o le stesse classi.

## Evoluzioni previste

- Colore e icona (BE-21).
