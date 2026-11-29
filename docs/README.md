# Documentazione spesucce-be

| Documento | Contenuto |
|---|---|
| [CONTEXT.md](CONTEXT.md) | Contesto complessivo del progetto (entrambi i repository): decisioni, stato, convenzioni, indicazioni per le sessioni |
| [data-model.md](data-model.md) | Modello dati: tabelle, relazioni, vincoli, convenzioni |
| [flows.md](flows.md) | Flussi attesi: autenticazione, board, inviti, anagrafiche, movimenti |
| [access-control.md](access-control.md) | Chi può fare cosa, codici di errore |
| [dependencies.md](dependencies.md) | Aggiornamento delle dipendenze: script `scripts/bump-deps.mjs`, criteri e verifiche |
| [release.md](release.md) | Rilascio: bump della versione (BE e FE insieme), tag, release e immagini Docker |

Regola: ogni funzionalità nuova o modificata aggiorna questi documenti nello stesso commit.
