# :app-review-impl

`appReviewModule` binds `AppReviewRequester`. It is the only public declaration.

## Common (`commonMain`)

- `DefaultAppReviewRequester` — concurrent callers join the request in flight; a call after it ends starts
  a new one. The request runs in a module-owned scope (cancelled in `onClose`), so cancelling a caller
  stops only that caller's wait. The in-flight `Deferred` is confined to the injected dispatcher (`Main`),
  which must run one task at a time. An unexpected gateway exception, or a closed scope, becomes `Unknown`
  and is logged. A cancelled caller still sees its own cancellation.
- `AppReviewGateway` — the one platform call, and the seam for tests. `platformAppReviewModule`
  (`expect`/`actual`) binds it.

## Android (`androidMain`)

- `PlayAppReviewGateway` — Play In-App Review (`com.google.android.play:review`, not `review-ktx`). Reads
  the foreground Activity just before `launchReviewFlow`. The request ends when the launch task ends or when
  an app Activity resumes after the launch, because Play can drop its callback. The step before the sheet,
  `requestReviewFlow`, has 10 seconds, then the result is `Unknown`. The launch has no timeout: a user may
  take minutes to write a review. Logs the timeout, and the Play error code before mapping it.
- `ForegroundActivityTracker` — holds the resumed Activities weakly, and offers the latest one still resumed.
  Ignores Play's own `PlayCoreDialogWrapperActivity`. One per `Application`, registered once and never
  unregistered, so it survives a Koin restart. Created at Koin start, so `DatabaseContext.application` must
  be set by then and Koin must start in `Application.onCreate`.
- A rotation under Play's sheet resumes and pauses the Activity below it in one main thread message.
  `awaitResumeAfter` ignores that only because `Dispatchers.Main` queues. Do not switch to `Main.immediate`:
  `AppReviewRotationTest` fails.
- `appReviewErrorFor` — Play error code → `AppReviewError`.
- `ext/TaskExt.kt` — `Task.awaitResult()`. A cancelled task is a failure, not a coroutine cancellation.

## iOS (`iosMain`)

- `StoreKitAppReviewGateway` — `SKStoreReviewController.requestReviewInScene` on the foreground-active scene
  that has a key window, else on the first one. With two active iPad windows it may pick either.
  Deprecated since iOS 18, but the replacement is Swift-only.

## Tests

`./gradlew :app-review-impl:testAndroidHostTest`. Robolectric is available in `androidHostTest`.
`iosTest` covers the scene choice (`ext/ListExt.kt`) and needs a simulator.
