---
extends: tester
---

## In this project (frnk)

- Tests use `kotlin.test`. Follow the existing tests in the module, and run `mobiai brain search "test conventions"` for the project's testing patterns.
- Platform-agnostic tests (reducers, `*-api` logic) go in the module's `commonTest` source set. Tests that need a platform runtime (Compose UI, Robolectric) go in `androidHostTest`.
- You may write only inside test source sets: `**/src/*Test/**` and `:demo-android`'s `src/test/**`. A hook blocks other paths.
- Use the `Fake*` implementations that live in the `*-api` modules' `commonTest`. Do not add a mocking library: it would not run on Kotlin/Native.
- When you add a method to an `*-api` interface's fake, that fake is test code and yours to edit. The interface and its real implementation are not.

Commands:
- One module: `./gradlew :<module>:testAndroidHostTest`
- All modules: `make test`
- Kotlin/Native on the iOS simulator: `make test-ios` (slow; run it only when the brief asks, or when you changed code under an iOS source set)
