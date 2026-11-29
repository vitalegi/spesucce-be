# Compila il backend alla versione indicata (dal tag vX.Y.Z), costruisce l'immagine linux/amd64 + linux/arm64 e la
# pubblica su Docker Hub come vitalegi/spesucce-be:X.Y.Z e :latest.
# Uso: .\spesucce-be\deploy\script\build-and-push-backend.ps1 -baseDir C:\a\projects\spesucce -version 0.1.0
# Requisiti: Docker con buildx e `docker login` fatto, JDK 21. Dettagli in spesucce-be/docs/release.md.
param(
    [Parameter(Mandatory = $true)][string]$baseDir,
    [Parameter(Mandatory = $true)][string]$version
)

$ErrorActionPreference = "Stop"

# Esegue un comando esterno e si ferma se fallisce (funziona anche con Windows PowerShell 5.1)
function Invoke-Checked([scriptblock]$command) {
    & $command
    if ($LASTEXITCODE -ne 0) { throw "Comando fallito (exit $LASTEXITCODE): $command" }
}

$backendDir = Join-Path $baseDir "spesucce-be"
$image = "vitalegi/spesucce-be"
$mvnw = if ($IsWindows -or $env:OS -eq "Windows_NT") { ".\mvnw.cmd" } else { "./mvnw" }

Push-Location $backendDir
try {
    # L'immagine deve corrispondere esattamente al codice del tag
    if (git status --porcelain) { throw "spesucce-be ha modifiche non committate" }
    if ((git rev-parse HEAD) -ne (git rev-parse "v$version^{commit}")) {
        throw "HEAD di spesucce-be non e' il tag v$version (git checkout v$version oppure bump-version.ps1)"
    }
    $pomVersion = & $mvnw -q -B help:evaluate "-Dexpression=project.version" "-DforceStdout"
    if ($LASTEXITCODE -ne 0) { throw "Impossibile leggere la versione dal pom" }
    if ($pomVersion.Trim() -ne $version) { throw "La versione nel pom e' $pomVersion, non $version" }

    Invoke-Checked { & $mvnw -B clean verify -DskipTests }
    Invoke-Checked { docker buildx build --platform linux/amd64,linux/arm64 `
        -f docker/Dockerfile -t "${image}:$version" -t "${image}:latest" --push . }
}
finally { Pop-Location }

Write-Host "Immagini pubblicate: ${image}:$version (+ :latest)"
