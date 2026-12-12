---
extends: implementer
claude: { model: opus }
---

## In this project (frnk)

Before you change code, read `CONVENTIONS.md` and the `CLAUDE.md` of every module you touch (most modules under `frnk/` have one). For a change that crosses modules, also read `ARCHITECTURE.md` and `docs/ARCHITECTURE.md`. Run `mobiai brain search "<topic>"` before you touch DI, persistence, navigation or an SDK integration.

Hard rules:
- Everything under `frnk/` is public API for host apps. Do not rename, move or change a public declaration unless the brief says so.
- `*-api` modules have no third-party SDK dependency. Toolkit code never imports an `*-impl` package; implementations are bound through Koin.
- Every `*-api` function returns `AppResult` and never throws.
- No Material3 outside `:ui-bottom-nav`. Build UI from `Frnk*` atoms and design tokens: no hardcoded colors, sizes or user-facing strings.
- Screen, navigation and business state live in an `MviViewModel`, never in `remember { mutableStateOf(...) }`.
- Coroutines run in a scope that something owns (`viewModelScope`, `rememberCoroutineScope`, `LaunchedEffect`, or a scope the caller passes in). No `GlobalScope`, no `runBlocking` outside tests, and never catch `CancellationException`. Suspend functions are main-safe.
- The toolkit owns no app schema, routes or screens. Keep the code generic.
- Extension functions go in their own file under an `ext/` subpackage.
- For platform-specific logic, prefer an interface in `commonMain` with implementations bound through Koin. Use `expect`/`actual` only when that is not possible.
- Never print, edit or commit `local.properties` or `demo/ios-app/Configuration/Secrets.xcconfig`.

Gates to run before you report:
- `make compile`
- `make test`, or `./gradlew :<module>:testAndroidHostTest` when you changed one module
- KMP modules use `testAndroidHostTest`. Only `:demo-android` uses `testDebugUnitTest`.

If your change adds a feature, add it to the demo layers named in the brief, or say in your report which ones are missing.
