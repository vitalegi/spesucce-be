# Controllo accessi ed errori

L'utente è identificato dal `sub` del token Cognito (o, solo nella sandbox, dall'header `X-Sandbox-User`): vedi
`CurrentUser` e `UserService`. I permessi sulle board sono verificati da `BoardAccess`.

## Regole

Il profilo (`GET/PUT /users/me`, nome visualizzato) è dell'utente autenticato: ognuno vede e modifica solo il proprio.

| Azione | Owner | Member | Non membro |
|---|---|---|---|
| Vedere board, membri, anagrafiche, movimenti | ✅ | ✅ | 404 |
| Modificare / cancellare la board, abilitare/disabilitare le funzionalità | ✅ | 403 | 404 |
| Creare inviti, rimuovere membri | ✅ | 403 | 404 |
| Gestire account, categorie, tag (anche chiudere/riaprire account, archiviare/ripristinare categorie) | ✅ | 403 | 404 |
| Gestire gli obiettivi | ✅ | 403 | 404 |
| Vedere gli obiettivi e il loro stato | ✅ | ✅ | 404 |
| Scegliere il proprio account preferito e il proprio colore della board | ✅ | ✅ | 404 |
| Inserire, modificare, cancellare movimenti (su **tutti** gli account) | ✅ | ✅ | 404 |
| Operazioni in blocco sui movimenti | ✅ | ✅ | 404 |
| Inserire, modificare, cancellare trasferimenti | ✅ | ✅ | 404 |
| Gestire le ricorrenze (di entry e di trasferimenti) | ✅ | ✅ | 404 |
| Vedere saldi, statistiche e cashflow | ✅ | ✅ | 404 |
| Vedere l'audit log | ✅ | ✅ | 404 |
| Esportare entry e trasferimenti (CSV) | ✅ | ✅ | 404 |
| Importare da CSV (Spesucce) | ✅ | 403 | 404 |

Chi non è membro riceve **404** e non 403: per lui la board "non esiste", così non si rivela che l'id è valido.
Lo stesso vale per elementi di un'altra board usati in una richiesta (account, categoria, tag, entry).

## Codici di errore

| Codice | Quando |
|---|---|
| 400 | validazione fallita (campi mancanti, colore della board fuori palette, nome visualizzato oltre 100 caratteri, trasferimento (anche ricorrente) con origine = destinazione, importi ≤ 0 o con più di 6 decimali, valuta non ISO, ordinamento non ammesso, paginazione fuori range, obiettivo con quote incomplete o che non sommano a 100, categoria di entrata in un obiettivo, una sola data, ricorrenza con fine prima dell'inizio o modifica "da qui in poi" senza data, filtri dell'audit log sconosciuti, file da importare con righe non valide: risposta con `errors`) |
| 401 | utente non autenticato |
| 403 | azione riservata all'owner |
| 404 | board / elemento inesistente o non accessibile; token d'invito sconosciuto; endpoint di una funzionalità disabilitata sulla board (obiettivi) |
| 409 | account chiuso o categoria archiviata in un'operazione nuova o come preferito; chiusura di un account con ricorrenze (anche di trasferimenti) attive dopo la data; nome duplicato; cancellazione di account o categoria con movimenti o ricorrenze; rimozione dell'owner; obiettivo di default doppio o intervallo sovrapposto nello stesso ambito; disabilitazione degli obiettivi con obiettivi esistenti senza `confirmDataLoss` (con il conteggio) |
| 410 | invito scaduto o già usato |


## Verifica del nome dell'host (chiamate in uscita)

Il log "Default SSL endpoint verification has been disabled" viene da Quarkus (`NettyProcessor` imposta `io.netty.handler.ssl.defaultEndpointVerificationAlgorithm=NONE`, solo il default di Netty). Il client OIDC che scarica le chiavi pubbliche controlla comunque l'host (TLS registry di Quarkus, algoritmo `HTTPS`): `OidcHostnameVerificationTest` verifica che un certificato fidato ma valido per un altro nome venga rifiutato. Il messaggio si puo' ignorare; la proprieta' non va impostata a mano.
