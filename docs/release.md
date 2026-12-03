# Rilascio: versione e immagini Docker

> Processo attuale di spesucce. Lo standard comune (immagini `linux/arm64` costruite in GitHub Actions con il workflow
> condiviso, scansione Trivy, GHCR, mai `latest`) è in
> [`platform-3/docs/architecture.md`](https://github.com/vitalegi/platform-3/blob/main/docs/architecture.md#rilascio),
> così come le convenzioni degli stack Docker: spesucce ci passa con BE-25 / FE-28, poi questo documento si riduce
> alle sole specificità.

Backend e frontend hanno **la stessa versione** (`X.Y.Z`), con tag `vX.Y.Z` e release GitHub in entrambi i repository.
Le immagini si costruiscono sul PC per `linux/amd64` e `linux/arm64` (Raspberry) e si pubblicano su Docker Hub:
`vitalegi/spesucce-be` e `vitalegi/spesucce-fe`, con tag `X.Y.Z` e `latest`. Sul Raspberry si fa solo `pull`.

Gli script sono in PowerShell e si lanciano sul PC dalla cartella che contiene i due repository (es.
`C:\a\projects\spesucce`).

## Requisiti sul PC
- `git`, `gh` autenticato (`gh auth login`), JDK 21, `pnpm`
- Docker con `buildx` e l'emulazione per arm64 (Docker Desktop la include), `docker login` su Docker Hub
- Frontend: `spesucce-fe/.env.production.local` (non versionato, `*.local` è in `.gitignore`) con i valori di
  produzione: `VITE_COGNITO_DOMAIN`, `VITE_COGNITO_CLIENT_ID`, `VITE_REDIRECT_URI` (`https://<dominio>/callback`),
  `VITE_PRIMEUI_LICENSE`. In build di produzione Vite lo fa prevalere su `.env.local`, che resta con i valori di sviluppo.

## Comandi

```powershell
cd C:\a\projects\spesucce
.\spesucce-be\deploy\script\bump-version.ps1 -baseDir . -version 0.1.0
.\spesucce-be\deploy\script\build-and-push-backend.ps1 -baseDir . -version 0.1.0
.\spesucce-fe\deploy\script\build-and-push-frontend.ps1 -baseDir . -version 0.1.0
```

### `bump-version.ps1` (in spesucce-be, agisce su entrambi i repository)
1. Controlla che entrambi i repository siano su `main`, senza modifiche, allineati a `origin/main`, e che il tag
   `vX.Y.Z` non esista: altrimenti si ferma senza toccare nulla.
2. Backend: `mvnw versions:set` (solo la versione del `pom.xml`), genera `target/release/dependencies-tree.txt` e
   `dependencies-list.txt`, commit `vX.Y.Z`, tag annotato, push di `main` e del tag, release GitHub con le note generate
   e le due liste allegate.
3. Frontend: `pnpm version` (solo `package.json`), commit, tag, push e release GitHub.

### `build-and-push-backend.ps1` / `build-and-push-frontend.ps1`
1. Controllano che il repository sia esattamente sul tag `vX.Y.Z` (senza modifiche) e che la versione in
   `pom.xml` / `package.json` sia quella indicata: l'immagine corrisponde sempre al codice del tag.
2. Frontend: verifica `.env.production.local` (variabili presenti, redirect non su localhost) e che
   `VITE_SANDBOX_USER` non sia valorizzata in nessun file: il login simulato non deve finire in produzione.
3. Compilano (`mvnw clean verify -DskipTests` / `pnpm install --frozen-lockfile` + `pnpm build`) e lanciano
   `docker buildx build --platform linux/amd64,linux/arm64 -f docker/Dockerfile --push .` con i tag `X.Y.Z` e `latest`.

Ogni comando esterno che fallisce ferma lo script (anche con Windows PowerShell 5.1).

## Immagini
- `docker/Dockerfile` (contesto = radice del repository): nessuna compilazione nell'immagine, copia
  `target/quarkus-app/` su `eclipse-temurin:21-jre-alpine` (backend) o `dist/` + `docker/nginx.conf` su
  `nginx/nginx-unprivileged:1.31-alpine` (frontend). Utente non-root, `HEALTHCHECK`.
- `docker/Dockerfile.dockerignore` limita il contesto ai soli file copiati.

## Sul Raspberry
Compose di produzione con i tag delle immagini da env, `docker compose pull && docker compose up -d`,
in `/opt/stacks/spesucce`, versionato in `vitalegi/platform-3` [`stacks/spesucce`](https://github.com/vitalegi/platform-3/tree/main/stacks/spesucce) (privato; modello
del `.env` in `.env.example`). Per una nuova versione: `/opt/stacks/spesucce/release.sh X.Y.Z`.
