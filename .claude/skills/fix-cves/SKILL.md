---
name: fix-cves
description: Fixes or accepts known vulnerabilities (CVEs) in the Gradle and npm dependencies of Flashcards in Space, and cleans up earlier workarounds. Use when the user pastes a CVE list or IDEA's Vulnerable Dependencies report, or when they ask to check, fix, accept or review vulnerable dependencies, version overrides or CVE comments. Also use it when bumping Spring Boot, as overrides may become outdated. Not for security bugs in the app's own code.
---

# Fix CVEs in dependencies

For every CVE, end with one of three results: updated, removed, or accepted with a reason. A score alone decides nothing: a 9.1 can be a documentation fix in a test library, and a 5.3 can be open to anyone on the login endpoint.

## Rules

- **Accepting a risk is the user's decision**, and so is replacing a library. Recommend one, say why, and wait for a yes.
- **Prove "not affected".** Read the advisory and check the code, the library's too if needed. When you can't tell, say so.
- **Commit only when asked.**

## Where things are

- `build.gradle.kts`: version overrides, exclusions and accepted CVEs, each with a comment that has the CVE number. Find them with `grep -n CVE build.gradle.kts`.
- `frontend/package.json`: `xlsx` comes from the SheetJS CDN, so `npm audit` doesn't see its CVEs. Look for a newer version at https://cdn.sheetjs.com.

## 1. Collect

The best source is IDEA's Vulnerable Dependencies report, which only the user can open: ask them to paste it. Its data comes from Mend.io, which often lists more CVEs than the free databases and scores them differently. Add what you can find yourself:

- `npm audit` in `frontend/`
- `mcp__idea__lint_files` on `build.gradle.kts` and `frontend/package.json`: IDEA's warnings, but one per declared line, so many transitive ones are missing

Group the CVEs by what brings the library in, as one bump often fixes many:

```bash
./gradlew -q dependencyInsight --dependency <artifact> --configuration <runtimeClasspath|testRuntimeClasspath|integrationTestRuntimeClasspath>
(cd frontend && npm ls <package>)
```

## 2. Understand each CVE

```bash
curl -s https://api.osv.dev/v1/vulns/<CVE or GHSA id>
curl -s "https://services.nvd.nist.gov/rest/json/cves/2.0?cveId=<CVE id>"   # if OSV doesn't have it
curl -s https://repo1.maven.org/maven2/<group/as/path>/<artifact>/maven-metadata.xml   # released versions
```

Find out the fixed version, whether the library ships to production or is only used in tests or the build, and whether the app uses the vulnerable part.

## 3. Choose the fix

Take the first that works:

1. **Bump what we declare**: Spring Boot, a direct dependency, or `npm audit fix` for transitive npm packages. For a Boot minor version, ask first, and look for newly deprecated properties afterwards.
2. **Override the version** when Boot manages the library but hasn't caught up: `extra["<name>.version"]`, with the property name from the `spring-boot-dependencies` POM. Stay on the same minor version if it has the fix. For a library Boot doesn't manage, use the `dependencyManagement` block.
3. **Exclude it** if nothing uses it. Search the code and the tests first.
4. **Replace the library** that brings it in, if we use little of it. The Brevo SDK went this way: one REST call replaced it.
5. **Accept it** when there is no fix and the app isn't affected. Put a comment with the reason next to the dependency. Don't use `@Suppress`: the user wants only a comment.

Put a short comment with the CVE number next to every override, exclusion and accepted dependency. It is how the next cleanup finds them.

## 4. Clean up old workarounds

Do this every time, as a forgotten override holds a library back and becomes a vulnerability itself:

- **Overrides:** compare each with what the current Boot version brings. If Boot has the same version or a newer one, remove the override.
  ```bash
  curl -s https://repo1.maven.org/maven2/org/springframework/boot/spring-boot-dependencies/<version>/spring-boot-dependencies-<version>.pom | grep -E "<(<name>)\.version>"
  ```
- **Accepted CVEs:** look for a fixed version as in step 2. If there is one, update the library and remove the comment.
- **Exclusions:** keep them only while the library still comes in and still has no fix.

## 5. Verify

1. Check the versions that are really resolved, in every configuration, with `./gradlew -q dependencies --configuration <name>`.
2. Run `./gradlew build` and, after npm changes, `./gradlew npmRunLint npmRunTypeCheck` and `npm audit` in `frontend/`.
3. After a change to a runtime library, check the running app with the skill `test-in-browser`: restart it, look for errors at startup, and use the feature that depends on the library.

## 6. Report

A table with one row per CVE: library, what was done, and the versions before and after. Then, briefly:
- which CVEs really mattered for this app, and why
- what stays open or accepted, with the reason
- what was not checked, and that the user should reload Gradle and refresh the report in IDEA
