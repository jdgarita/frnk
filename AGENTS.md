# AGENTS

Instructions for every coding agent that works in this repository.

`frnk` is a Kotlin Multiplatform and Compose Multiplatform **toolkit** for Android and iOS, not an app.
Host apps consume it as a git submodule through a Gradle composite build.

- Everything under `frnk/` is public API for host apps. Treat a change to a public declaration as a breaking
  change.
- `demo/` holds internal test harnesses (`demo/shared`, `demo/android-app`, `demo/ios-app`). They are never
  the product.
- The toolkit owns no app schema, routes or screens. Keep its code generic.

## Where knowledge lives

| File | Read it |
| --- | --- |
| `docs/ARCHITECTURE.md` | before a change that crosses modules, or touches DI, navigation, persistence or an SDK |
| `docs/CONVENTIONS.md` | before you write code. It has the rules and the steps for adding common things |
| `docs/DECISIONS.md` | before you propose a different design. It records why |
| `docs/HOST_INTEGRATION.md` | when a change affects how a host app uses the toolkit |
| `docs/RELEASING.md` | when asked to cut a release |
| `docs/plans/` | before you start a task, in case a plan for it exists |
| `REQUIREMENTS.md` | for product scope |
| `CLAUDE.md` in a module directory | before you change that module. Most modules under `frnk/` have one |

Docs describe the present. Record a non-obvious decision, workaround or SDK quirk in `docs/DECISIONS.md`,
not in the other docs. Update the docs in the same change as the code they describe.

## Commands

Use the `Makefile`. `make help` lists every target.

| Command | Use |
| --- | --- |
| `make doctor` | check the local files, keys and tools the build and the demos need. It fails without a valid `POSTHOG_API_KEY` and only notes a missing `SENTRY_DSN` |
| `make compile` | fast compile gate: every module's common and Android code, and the Android demo |
| `make test` | test gate: all host tests |
| `make lint` / `make format` | check or fix style with ktlint |
| `make xcframework` | build `DemoKit.xcframework` for the iOS demo |
| `make test-ios` | Kotlin/Native tests on the iOS simulator |
| `make build` | every artifact for both platforms. Slow |
| `./gradlew :<module>:testAndroidHostTest` | the tests of one module |

First-time setup: `cp local.properties.example local.properties`, then set `sdk.dir` and `POSTHOG_API_KEY`.
The build fails without the PostHog key. The Android demo also needs `SENTRY_DSN` to start.

The iOS demo needs `demo/ios-app/Configuration/Secrets.xcconfig`. Copy the `.template` next to it and fill
it in. Open the project in Xcode once so it resolves the Swift packages.

**CI runs `make compile`, `make lint` and `make test`** on every pull request and on every push to `main`
(`.github/workflows/ci.yml`). It does not cover iOS. Still run `make compile` and `make test` yourself before
you push or report a change as done. For a change that affects iOS, also run `make test-ios` or
`make xcframework`.

## Hard rules

- **Smallest safe change.** Keep module boundaries, naming and style. No unrelated edits.
- **Plan first** when a change touches more than one module, moves a public type, or changes a Koin module or
  the module graph. Get the plan approved.
- **Keep the api/impl split.** An `*-api` module has no vendor SDK. Toolkit code never imports an `*-impl`
  package. Implementations are bound through Koin.
- **Return `AppResult`, do not throw,** from any `*-api` operation that can fail.
- **No Material3 outside `:ui-bottom-nav`.** Build UI from `Frnk*` components and tokens, with no hardcoded
  colors, sizes or user-facing strings.
- **Hoist state.** Screen, navigation and business state lives in an `MviViewModel`.
- **Every coroutine has an owner.** No `GlobalScope`, no `runBlocking` outside tests, and never swallow
  `CancellationException`.
- **PostHog and Sentry are mandatory** in every host. Do not add a no-op or another provider.
- **Demo every feature** in `:demo-shared`, `:demo-android` and `iosDemoApp`, or say why it cannot be shown.
- **Never print, edit or commit** `local.properties` or `demo/ios-app/Configuration/Secrets.xcconfig`.
- **Verify before you say it is done.** Report failures as they are.

## Toolchain facts

Versions and SDK levels live only in `gradle/libs.versions.toml`. Its comments explain the pins. Read them
before you bump anything.

- **JDK 17 everywhere.** Gradle downloads it. Do not change the toolchain in one place only.
- **KMP modules use `com.android.kotlin.multiplatform.library`** and configure Android inside
  `kotlin { android { … } }`. AGP 9 does not allow `com.android.library` together with the multiplatform
  plugin, so there is no top-level `android {}` block.
- **Task names differ from a normal Android project.** KMP modules have `compileAndroidMain` and
  `testAndroidHostTest`. They have no `compileDebugKotlinAndroid` and no `testDebugUnitTest`. Only
  `:demo-android` has `testDebugUnitTest`.
- **`:demo-android` uses AGP's built-in Kotlin.** Do not apply `kotlin.android` to it.
- **`make compile` does not check AAR metadata.** A dependency that needs a higher `compileSdk` fails only in
  the test and assemble tasks.
- **Shared build configuration is in `build-logic/`,** as convention plugins. There is no `buildSrc`. See
  `docs/ARCHITECTURE.md`, "Build logic".
- **`commonDebug` previews ship in release AARs,** because AGP compiles one variant for a KMP module. They
  are unused composables, and a host's R8 removes them.
- **Do not let Kotlin link the Swift packages.** `kotlin.disableSwiftPMImport=true` must stay in
  `gradle.properties`. The iOS demo's build script also hides Xcode's variables from Gradle for this reason.
- **The iOS app must not link `purchases-ios`.** It is already inside the framework, and two copies crash at
  launch.

## Git

- Commit at logical checkpoints with messages that state the intent, for example
  `feat(ui-components): add FrnkChip atom`.
- Never push, merge, tag or open a PR unless the user asks in that turn.
- `main` is protected. Changes land through a pull request whose `compile, lint & test` check is green. No approval is required.
- The pre-commit hook runs `ktlintFormat` and stages the result. Do not bypass it unless the user asks.
  `make hooks` installs it.
- The worktree may hold the user's uncommitted work. Never revert, reset or overwrite it.
- Before you finish, summarize the changed files and what you verified.
