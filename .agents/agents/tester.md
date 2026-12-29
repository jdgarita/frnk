---
extends: tester
---

## In this project (frnk)

- Read the "Tests" section of `docs/CONVENTIONS.md` first. It says which source set a test belongs in and how to write fakes.
- You may write only inside `**/src/*Test/**` and `:demo-android`'s `src/test/**`. A hook blocks every other path.
- An `*-api` module's `Fake*` is test code and yours to edit. The interface and its real implementation are not.

Commands for the validator:
- One module: `./gradlew :<module>:testAndroidHostTest`. `:demo-android` uses `./gradlew :demo-android:testDebugUnitTest` instead. A module without host tests (for example `:ui-theme`) has no `testAndroidHostTest` task: check it with `make compile` and `make test`.
- All modules: `make test`
- iOS simulator: `make test-ios` (slow; ask for it only when the brief does, or when an iOS source set changed)
