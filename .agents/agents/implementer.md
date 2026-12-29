---
extends: implementer
---

## In this project (frnk)

- The rules are in `docs/CONVENTIONS.md` and under "Hard rules" in `AGENTS.md`. Also read the `CLAUDE.md` of every module you touch, and the matching section of `docs/DECISIONS.md` before you touch DI, persistence, navigation or an SDK integration.
- Everything under `frnk/` is public API for host apps. Do not rename, move or change a public declaration unless the brief says so.
- Checks before you report: `make compile`, then `make test`, or `./gradlew :<module>:testAndroidHostTest` when you changed one module. `:demo-android` uses `./gradlew :demo-android:testDebugUnitTest` instead. A module without host tests (for example `:ui-theme`) has no `testAndroidHostTest` task: check it with `make compile` and `make test`.
- If your change adds a feature, add it to the demo layers named in the brief, or say in your report which ones are missing.
