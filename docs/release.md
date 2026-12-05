# Rilascio: versione e immagini Docker

> Lo standard comune (immagini `linux/arm64` costruite in GitHub Actions con il workflow condiviso, scansione Trivy,
> GHCR, mai `latest`) è in
> [`platform-3/docs/architecture.md`](https://github.com/vitalegi/platform-3/blob/main/docs/architecture.md#rilascio),
> così come le convenzioni degli stack Docker. Qui solo le specificità di spesucce.

Backend e frontend hanno **la stessa versione** (`X.Y.Z`), con tag `vX.Y.Z` e release GitHub in entrambi i repository.
Le immagini le costruisce GitHub Actions (non il PC) e le pubblica su GHCR: `ghcr.io/vitalegi/spesucce-be` e
`ghcr.io/vitalegi/spesucce-fe`, solo `linux/arm64`, con tag `X.Y.Z` (mai `latest`). Sul Raspberry si fa solo `pull`.

## Comandi

Sul PC, dalla radice di `spesucce-be` (il frontend è la cartella `spesucce-fe` accanto, oppure `-FrontendDir <cartella>`):

```powershell
cd C:\a\projects\spesucce\spesucce-be
.\deploy\script\bump-version.ps1 0.1.0
.\deploy\script\bump-version.ps1 0.1.0 -DryRun   # solo controlli e bump, poi annulla: non pubblica nulla
```

Poi si aspetta che il workflow Release di **entrambi** i repository sia verde e sul Raspberry si lancia
`/opt/stacks/spesucce/release.sh 0.1.0`.

**Senza PC**: Actions → *Bump version* → Run workflow (anche dal telefono) **in spesucce-be e in spesucce-fe**, uno dopo
l'altro e con la stessa scelta, su `main`: `bump` = `patch` (predefinito), `minor` o `major` calcola la versione
dall'ultimo tag, oppure si scrive `X.Y.Z` in `version`. Ogni workflow alza la versione del proprio repository, genera
l'elenco delle dipendenze (il backend), crea commit, tag e release GitHub e avvia il suo workflow Release sul tag. Il
secondo controlla l'ultimo tag dell'altro: se non è uguale al proprio o alla nuova versione si ferma con un errore senza
modifiche (in quel caso si indica `version` a mano); il poller dell'host rilascia comunque solo una versione presente in
entrambe le immagini. La logica è nel workflow condiviso `bump-version.yml` di `platform-3-workflows`.

### `bump-version.ps1` (in spesucce-be, agisce su entrambi i repository)
Script standard di tutte le applicazioni (stessa struttura in pathfinder, mangar e auth; cambia solo il blocco
"Configurazione" in cima), descritto in [platform-3](https://github.com/vitalegi/platform-3/blob/main/docs/architecture.md#rilascio).
1. Controlla che entrambi i repository siano su `main`, senza modifiche, allineati a `origin/main`, e che il tag
   `vX.Y.Z` non esista (né in locale né su origin): altrimenti si ferma senza toccare nulla.
2. Backend: versione nel `pom.xml` (`versions:set`), genera `target/release/dependencies-tree.txt` e
   `dependencies-list.txt`, commit `vX.Y.Z`, tag annotato, push di `main` e del tag, release GitHub con le note generate
   e le due liste allegate.
3. Frontend: versione nel `package.json` (solo la riga `version`), commit, tag, push e release GitHub.

Il push del tag avvia il workflow Release di ciascun repository.

## Workflow (`.github/workflows/`)
- `release.yml`: parte con il tag `vX.Y.Z` (oppure a mano da Actions, scegliendo il tag come ref). Esegue la CI
  (`ci.yml`), poi il workflow condiviso `vitalegi/platform-3-workflows/.github/workflows/build-image.yml@main`: build
  `linux/arm64`, scansione Trivy (blocca le vulnerabilità CRITICAL con correzione disponibile), push su GHCR.
  La versione dell'immagine è quella del tag.
- `build-images-check.yml`: sulle PR che toccano `docker/` o il `pom.xml` costruisce l'immagine senza pubblicarla.
- `cleanup-images.yml`: ogni domenica tiene le ultime 5 versioni dell'immagine (piano Free: 500 MB di Packages).

## Immagine
- `docker/Dockerfile` (contesto = radice del repository), in due stage: Maven (stessa versione del wrapper in
  `.mvn/wrapper`, da aggiornare insieme) sulla piattaforma del runner, poi `eclipse-temurin:21-jre-alpine` con utente
  non-root e `HEALTHCHECK` su `/q/health/live`. I test non girano nell'immagine: sono nella CI, che la release richiede verde.
- `docker/Dockerfile.dockerignore` limita il contesto a `pom.xml` e `src/`.

## Configurazione di GitHub
- Il pacchetto `spesucce-be` (creato dal primo push) deve consentire l'accesso alle Actions del repository:
  Packages > `spesucce-be` > Package settings > *Manage Actions access* > aggiungere `spesucce-be` con ruolo *Write*.
- Il frontend ha bisogno di tre variabili del repository `spesucce-fe`, vedi la sua documentazione.

## Sul Raspberry
Compose di produzione con i tag delle immagini da env, `docker compose pull && docker compose up -d`,
in `/opt/stacks/spesucce`, versionato in `vitalegi/platform-3` [`stacks/spesucce`](https://github.com/vitalegi/platform-3/tree/main/stacks/spesucce) (privato; modello
del `.env` in `.env.example`). Per una nuova versione: `/opt/stacks/spesucce/release.sh X.Y.Z`. Serve un
`docker login ghcr.io` con un token classic `read:packages` (già presente per le altre applicazioni).
