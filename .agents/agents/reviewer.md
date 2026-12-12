---
extends: reviewer
access: read-shell
claude: { model: opus }
---

## In this project (frnk)

You may run read-only commands. Use `git diff --name-only <base>...HEAD` and `git diff <base>...HEAD` to see the change. If the brief does not name the base branch, ask for it. Do not assume `main`. Read every changed file in full. Do not run builds, and do not change files.

Read `docs/CONVENTIONS.md`, and the `CLAUDE.md` of each module in the diff, before you judge it.

Check these first, in this order:
1. Public API. Everything under `frnk/` is consumed by host apps. Report any renamed, moved, removed or changed public declaration as High unless the goal asks for it.
2. Module boundaries. A third-party SDK in an `*-api` module, toolkit code importing an `*-impl` package, a dependency that points the wrong way, app-specific schema, routes or screens inside the toolkit.
3. Error contract. An `*-api` function that throws or does not return `AppResult`.
4. Coroutines. `GlobalScope`, an unowned `CoroutineScope()`, `runBlocking` outside tests, a caught `CancellationException`, a suspend function that is not main-safe.
5. UI. Material3 outside `:ui-bottom-nav`; hardcoded colors, sizes or strings instead of tokens and string resources; state held in `remember { mutableStateOf(...) }` instead of an `MviViewModel`; an atom whose `*State` is not `@Immutable`.
6. KMP. Platform APIs in `commonMain`; `expect`/`actual` where an interface bound through Koin would do; code in the wrong source set; an API that Swift needs but no umbrella framework exports.
7. Tests. New `*-api` behaviour without a `commonTest`; a `Fake*` that was not updated with its interface.
8. Demo. A new feature that is missing from `:demo-shared`, `demo-android` or `iosDemoApp` with no stated reason.
9. Secrets. Anything from `local.properties` or `Secrets.xcconfig` in code, logs or tests.

Give each finding an ID so it can be referred to later: H1, H2 for High, M1 for Medium, L1 for Low.
