import { describe, it } from 'node:test'
import assert from 'node:assert/strict'
import { managedVersions, parseDependencyList, setProperty } from '../lib/maven.mjs'
import { highOrCritical, newVulnerabilities } from '../lib/vulnerabilities.mjs'

const POM = `<project>
    <properties>
        <compiler-plugin.version>3.15.0</compiler-plugin.version>
        <quarkus.platform.artifact-id>quarkus-bom</quarkus.platform.artifact-id>
        <quarkus.platform.group-id>io.quarkus.platform</quarkus.platform.group-id>
        <quarkus.platform.version>3.40.1</quarkus.platform.version>
        <lombok.version>1.18.48</lombok.version>
        <unused.version>9.9.9</unused.version>
    </properties>
    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>\${quarkus.platform.group-id}</groupId>
                <artifactId>\${quarkus.platform.artifact-id}</artifactId>
                <version>\${quarkus.platform.version}</version>
            </dependency>
            <dependency>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok</artifactId>
                <version>\${lombok.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>
    <build>
        <plugins>
            <plugin>
                <groupId>\${quarkus.platform.group-id}</groupId>
                <artifactId>quarkus-maven-plugin</artifactId>
                <version>\${quarkus.platform.version}</version>
            </plugin>
            <plugin>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>\${compiler-plugin.version}</version>
                <configuration>
                    <annotationProcessorPaths>
                        <path>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                            <version>\${lombok.version}</version>
                        </path>
                    </annotationProcessorPaths>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>`

describe('maven', () => {
  describe('given a pom with versions in properties', () => {
    it('then each version property is mapped to the first artifact using it, with placeholders resolved', () => {
      assert.deepEqual(managedVersions(POM), [
        {
          property: 'quarkus.platform.version',
          groupId: 'io.quarkus.platform',
          artifactId: 'quarkus-bom',
          version: '3.40.1',
        },
        {
          property: 'lombok.version',
          groupId: 'org.projectlombok',
          artifactId: 'lombok',
          version: '1.18.48',
        },
        {
          property: 'compiler-plugin.version',
          groupId: 'org.apache.maven.plugins',
          artifactId: 'maven-compiler-plugin',
          version: '3.15.0',
        },
      ])
    })
  })

  describe('given a property to bump', () => {
    it('then only that property changes and the rest of the pom is untouched', () => {
      const updated = setProperty(POM, 'lombok.version', '1.18.50')

      assert.match(updated, /<lombok\.version>1\.18\.50<\/lombok\.version>/)
      assert.equal(updated.replace('1.18.50', '1.18.48'), POM)
    })

    it('then an unknown property is an error', () => {
      assert.throws(() => setProperty(POM, 'missing.version', '1'), /missing\.version/)
    })
  })

  describe('given the output of dependency:list', () => {
    it('then compile and runtime artifacts are read, test and provided ones are skipped', () => {
      const text = `
The following files have been resolved:
   io.quarkus:quarkus-core:jar:3.40.1:compile -- module io.quarkus.core
   org.postgresql:postgresql:jar:42.7.8:runtime -- module org.postgresql.jdbc
   org.projectlombok:lombok:jar:1.18.48:provided
   org.assertj:assertj-core:jar:3.27.7:test
   io.netty:netty-codec-http:jar:linux-x86_64:4.2.7.Final:compile
`

      assert.deepEqual(parseDependencyList(text), [
        { name: 'io.quarkus:quarkus-core', version: '3.40.1' },
        { name: 'org.postgresql:postgresql', version: '42.7.8' },
        { name: 'io.netty:netty-codec-http', version: '4.2.7.Final' },
      ])
    })
  })
})

describe('vulnerabilities', () => {
  describe('given OSV advisories of different severity', () => {
    it('then only HIGH and CRITICAL ones are kept, keyed by package and advisory', () => {
      const found = highOrCritical([
        {
          pkg: 'a:b',
          vuln: { id: 'GHSA-1', database_specific: { severity: 'CRITICAL' } },
        },
        {
          pkg: 'a:b',
          vuln: { id: 'GHSA-2', database_specific: { severity: 'MODERATE' } },
        },
        {
          pkg: 'c:d',
          vuln: { id: 'GHSA-3', database_specific: { severity: 'high' } },
        },
        { pkg: 'c:d', vuln: { id: 'OSV-4' } },
      ])

      assert.deepEqual([...found].sort(), ['a:b GHSA-1', 'c:d GHSA-3'])
    })
  })

  describe('given the advisories before and after an update', () => {
    it('then only those introduced by the update are new', () => {
      const before = new Set(['a:b GHSA-1', 'c:d GHSA-3'])
      const after = new Set(['a:b GHSA-1', 'e:f GHSA-9'])

      assert.deepEqual(newVulnerabilities(before, after), ['e:f GHSA-9'])
    })
  })
})
