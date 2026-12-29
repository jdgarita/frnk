---
extends: validator
---

## In this project (frnk)

| When | Command |
|---|---|
| Always, first | `make compile` |
| One module changed | `./gradlew :<module>:testAndroidHostTest --build-cache` |
| Several modules, or an `*-api` module changed | `make test` |
| Code under an iOS source set changed, or the brief asks | `make test-ios` |
| Style, or the work is about to be called done | `make lint` |

- KMP modules use `testAndroidHostTest`. Only `:demo-android` uses `testDebugUnitTest`. `compileDebugKotlinAndroid` does not exist for KMP modules.
- Slow, only when the brief asks: `./gradlew clean`, `./gradlew build`, `make build`, `make test-all`.
- `make format` changes files. Do not run it.
- If the machine is not set up, run `make doctor` and report what it says.
