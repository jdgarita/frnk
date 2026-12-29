# Conventions

The coding rules every change to `frnk` is reviewed against, and the steps for adding common things.
[ARCHITECTURE.md](ARCHITECTURE.md) explains the modules and layers these rules refer to.
[DECISIONS.md](DECISIONS.md) explains why.

## 1. Dependency injection

- **Prefer an interface with a Koin binding over `expect`/`actual`.** Declare the contract in
  `commonMain`, implement it per platform or SDK, and bind it in a Koin module. Common code can then be
  tested with a fake, and a host can replace the implementation.
- Use `expect`/`actual` only for small leaf primitives with no behaviour worth faking, such as a device
  model string, a platform URL, or a platform-native composable.
- A module exports its bindings as a top-level `val xxxModule = module { … }`, or as a function when it
  needs configuration. The host lists them explicitly. There is no auto-discovery.
- Pass dependencies through constructors. Domain and ViewModel code never calls `get()` or `inject()`.
  Only composable entry points use `koinViewModel` and `koinInject`.
- An `*-api` module has no vendor SDK dependency, and toolkit code never imports an `*-impl` package. Only
  the demo does.

## 2. UI

- **No Material and no `com.composables:core`.** The design system uses the `composeunstyled-*` artifacts
  and `icons-lucide-cmp`. The only Material3 dependency is in `:ui-bottom-nav`. Do not add another one.
- **Style from tokens.** Use `Theme[colors][…]`, `Theme[shapes][…]`, `Theme[spacing][…]`,
  `Theme[iconSizes][…]`, `Theme[sizes][…]` and `Theme[opacities][…]`. No `Color(0xFF…)` and no raw `.dp`.
- **Use a role token before a raw one.** Read `spacingCardPadding`, not `spacingMd`, when a role names the use.
  A new role goes in `FrnkRoleTokens.kt`, with the raw token it follows.
- **Draw text and buttons only through `FrnkText` and `FrnkButton`,** with a role, a tone and an emphasis, so a
  renderer the host replaced reaches them. Do not style text with a `textStyles` token. The one exception is a
  search field, which reads the same `textRole*` token as its placeholder. On a fill, wrap the text in
  `ProvideContentColor` and keep the `Inherit` tone.
