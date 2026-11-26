# Aggiornamento delle dipendenze

Script: `scripts/bump-deps.mjs` (Node 22+, nessuna libreria esterna). Le versioni del backend stanno tutte nelle
proprietà del `pom.xml` (`quarkus.platform.version`, `lombok.version`, …): lo script lavora solo su quelle.

```bash
node scripts/bump-deps.mjs                      # report: nessuna modifica
node scripts/bump-deps.mjs --apply              # applica patch/minor verificati
node scripts/bump-deps.mjs --apply --report target/bump-deps/report.md
node scripts/bump-deps.mjs --apply --skip-tests # verifica senza test (piu' veloce, meno sicuro)
```

## Come decide

1. Per ogni proprietà di versione usata nel pom trova il primo artefatto che la usa (risolvendo i segnaposto di
   `groupId`/`artifactId`) e legge le versioni da `maven-metadata.xml` su Maven Central.
2. Considera solo versioni **stabili**: niente alpha, beta, RC/CR, milestone, snapshot, preview.
3. **Patch/minor** = versione più recente nella stessa major (per le librerie `0.x`: nella stessa `0.minor`).
   **Major** = versione più recente di una major successiva: solo riportata, mai applicata.
4. Con `--apply`:
   - legge le dipendenze dell'applicazione (`mvnw dependency:list`, scope compile e runtime) e le vulnerabilità
     **HIGH/CRITICAL** su [OSV.dev](https://osv.dev) prima degli aggiornamenti;
   - applica tutti i patch/minor e verifica come la CI (`mvnw -B verify`, test compresi: serve Docker) e di nuovo
     le vulnerabilità: un aggiornamento è accettato se la build passa e **non introduce** vulnerabilità
     HIGH/CRITICAL nuove;
   - se l'insieme fallisce, riprova gli aggiornamenti **uno per volta** (ciascuno sopra quelli già accettati);
   - lascia nel pom solo gli aggiornamenti accettati.
5. Stampa (e con `--report` salva) un riepilogo Markdown: applicati, scartati con il motivo, major disponibili.

Log di build e `dependency:list` in `target/bump-deps/`. Lo script non fa commit né push e non apre issue: lo fa
chi lo usa (vedi l'attività pianificata in [CONTEXT.md](CONTEXT.md)). Il Maven wrapper
(`.mvn/wrapper/maven-wrapper.properties`) si aggiorna a parte.

## Test

La logica pura (versioni, pom, `dependency:list`, confronto delle vulnerabilità) è in `scripts/lib/` con i test in
`scripts/__tests__/`, eseguiti anche dalla CI:

```bash
node --test scripts/__tests__/*.test.mjs
```

`scripts/lib/versions.mjs` è identico nel frontend: una modifica va fatta in entrambi i repository.
