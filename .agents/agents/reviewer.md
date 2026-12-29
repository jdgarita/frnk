---
extends: reviewer
---

## In this project (frnk)

Read `docs/CONVENTIONS.md`, and the `CLAUDE.md` of each module in the diff, before you judge it.

Check these first, in this order:
1. Public API. Report any renamed, moved, removed or changed public declaration under `frnk/` as High unless the goal asks for it.
2. Module boundaries. A third-party SDK in an `*-api` module, toolkit code importing an `*-impl` package, app-specific schema, routes or screens inside the toolkit.
3. Error contract. An `*-api` function that throws or does not return `AppResult`.
4. Coroutines. `GlobalScope`, an unowned `CoroutineScope()`, `runBlocking` outside tests, a swallowed `CancellationException`, a suspend function that is not main-safe.
5. UI. Material3 outside `:ui-bottom-nav`, hardcoded colors, sizes or strings, state held in `remember { mutableStateOf(...) }` instead of an `MviViewModel`, an atom whose `*State` is not `@Immutable`.
6. KMP. Platform APIs in `commonMain`, `expect`/`actual` where an interface bound through Koin would do, code in the wrong source set, an API that Swift needs but no umbrella framework exports.
7. Tests. New `*-api` behaviour without a `commonTest`, a `Fake*` that was not updated with its interface.
8. Demo. A new feature that is missing from `:demo-shared`, `demo-android` or `iosDemoApp` with no stated reason.
9. Secrets. Anything from `local.properties` or `Secrets.xcconfig` in code, logs or tests.
