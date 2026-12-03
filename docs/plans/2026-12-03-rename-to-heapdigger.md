# Rename `hd` → `heapdigger`

## Why

`hd` collides with `/usr/bin/hd` (`hexdump -C`, package `bsdextrautils`, installed by default on recent
Ubuntu/Debian).

`heapdigger`: "heap digger", a tool that digs into heaps ("dig" follows `dig` and `sysdig`).
- Easy to say and type.
- Spelled the same everywhere (command, repo, home, environment, package, domain), with no hyphens.
- The name itself doesn't say Java ("heap" is generic), and it avoids the Java and JVM trademarks. The tagline
  carries the Java connection: "heap dump analyzer for Java applications". So do the skill description, the
  `.hprof` mentions and the plugin keywords.

It was checked on 2026-12-03: no GitHub repositories, no Homebrew formula, and free on npm, crates.io and PyPI
(`heap-digger` too).

Rejected names:
- `heaplens`: a Java heap dump analyzer with a `heaplens` CLI already exists.
- `hprof*`: hard to pronounce.
- `jvm*` / `java*`: Oracle trademarks, or possibly so.
- `oom*`: OOM is strongly tied to the Linux OOM killer and Kubernetes `OOMKilled`.
- `heap-dump-explorer`: too generic; two small Java projects already describe themselves that way.
- `heapdumpdig` / `heap-dump-dig`: say "Java" more clearly, but are long, and the hyphenated form needs two
  spellings (the Java package can't have hyphens).

## Decisions

| What | Now | After |
|---|---|---|
| Launcher | `hd` | `heapdigger` |
| Archives | `hd.tar.gz`, `hd.zip` → `hd/` | `heapdigger.tar.gz`, `heapdigger.zip` → `heapdigger/` |
| Home directory | `~/.hd` | `~/.heapdigger` |
| Environment | `HD_HOME`, `HD_JAVA_OPTS`, `HD_CLIENT_OPTS` | `HEAPDIGGER_HOME`, `HEAPDIGGER_JAVA_OPTS`, `HEAPDIGGER_CLIENT_OPTS` |
| System properties | `hd.home`, `hd.install.dir`, `hd.fixtures.dir`, `hd.xmx`, `hd.xmx.source`, `hd.fixture.entries` | `heapdigger.home`, `heapdigger.install.dir`, … (same suffixes) |
| Socket fallback | `$TMPDIR/hd-<hash>.sock` | `$TMPDIR/heapdigger-<hash>.sock` |
| Skill marker | `.hd-skill.properties` | `.heapdigger-skill.properties` |
| Index marker | `<prefix>hd-engine.properties` | `<prefix>heapdigger-engine.properties` |
| Thread names | `hd-worker`, `hd-accept`, … | `heapdigger-worker`, … |
| CI artifact | `hd-distribution` | `heapdigger-distribution` |
| Java packages | `hd.*` (`hd.cli`, `hd.engine.api`, …) | `net.romangr.heapdigger.*` (`net.romangr.heapdigger.cli`, …) |
| Gradle group | `hd` | `net.romangr.heapdigger` |
| Copyright holder | The heap-dump-cli Authors | The heapdigger Authors |
| Repository / marketplace | `romangr/heap-dump-cli`, marketplace `heap-dump-cli` | `romangr/heapdigger`, marketplace `heapdigger` (last step) |

Java packages follow the project domain `heapdigger.romangr.net`, reversed.

Unchanged:
- **Plugin and skill name `heap-dump`:** describes the task, which is what agents match on. After the rename it is
  installed as `/plugin install heap-dump@heapdigger`.
- **Historical plan `2026-11-20-heap-dump-cli.md`:** gets a one-line note pointing here; its content stays as written.

No migration and no compatibility fallbacks. Only the `continuous` prerelease exists, and nothing is installed
locally (checked: no `~/.hd`, no installed skills, no running daemon). Effects for anyone who used `continuous`:
- an old `~/.hd` is ignored;
- old indexes have the old marker and are deleted and rebuilt on the next `open` (`IndexLayout` already does this
  for indexes it does not recognise);
- a skill installed with the old marker is reported as `foreign`, and `--force` replaces it.

## Steps

### 0. Move the Java packages (mechanical, its own commit)
- In every module, move `src/{main,test}/java/hd/…` to `src/{main,test}/java/net/romangr/heapdigger/…` with
  `git mv`, which keeps history.
- Rewrite `package`/`import` statements and fully qualified names in code and strings. Use an explicit list of
  prefixes, `hd.(analysis|cli|daemon|engine|fixtures|hprof|protocol|architecture)` → `net.romangr.heapdigger.$1`,
  not a blanket `hd.`. This keeps system properties (`hd.fixtures.dir`, `hd.xmx`, …) for step 2, where they become
  `heapdigger.*`. `hd.fixtures.dir` starts with a package-like prefix: match it separately first.
- Class names in strings that this step must cover:
  - `mainClass` in `cli`/`fixtures` build files;
  - the daemon launch class in `DaemonClient` (`hd.daemon.DaemonMain`);
  - `LeaksScenario`'s `loadClass("hd.fixtures.model.PluginComponent")`;
  - test expectations in `AnalysisTest`, `EngineContract`, `TriageTest`, and `CliEndToEndTest`, including the
    `startsWith("hd.fixtures.")` checks.
- Rename and rewrite the ServiceLoader files:
  - `META-INF/services/hd.engine.api.HeapEngine`;
  - `META-INF/services/hd.analysis.detect.Detector`.
- `ArchitectureTest`: `importPackages("net.romangr.heapdigger")` and every package pattern in the rules. Verify again
  that a planted violation still fails, since wrong patterns would make the rules pass vacuously.
- Resource path `hd/skill/SKILL.md` → `net/romangr/heapdigger/skill/SKILL.md` (in `processResources` and
  `SkillInstaller.RESOURCE`).
- Fixtures: the fixture class names are inside the dumps. Regenerate the dumps (the `generateFixtures` cache key
  changes with the sources) and update expectations that name the classes:
  - `hd.fixtures.model.LeakyValue` → `net.romangr.heapdigger.fixtures.model.LeakyValue`;
  - the e2e filter `'^hd\.'`;
  - TCK class lookups.
- Gradle `group = "net.romangr.heapdigger"`. Check jar manifest and `mainClass` references in `cli` and `daemon`
  (`DaemonClient` starts the daemon by class name).
- Gate: `./gradlew clean build` is green before step 1 starts. `clean` makes sure no stale classes or dumps hide a
  missed reference.

### 1. One source for the command name
Today `"hd "` is a literal in about 35 places (detectors, `Commands`, `Output`, `DaemonClient`, `Main`, `SkillCmd`).
- Add `net.romangr.heapdigger.protocol.Product` holding `NAME = "heapdigger"`, the environment variable names, the home directory name and
  the marker names.
- `HdPaths`, `DaemonClient`, `Main` (`@Command(name = …)` and the version string), `SkillCmd`, `SkillInstaller`,
  `Output` and `Commands` use it.
- Detectors must not depend on `protocol` (ArchUnit rule). They emit `next` commands without a program name, like
  `"path-to-roots {session} 0x…"`. The daemon adds `Product.NAME` when it substitutes `{session}`, which also
  removes the duplicated prefix.
- `IndexLayout` (engine-mat) also must not depend on `protocol`. It keeps its own constant
  `"heapdigger-engine.properties"`, plus a test that it matches `Product`.

### 2. Rename the remaining identifiers
- **`cli/build.gradle.kts`:** `applicationName`, `optsEnvironmentVar`, `distributionBaseName`, the
  `heapdigger.install.dir` test property, the install path `install/heapdigger`, and the archive top-folder rewrite
  (`^hd-[^/]+/` → `heapdigger/`).
- **System properties:** `heapdigger.fixtures.dir`, `heapdigger.xmx`, `heapdigger.xmx.source`, `heapdigger.fixture.entries`.
- **Daemon:** thread names, log line, comments mentioning `~/.hd`.
- **Gitignore:** marker patterns.
- **CI:** artifact name, and release asset names (`heapdigger.zip`, `heapdigger.tar.gz`).

### 3. Documentation and skill
- **`SKILL.md`:** every command (≈29 mentions), `~/.heapdigger`, `HEAPDIGGER_JAVA_OPTS`.
- **`README.md`:** title "heapdigger — heap dump analyzer for Java applications", install commands, config section and environment variables. Repository URLs are left for
  step 6.
- **`plugin.json` / `marketplace.json`:** descriptions mention `heapdigger`; author → "The heapdigger Authors".
- **`NOTICE`, `THIRD-PARTY-NOTICES.md`:** project name.
- **`docs/plans/2026-11-20-heap-dump-cli.md`:** add the one-line note.

### 4. Tests
- Update the end-to-end assertions: launcher path, `HEAPDIGGER_HOME`, expected `next` and hint strings, and the
  `--version` pattern.
- Add a check that the installed launcher is `bin/heapdigger` and that no `bin/hd` exists.
- Add a test that every `next` command and hint begins with `heapdigger `.

### 5. Verify and commit (repository not renamed yet)
- `./gradlew build :cli:installDist`: all tests pass.
- Leftover sweep: `git grep -nwE 'hd|HD_[A-Z_]+|\.hd'`, excluding the historical plan. Nothing should remain except
  deliberate mentions, such as this plan's explanation of the clash.
- Manual smoke test from `cli/build/install/heapdigger`:
  - `heapdigger --version`;
  - `open --wait`, `detect`, then copy a `next` command and run it;
  - `skill install --project` into a temp directory, and check the installed `SKILL.md`;
  - `daemon stop`.
- Commit "Rename hd to heapdigger" and push.
- CI: wait for green, and check that the `continuous` release now has `heapdigger.tar.gz`, `heapdigger.zip` and
  `SHA256SUMS`.

### 6. Rename the repository (last)
- `gh repo rename heapdigger` (GitHub redirects the old URLs, git remotes and release links).
- `git remote set-url origin git@github.com:romangr/heapdigger.git`.
- Update references to the repository name:
  - README badge, release and marketplace URLs (`/plugin marketplace add romangr/heapdigger`);
  - `marketplace.json` `"name": "heapdigger"` and `/plugin install heap-dump@heapdigger`;
  - `settings.gradle.kts` `rootProject.name`;
  - the comment in `IndexLayout`;
  - the POM description in `scripts/install-mat.sh`. This changes no pinned hash: only the MAT archive is pinned.
- Rename the local directory to `~/Repositories/heapdigger`. This is optional and moves this Claude Code project's
  memory folder, so it is done last, after confirming with the user.
- Verify:
  - `claude plugin validate .`;
  - commit and push "Update references to the renamed repository";
  - CI is green;
  - downloading `https://github.com/romangr/heapdigger/releases/download/continuous/heapdigger.tar.gz` passes the
    checksum, and `heapdigger --version` works;
  - the old `romangr/heap-dump-cli` URL redirects.

## Risks

- **Missed literals:** the step 5 sweep and the `next`-prefix test catch them.
- **Socket and home paths in tests:** the end-to-end test uses a temporary home, so a renamed environment variable
  that is not applied everywhere fails loudly rather than silently using `~/.heapdigger`.
- **The marketplace name changes, and the redirect does not cover it.** Anyone who added `heap-dump-cli` as a
  marketplace has to add it again. Only the author could have done so so far.
