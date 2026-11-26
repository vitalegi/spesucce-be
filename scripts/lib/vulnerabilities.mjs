// Vulnerabilita' HIGH/CRITICAL da OSV.dev e confronto prima/dopo un aggiornamento.

const OSV = 'https://api.osv.dev/v1'
const SEVERE = new Set(['HIGH', 'CRITICAL'])

/** Chiavi "pacchetto advisory" delle sole vulnerabilita' HIGH o CRITICAL (severita' GitHub/OSV). */
export function highOrCritical(findings) {
  const keys = new Set()
  for (const { pkg, vuln } of findings) {
    const severity = String(vuln.database_specific?.severity ?? '').toUpperCase()
    if (SEVERE.has(severity)) keys.add(`${pkg} ${vuln.id}`)
  }
  return keys
}

/** Vulnerabilita' presenti dopo l'aggiornamento e non prima (quelle introdotte dall'aggiornamento). */
export function newVulnerabilities(before, after) {
  return [...after].filter((key) => !before.has(key)).sort()
}

async function postJson(url, body) {
  const response = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  if (!response.ok) throw new Error(`OSV ${url}: HTTP ${response.status}`)
  return response.json()
}

/**
 * Interroga OSV per i pacchetti indicati ({name, version}) e restituisce le chiavi HIGH/CRITICAL.
 * querybatch restituisce solo gli id: i dettagli (severita') si leggono una volta per advisory.
 */
export async function scanOsv(packages, ecosystem) {
  const findings = []
  const details = new Map()
  for (let i = 0; i < packages.length; i += 500) {
    const chunk = packages.slice(i, i + 500)
    const { results } = await postJson(`${OSV}/querybatch`, {
      queries: chunk.map((p) => ({
        package: { ecosystem, name: p.name },
        version: p.version,
      })),
    })
    for (const [index, result] of (results ?? []).entries()) {
      for (const { id } of result.vulns ?? []) {
        if (!details.has(id)) {
          const response = await fetch(`${OSV}/vulns/${encodeURIComponent(id)}`)
          if (!response.ok) throw new Error(`OSV vulns/${id}: HTTP ${response.status}`)
          details.set(id, await response.json())
        }
        findings.push({ pkg: chunk[index].name, vuln: details.get(id) })
      }
    }
  }
  return highOrCritical(findings)
}
