#!/usr/bin/env node
// Aggiornamento delle dipendenze Maven di spesucce-be. Uso: node scripts/bump-deps.mjs [--apply] [--skip-tests]
// [--report <file.md>]. Dettagli in docs/dependencies.md.
import { spawnSync } from 'node:child_process'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { managedVersions, parseDependencyList, setProperty } from './lib/maven.mjs'
import { pickUpdates } from './lib/versions.mjs'
import { newVulnerabilities, scanOsv } from './lib/vulnerabilities.mjs'

const ROOT = new URL('..', import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1')
const POM = join(ROOT, 'pom.xml')
const WORK = join(ROOT, 'target', 'bump-deps')
const CENTRAL = 'https://repo.maven.apache.org/maven2'
const MVNW = process.platform === 'win32' ? 'mvnw.cmd' : './mvnw'

const args = process.argv.slice(2)
if (args.includes('--help')) {
  console.log(`Uso: node scripts/bump-deps.mjs [--apply] [--skip-tests] [--report <file.md>]
  senza opzioni  elenca aggiornamenti patch/minor e major disponibili (nessuna modifica)
  --apply        applica patch/minor se la build passa e non introducono vulnerabilita' HIGH/CRITICAL
  --skip-tests   verifica con "mvnw verify -DskipTests" (piu' veloce, meno sicuro)
  --report FILE  scrive il riepilogo in Markdown (utile per commit e issue)`)
  process.exit(0)
}
const apply = args.includes('--apply')
const skipTests = args.includes('--skip-tests')
const reportFile = args.includes('--report') ? args[args.indexOf('--report') + 1] : null

async function availableVersions({ groupId, artifactId }) {
  const url = `${CENTRAL}/${groupId.replace(/\./g, '/')}/${artifactId}/maven-metadata.xml`
  const response = await fetch(url)
  if (!response.ok) throw new Error(`${url}: HTTP ${response.status}`)
  return [...(await response.text()).matchAll(/<version>([^<]+)<\/version>/g)].map((m) => m[1])
}

function mvn(mvnArgs, log) {
  const result = spawnSync(MVNW, ['-B', ...mvnArgs], {
    cwd: ROOT,
    encoding: 'utf8',
    shell: process.platform === 'win32',
    maxBuffer: 256 * 1024 * 1024,
  })
  writeFileSync(join(WORK, log), `${result.stdout ?? ''}\n${result.stderr ?? ''}`)
  return result.status === 0
}

let step = 0
async function vulnerabilities() {
  const file = join(WORK, 'dependencies.txt')
  if (
    !mvn(
      ['-q', 'dependency:list', `-DoutputFile=${file}`, '-DappendOutput=false'],
      `deps-${step}.log`,
    )
  ) {
    throw new Error(`dependency:list fallito: vedi target/bump-deps/deps-${step}.log`)
  }
  return scanOsv(parseDependencyList(readFileSync(file, 'utf8')), 'Maven')
}

/** Applica gli aggiornamenti al pom originale e verifica build e vulnerabilita'; il pom resta modificato. */
async function check(originalPom, updates, baseline) {
  step += 1
  writeFileSync(
    POM,
    updates.reduce((pom, u) => setProperty(pom, u.property, u.update), originalPom),
  )
  const label = updates.map((u) => `${u.property}=${u.update}`).join(', ')
  console.log(`\n[${step}] verifica: ${label}`)
  const goals = skipTests ? ['verify', '-DskipTests'] : ['verify']
  if (!mvn(goals, `build-${step}.log`)) {
    return {
      ok: false,
      reason: `build fallita (target/bump-deps/build-${step}.log)`,
    }
  }
  const introduced = newVulnerabilities(baseline, await vulnerabilities())
  if (introduced.length > 0)
    return {
      ok: false,
      reason: `nuove vulnerabilita': ${introduced.join(', ')}`,
    }
  return { ok: true }
}

const row = (cells) => `| ${cells.join(' | ')} |`

async function main() {
  mkdirSync(WORK, { recursive: true })
  const originalPom = readFileSync(POM, 'utf8')
  const entries = []
  for (const entry of managedVersions(originalPom)) {
    entries.push({
      ...entry,
      ...pickUpdates(entry.version, await availableVersions(entry)),
    })
  }
  const candidates = entries.filter((e) => e.update)
  const majors = entries.filter((e) => e.major)

  console.log('Dipendenze gestite nel pom:')
  for (const e of entries) {
    console.log(
      `  ${e.property.padEnd(28)} ${e.version.padEnd(12)} patch/minor: ${e.update ?? '-'}  major: ${e.major ?? '-'}`,
    )
  }

  const applied = []
  const rejected = []
  let before = null
  if (apply && candidates.length > 0) {
    before = await vulnerabilities()
    const all = await check(originalPom, candidates, before)
    if (all.ok) {
      applied.push(...candidates)
    } else {
      console.log(`  -> scartati insieme (${all.reason}): provo uno per volta`)
      for (const candidate of candidates) {
        const result = await check(originalPom, [...applied, candidate], before)
        if (result.ok) applied.push(candidate)
        else rejected.push({ ...candidate, reason: result.reason })
      }
    }
    // il pom finale contiene solo gli aggiornamenti accettati
    writeFileSync(
      POM,
      applied.reduce((pom, u) => setProperty(pom, u.property, u.update), originalPom),
    )
  }

  const lines = [
    `# Aggiornamento dipendenze spesucce-be (${new Date().toISOString().slice(0, 10)})`,
    '',
  ]
  if (!apply)
    lines.push('Solo report: nessuna modifica (usare `--apply` per applicare patch/minor).', '')
  lines.push('## Patch/minor', '')
  if (candidates.length === 0) lines.push('Nessun aggiornamento patch/minor disponibile.')
  else {
    lines.push(
      row(["Proprieta'", 'Artefatto', 'Da', 'A', 'Esito']),
      row(['---', '---', '---', '---', '---']),
    )
    for (const c of candidates) {
      const outcome = !apply
        ? 'da applicare'
        : applied.includes(c)
          ? 'applicato'
          : `scartato: ${rejected.find((r) => r.property === c.property)?.reason}`
      lines.push(row([c.property, `${c.groupId}:${c.artifactId}`, c.version, c.update, outcome]))
    }
  }
  lines.push('', '## Major disponibili (da confermare, non applicati)', '')
  if (majors.length === 0) lines.push('Nessuna.')
  else {
    lines.push(
      row(["Proprieta'", 'Artefatto', 'Attuale', 'Major']),
      row(['---', '---', '---', '---']),
    )
    for (const m of majors)
      lines.push(row([m.property, `${m.groupId}:${m.artifactId}`, m.version, m.major]))
  }
  if (before)
    lines.push('', `Vulnerabilita' HIGH/CRITICAL prima degli aggiornamenti: ${before.size}.`)
  const report = lines.join('\n') + '\n'
  console.log(`\n${report}`)
  if (reportFile) writeFileSync(reportFile, report)
}

main().catch((error) => {
  console.error(error.message ?? error)
  process.exit(1)
})
