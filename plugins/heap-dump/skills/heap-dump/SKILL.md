---
name: heap-dump
description: Analyze Java heap dumps (.hprof / .hprof.gz) with the `heapdigger` CLI (Eclipse MAT engine) — find memory leaks, what retains memory, why objects stay alive, OutOfMemoryError causes, ThreadLocal / class loader / collection / direct buffer leaks, duplicate strings. Use when the user has a heap dump, an OutOfMemoryError, a memory leak, or high JVM memory usage to investigate.
---

# Heap dump analysis with `heapdigger`

`heapdigger` is a CLI over an analysis daemon. Every command prints one JSON envelope:

```json
{"ok": true, "engine": "mat", "data": {...}, "page": {"limit":25,"offset":0,"total":1834,"next":"heapdigger ... --offset 25"}, "hints": ["heapdigger ..."]}
{"ok": false, "error": {"code": "SESSION_NOT_READY", "message": "...", "details": {...}}}
```

- `addr` values (`0x7f3a10c8`) can be passed straight to the next command.
- `hints` are good next steps; `page.next` fetches the next page. Defaults are small (25 rows) on purpose: page only when needed.
- Sizes come as `{"bytes":…, "human":"4.0 GiB", "pct": 12.5}` (pct = share of used heap).
- Check `heapdigger` is available (`heapdigger --version`). If it is not on PATH, use the launcher path noted at the end of this file
  (added by `heapdigger skill install`); otherwise ask the user to install heapdigger (see the project README).
- On Windows, `heapdigger.bat` runs through `cmd.exe`. There, single quotes don't quote, and an unquoted `^` is
  silently removed, so `--filter '^com\.example'` loses its anchor. Use double quotes (`--filter "^com\.example"`),
  and rewrite the single-quoted arguments in `next` and `hints` commands, which use POSIX shell quoting, the same way.

## Workflow

1. **Open** (returns immediately, indexing runs in the background):
   `heapdigger open /path/dump.hprof` → note the session id (`s:3fa2c1`).
   - `INSUFFICIENT_MEMORY`: report the estimate from `error.details`. Offer `heapdigger daemon restart -Xmx<size>` if the machine has
     the RAM (check with the user for large values), or `heapdigger triage <dump>` for a quick look. Never use `--force` on your own.
   - `INSUFFICIENT_DISK`: indexes need ~1.5x the dump size; report and ask where to put them (`index.dir` in `~/.heapdigger/config.properties`).
2. **Wait** until ready: `heapdigger wait s:3fa2c1` (blocks up to `--timeout`, default 8 min). If `state` is still `indexing`, run it again — large dumps
   take a while (about 90 s per 3–4 GB). Tell the user the progress/eta while waiting.
3. **Overview**: `heapdigger info s:…` — heap size, object count, top retainers, top classes.
4. **Detect**: `heapdigger detect s:…` — findings with severity, explanation, evidence addresses and `next` commands.
   `dup-strings` is opt-in (`--only dup-strings`), it reads every string.
5. **Dig in** on the biggest findings / retainers:
   - `heapdigger dominators s:… [--root <addr>] [--group-by class]` — what retains the memory, level by level.
   - `heapdigger path-to-roots s:… <addr>` — why an object is alive (weak/soft/phantom references excluded by default).
   - `heapdigger object s:… <addr>` — fields, array elements, GC root status, dominator.
   - `heapdigger refs s:… <addr> --in|--out`, `heapdigger instances s:… <fully.qualified.Class> --sort retained`.
   - `heapdigger threads s:… [--thread <name>] [--with-locals]` — stacks, memory held by stack locals.
   - `heapdigger histogram s:… [--by class|package|loader] [--filter <regex>] [--sort shallow|count|retained]`
     (`--sort retained` visits every object: slower on big dumps).
   - `heapdigger oql s:… "SELECT * FROM java.util.HashMap m WHERE m.size > 100000"` (Eclipse MAT OQL).
6. **Summarize** for the user: the root cause chain (GC root → … → accumulation point), how much memory it holds
   (bytes and % of heap), the evidence addresses, and a concrete fix suggestion (bounded cache, `ThreadLocal.remove()`,
   closing resources, fixing the redeploy leak, …). Separate confirmed facts from hypotheses.

## Long-running commands

Any query may return a job instead of a result when it runs longer than `--timeout` (default 8m):
`{"data": {"job": "j:ab12cd", "state": "running", "progress": 0.4}, "hints": ["heapdigger wait j:ab12cd"]}`.
Run `heapdigger wait j:ab12cd` until it returns the result. If your environment limits how long one command may run, pass
`--timeout` (and `heapdigger wait … --timeout`) below that limit, e.g. `--timeout 90s`; nothing is lost, the work continues
in the daemon.

## Rules

- **Never pass `--show-values` unless the user explicitly asks to see string/array contents.** Dumps contain passwords,
  tokens and personal data; by default contents show as `{"len": 32, "redacted": true}` and labels as `len=12 (value redacted)`.
  Class, field and thread names are always visible.
- Do not change the daemon's memory (`-Xmx`) without telling the user; a restart drops open sessions (indexes are kept,
  reopening is fast).
- Prefer following `hints` and `next` over guessing addresses or class names.
- Indexes are written next to the dump (or under `~/.heapdigger/index`); mention this if disk space matters.

## Error codes

| code | exit | what to do |
|---|---|---|
| `SESSION_NOT_READY` | 3 | `heapdigger wait <session>` |
| `SESSION_NOT_FOUND` | 4 | `heapdigger open <dump>` again (the daemon restarts after 30 min idle; reopening uses existing indexes) |
| `OBJECT_NOT_FOUND`, `FILE_NOT_FOUND`, `JOB_NOT_FOUND` | 4 | check the address / path / job id |
| `INVALID_ARGUMENT` | 2 | fix the command (details may include usage) |
| `INSUFFICIENT_MEMORY`, `INSUFFICIENT_DISK` | 5 | see workflow step 1 |
| `DAEMON_XMX_MISMATCH` | 5 | the running daemon has another `-Xmx`; use the hint `heapdigger daemon restart -Xmx…` if the user wants that size |
| `ENGINE_OOM` | 5 | the daemon ran out of memory and exited: restart with a larger `-Xmx` (ask the user) or use `heapdigger triage` |
| `CAPABILITY_UNSUPPORTED` | 6 | the engine cannot do this (e.g. OQL); use the other commands |
| `CORRUPT_DUMP` | 7 | the file is truncated or not an HPROF heap dump |

## Triage (no index, constant memory)

`heapdigger triage <dump>` streams the file once: per-class counts and estimated shallow sizes, biggest arrays (with
addresses), GC root counts and thread stacks. No retained sizes. Use it when the dump is too large to open or the user
wants a quick first look. Counts include unreachable objects that a full `open` discards.

## Daemon

Started automatically. `heapdigger daemon status` shows pid, `-Xmx` and where it came from (`cli`, `env` = `HEAPDIGGER_JAVA_OPTS`,
`config` = `daemon.jvm-opts` in `~/.heapdigger/config.properties`, or `auto` = 75% of RAM). JVM options are passed as for
`java`: `heapdigger daemon start -Xmx48g -XX:+UseZGC`.
