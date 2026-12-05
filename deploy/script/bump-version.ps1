# Porta backend e frontend alla stessa versione, crea commit e tag vX.Y.Z in entrambi i repository, fa push e crea
# le release su GitHub. Da lanciare sul PC, dalla cartella che contiene spesucce-be e spesucce-fe.
# Uso: .\spesucce-be\deploy\script\bump-version.ps1 -baseDir C:\a\projects\spesucce -version 0.1.0
# Requisiti: git, gh (autenticato), pnpm, JDK 21. Dettagli in spesucce-be/docs/release.md.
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

if ($version -notmatch '^\d+\.\d+\.\d+$') {
    throw "Versione non valida: '$version' (atteso X.Y.Z)"
}
$tag = "v$version"
$backendDir = Join-Path $baseDir "spesucce-be"
$frontendDir = Join-Path $baseDir "spesucce-fe"
$mvnw = if ($IsWindows -or $env:OS -eq "Windows_NT") { ".\mvnw.cmd" } else { "./mvnw" }

# Controlli prima di toccare qualcosa: entrambi i repository su main, puliti, allineati a origin, tag non ancora usato
foreach ($dir in @($backendDir, $frontendDir)) {
    Push-Location $dir
    try {
        $branch = git rev-parse --abbrev-ref HEAD
        if ($branch -ne "main") { throw "$dir non e' su main (branch: $branch)" }
        if (git status --porcelain) { throw "$dir ha modifiche non committate" }
        git fetch --quiet --tags origin main
        if ((git rev-parse HEAD) -ne (git rev-parse origin/main)) { throw "$dir non e' allineato a origin/main" }
        if (git tag --list $tag) { throw "Il tag $tag esiste gia' in $dir" }
    }
    finally { Pop-Location }
}

Write-Host "Versione: $version"

# Backend: versione nel pom e liste delle dipendenze da allegare alla release (non committate)
Push-Location $backendDir
try {
    Invoke-Checked { & $mvnw -q -B versions:set "-DnewVersion=$version" "-DgenerateBackupPoms=false" }
    Invoke-Checked { & $mvnw -q -B dependency:tree "-DoutputFile=target/release/dependencies-tree.txt" }
    Invoke-Checked { & $mvnw -q -B dependency:list "-DoutputFile=target/release/dependencies-list.txt" "-Dsort=true" }
    Invoke-Checked { git add pom.xml }
    Invoke-Checked { git commit -m $tag }
    Invoke-Checked { git tag -a $tag -m $tag }
    Invoke-Checked { git push origin main }
    Invoke-Checked { git push origin $tag }
    Invoke-Checked { gh release create $tag --repo vitalegi/spesucce-be --title $tag --generate-notes `
        "target/release/dependencies-tree.txt" "target/release/dependencies-list.txt" }
}
finally { Pop-Location }

# Frontend: versione nel package.json
Push-Location $frontendDir
try {
    Invoke-Checked { pnpm version $version --no-git-tag-version --no-git-checks }
    Invoke-Checked { git add package.json }
    Invoke-Checked { git commit -m $tag }
    Invoke-Checked { git tag -a $tag -m $tag }
    Invoke-Checked { git push origin main }
    Invoke-Checked { git push origin $tag }
    Invoke-Checked { gh release create $tag --repo vitalegi/spesucce-fe --title $tag --generate-notes }
}
finally { Pop-Location }

Write-Host "Versione $version pubblicata: tag e release $tag in spesucce-be e spesucce-fe."
Write-Host "Le immagini le costruisce GitHub Actions (release.yml dei due repository): controllare che siano verdi, poi sul Raspberry release.sh $version"