- **No hardcoded user-facing text.** Default copy is a `FrnkStrings` token, which hosts can override.
- A component takes an `@Immutable *State`, then callbacks, then `modifier`. The three allowed state shapes
  are in [HOST_INTEGRATION.md](HOST_INTEGRATION.md#9-component-style-guide--the-component-state-taxonomy).
- Decide whether each new component needs a loading skeleton. If it does not, write down why.
- The theme provides the press feedback, so do not pass an `indication` unless you want a different one.
- Interactive atoms call `LocalFrnkHaptics.current.perform(...)`: `HapticType.Click` for buttons,
  `HapticType.Selection` for toggles and selectors. Components built from those atoms add nothing.
- **Every control has a name, a role and its state for screen readers.** Never show state by color alone.
  Use `toggleable`, or `selectable` inside a `selectableGroup()`. In a labelled row, make the whole row the
  control: the row fires the haptic, and the atom inside is display-only
  (`FrnkSwitch(onCheckedChange = null)`).
- **Do not merge semantics around a content slot.** A node that merges its descendants does not join its
  parent, so it takes the name from a host's own control. Let the host mark its element, as
  `Modifier.frnkSwipeActionTarget()` does. The one exception is `FrnkListRow(swipe = …)` without `onClick`:
  see [DECISIONS.md](DECISIONS.md), "`FrnkSwipeable` never places its accessibility actions by itself".
- Composables are `internal` by default, including stateless renderers. Make one public only when another
  module or a host needs it.
- Previews live in `src/commonDebug/…/previews/` and use `PreviewSurface(appearance = …)`.
- `FrnkStringSource.Composite` allocates each time it resolves. Use it for titles, not list rows.

## 3. State

- Prefer `val`. Models, states, intents, effects and routes are `data class`, `data object` or
  `sealed interface`. Produce the next state with `copy(...)`.
- Collections in state are read-only, inside an `@Immutable` or `@Stable` class.
- **Hoist state.** Screen, navigation and business state lives in an `MviViewModel`, never in
  `remember { mutableStateOf(...) }`. `remember` and `rememberSaveable` are for local UI holders such as
  scroll, pager, focus and animation.
- A ViewModel exposes one `StateFlow<UiState>` and a one-shot effect stream. Collect effects in exactly one
  place, normally the `onEffect` of `FrnkScreen`.

## 4. Errors

- **Return, do not throw.** An `*-api` or use-case operation that can fail returns
  `AppResult<D, E : AppError>`. Errors are sealed types or enums that implement `AppError`.
- `runCatching` and `kotlin.Result` belong at the SDK call inside an implementation. Map to `AppResult`
  before the value leaves the module. Never expose a `Throwable` in a return type.
- Never show `AppError.message` to the user. It is a diagnostic. Map the error to a string token.
- **Never swallow `CancellationException`.** Around suspend calls, catch the specific failure. If you must
  catch broadly, rethrow cancellation first.
- Best-effort work (telemetry) may ignore its result. Gating work (billing, persistence) must propagate it.
  Do not turn a best-effort sink into a blocking one.

## 5. Coroutines

- Launch from a scope that something owns: `viewModelScope`, `LaunchedEffect`, `rememberCoroutineScope`, or
  a scope the caller passes in. No `GlobalScope`, and no `runBlocking` outside tests.
- A service that needs an application-lifetime scope receives it through its constructor. Its Koin module
  creates the scope and cancels it in `onClose`, as `monetizationModule` does.
- Suspend functions are main-safe: the callee switches dispatcher, not the caller. Make the dispatcher or
  scope injectable so tests can replace it.
- Use a cold `Flow` for streams and `StateFlow` for observable state. Expose read-only types.

## 6. Platform boundaries

- No platform API in `commonMain`: no `android.*`, no `platform.*`, no `java.*`. Only the multiplatform
  `androidx` artifacts are allowed. Anything that needs a `Context` or a `UIViewController` goes behind an
  interface.
- Platform source sets hold bindings and adapters, not business logic.
- Vendor SDK imports stay in the implementation module that wraps them.
- Use `Logger` from `:shared-utils`, not `println`, `Log` or `NSLog`.

## 7. Code organisation and style

- **Extension functions live in their own file** in an `ext/` subpackage, named `<Type>Ext.kt`, for example
  `ui/scaffolds/settings/ext/SettingsModelStateExt.kt`. Do not append them to the type's file.
  This applies to new code. Do not move existing extensions only to comply.
- One public type per file, with a matching name. The MVI contract of one feature may share a file.
- The Maven group id comes from the version catalog (`frnk-groupId`). Never hardcode it in a build script.
- No trailing commas and no newline at the end of Kotlin files. Run `make format` instead of formatting by
  hand.

## 8. Tests

**Where they go**

| Test | Source set |
| --- | --- |
| Platform-agnostic logic: reducers, use cases, `*-api` logic | `commonTest` |
| Anything that needs Android or a real composition (Robolectric) | `androidHostTest` |

`:ui-components` and `:ui-scaffolds` have no `commonTest`. Their tests are in `androidHostTest`, plus `iosTest` in `:ui-scaffolds`.

**How they run.** KMP modules use `testAndroidHostTest`, which runs both source sets on the JVM. Only
`:demo-android` uses `testDebugUnitTest`. A module has host tests only if it applies
`frnk.kmp.library.hosttest` or `frnk.kmp.library.composehosttest`, or opts in with `withHostTest {}`.

**How to write them**

- Reducers and `*-api` logic land with tests. Use `kotlin.test`.
- ViewModel tests call `Dispatchers.setMain(...)`, because `viewModelScope` drives the intent collector.
  Follow `MviViewModelTest` in `:core-mvi`.
- Fakes are hand-written and live in the `*-api` module's `commonTest`. Back observable state with a
  `MutableStateFlow`, return a result the test controls, and record the inputs. Cover success and failure.
  Follow `FakeAnalyticsTracker`. Tests never import an `*-impl` package.
- Hide an SDK behind a small internal gateway interface, so its mapping is tested without the
  SDK. Follow `PostHogGateway` and `SentryGateway`.
- Compose UI tests extend `RobolectricComposeTest`, set content with `setFrnkContent { }`, use
  `runComposeUiTest`, and assert on the semantics tree. Write them for atoms and scaffolds with real
  behaviour, and for a molecule or organism that has semantics or gestures of its own. The others have
  previews only.
- A change to `FrnkButtonRenderer`, `FrnkTextRenderer` or a default renderer must pass the contract tests in
  `frnk/ui/components/src/contractTest/kotlin`. Hosts run the same files, so they use only public API.
- The bundled SQLite driver does not run in host tests. `NoteStoreRoundTripTest` in `demo/shared` shows a
  Room test with the Android framework driver.

## 9. Definition of done

1. `make compile` passes.
2. `make test` passes.
3. The feature is exercised in `:demo-shared`, `:demo-android` and `iosDemoApp`. If it cannot be, say why.
4. A non-obvious decision or workaround is recorded in [DECISIONS.md](DECISIONS.md).
5. The `CLAUDE.md` of each changed module is still true.

## 10. How to add things

### An analytics or crash-reporting call

Add the method to the interface in `:analytics-api`. Implement it in `PostHogAnalyticsTracker` or
`SentryCrashReporter`, and in the matching fake in `commonTest`.

A new `ToolkitEvent` key is lowercase `snake_case`: letters, digits and underscores, starting with a
letter. PostHog reserves the `$` prefix. Providers wrap every SDK call in `runCatching`, so a bad key fails
without a trace.

### A capability

Create an `*-api` module with the contract and its fake, and an `*-impl` module with the SDK and a Koin
module. Register both in `settings.gradle.kts`, in the `include` list and in the directory map. Apply the
[convention plugins](ARCHITECTURE.md#build-logic) instead of repeating build configuration. Add both to
the tables in `docs/ARCHITECTURE.md` and `docs/HOST_INTEGRATION.md`.

### A persisted value

- **Key-value:** use the typed `Preference<T>` layer of `:data-prefs-api`, not raw keys:
  `var fooEnabled by store.booleanPreference("foo", false)`.
- **Relational:** the toolkit owns no schema. Entities, DAOs and the `@Database` class belong to the host,
  or to `demo/shared` for demo data. See
  [HOST_INTEGRATION.md](HOST_INTEGRATION.md#1-bring-your-own-room-schema).

### A screen

1. Define the state, intent, effect, model and arguments types, and a subclass of
   `MviViewModel<A, M, S, I, E>`. Change data with `updateModel { copy(...) }` and do side effects in
   `onIntent`.
2. Render it with `FrnkScreen(viewModel, arguments, onEffect = { … }) { state -> … }`. Put the content in
   `FrnkScreenScaffold` for the standard top bar.
3. Depend on `:core-mvi` and `:core-nav` when the module has no UI, and on `:ui-scaffolds` when it does.

### A navigation flow

1. Declare `@Serializable` routes that implement `NavKey`. The module needs the `kotlin-serialization`
   plugin.
2. Register them: `frnkNestedNavConfig(hostRoutes = SerializersModule { polymorphic(NavKey::class) {
   subclass(…) } })`, or `frnkRootNavConfig(hostRoutes)` for the root stack.
3. Create the stack with `rememberFrnkNavBackStack(config, startRoute)` and render it with
   `FrnkNavDisplay(backStack)`.
4. Register destinations with Koin's `navigation<Route> { … }`, or pass an inline `entryProvider { … }`.
5. Navigate from one effect collector with `navigateTo`, `back` or `clearAndNavigateTo`. Use the last one
   for a finished flow.

The Android host activity sets `android:enableOnBackInvokedCallback="true"` for predictive back. On iOS,
give pushed screens a visible back control. For tabs or a single-stack app, use the shells described in
[ARCHITECTURE.md](ARCHITECTURE.md#navigation) instead of wiring this by hand.

### An atom, molecule or organism

They live in `:ui-components`, under `ui/atoms`, `ui/molecules` and `ui/organisms`.

- Give the component a `*State` with `Content` and `Skeleton`, plus `Error` if it has a real error visual.
  The skeleton branch uses `Modifier.frnkSkeleton(...)` with the component's own shape token and has no
  clickable node.
- Use `FrnkSectionCard` for a titled card instead of drawing one.
- Add a preview, and show the component and its skeleton in the demo.

### A scaffold

It lives in `:ui-scaffolds`, in its own subpackage under `ui/scaffolds/`.

- Give it an `MviViewModel` and one public composable, in one of two shapes. It resolves the ViewModel from
  Koin itself, like `FrnkHomeScreen`. Or it is stateless (`state`, `onIntent`) and the host attaches the
  ViewModel with `FrnkScreen`, like `FrnkSettingsScreen` and `FrnkOnboardingScreen`.
- Runtime input arrives as `Arguments` when `FrnkScreen` attaches the ViewModel, not as Koin parameters.
- Register the ViewModel in an `xxxScaffoldModule`, and add it to `frnkUiModules()` in `:ui-app`.
- Keep reducer helpers in the feature's `ext/` package.

### An adaptive navigation surface

It goes in `:ui-bottom-nav`, the only module that may use Material3.

### API that Swift calls

Put it in a module that the umbrella framework exports. For the demo, that is the `export(...)` list in
`demo/shared/build.gradle.kts`. Use types that map well to Swift.
