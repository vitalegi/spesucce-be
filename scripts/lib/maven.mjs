// Lettura e modifica del pom.xml (versioni nelle proprieta') e dell'output di dependency:list.

const DEFAULT_PLUGIN_GROUP = 'org.apache.maven.plugins'

function propertiesBlock(pom) {
  const match = /<properties>([\s\S]*?)<\/properties>/.exec(pom)
  if (!match) throw new Error('Nessun blocco <properties> nel pom')
  return match
}

/** Proprieta' del primo blocco <properties> (quello del progetto, non dei profili). */
export function readProperties(pom) {
  const props = {}
  for (const [, name, value] of propertiesBlock(pom)[1].matchAll(/<([\w.\-]+)>([^<]*)<\/\1>/g)) {
    props[name] = value.trim()
  }
  return props
}

const tag = (block, name) => new RegExp(`<${name}>([^<]*)</${name}>`).exec(block)?.[1]?.trim()

/**
 * Proprieta' di versione usate nel pom, ciascuna con il primo artefatto (dipendenza o plugin) che la usa:
 * e' quello su cui si cercano le versioni nuove. I segnaposto ${...} di groupId e artifactId vengono risolti.
 */
export function managedVersions(pom) {
  const props = readProperties(pom)
  const resolve = (value) =>
    value?.replace(/\$\{([^}]+)\}/g, (_, name) => props[name] ?? `\${${name}}`)
  const seen = new Map()
  const blocks = [...pom.matchAll(/<(dependency|plugin)>([\s\S]*?)<\/\1>/g)].sort(
    (a, b) => a.index - b.index,
  )
  for (const [, kind, whole] of blocks) {
    // solo i tag del blocco stesso: groupId/artifactId dentro configuration ed executions sono di altri artefatti
    const block = whole.replace(
      /<(configuration|dependencies|executions|exclusions)>[\s\S]*?<\/\1>/g,
      '',
    )
    const property = /^\$\{([^}]+)\}$/.exec(tag(block, 'version') ?? '')?.[1]
    if (!property || seen.has(property) || props[property] === undefined) continue
    seen.set(property, {
      property,
      groupId:
        resolve(tag(block, 'groupId')) ?? (kind === 'plugin' ? DEFAULT_PLUGIN_GROUP : undefined),
      artifactId: resolve(tag(block, 'artifactId')),
      version: props[property],
    })
  }
  return [...seen.values()]
}

/** Cambia il valore di una proprieta' del progetto lasciando invariato il resto del pom. */
export function setProperty(pom, name, value) {
  const block = propertiesBlock(pom)
  const pattern = new RegExp(
    `(<${name.replace(/\./g, '\\.')}>)[^<]*(</${name.replace(/\./g, '\\.')}>)`,
  )
  if (!pattern.test(block[1])) throw new Error(`Proprieta' ${name} non trovata nel pom`)
  const start = block.index + block[0].indexOf(block[1])
  const updated = block[1].replace(pattern, `$1${value}$2`)
  return pom.slice(0, start) + updated + pom.slice(start + block[1].length)
}

/**
 * Artefatti di `mvn dependency:list` che finiscono nell'applicazione (scope compile e runtime), senza duplicati.
 * Formato di riga: groupId:artifactId:tipo[:classifier]:versione:scope [-- module ...].
 */
export function parseDependencyList(text) {
  const result = new Map()
  for (const line of text.split(/\r?\n/)) {
    const coords = line.trim().split(/\s/)[0] ?? ''
    const parts = coords.split(':')
    if (parts.length < 5 || parts.length > 6) continue
    const scope = parts.at(-1)
    if (scope !== 'compile' && scope !== 'runtime') continue
    const name = `${parts[0]}:${parts[1]}`
    result.set(`${name}@${parts.at(-2)}`, { name, version: parts.at(-2) })
  }
  return [...result.values()]
}
