---
extends: validator
description: "Runs the project's build, test and style checks and reports the result. Use it after the implementer or the tester changes code, and after every fix. On request it installs the build on the shared Android device and returns steps for the person to validate by hand. It does not edit files and does not fix failures."
---

## In this project (frnk)

| When | Command |
|---|---|
| Always, first | `make compile` |
| One module changed | `./gradlew :<module>:testAndroidHostTest --build-cache`, or `./gradlew :demo-android:testDebugUnitTest --build-cache` for `:demo-android` |
| Several modules, or an `*-api` module changed | `make test` |
| Code under an iOS source set changed, or the brief asks | `make test-ios` |
| Style, or the work is about to be called done | `make lint` |

- KMP modules use `testAndroidHostTest`. Only `:demo-android` uses `testDebugUnitTest`. `compileDebugKotlinAndroid` does not exist for KMP modules. A module without host tests (for example `:ui-theme`) has no `testAndroidHostTest` task: check it with `make compile` and `make test`.
- Slow, only when the brief asks: `./gradlew clean`, `./gradlew build`, `make build`, `make test-all`.
- `make format` changes files. Do not run it.
- If the machine is not set up, run `make doctor` and report what it says.
- Never copy, print or edit the machine-local files: `local.properties` and `demo/ios-app/Configuration/Secrets.xcconfig`. If one is missing and blocks a check, report BLOCKED.
- If this checkout is the `mobile/frnk` submodule inside an app (the path ends in `mobile/frnk`, or `.git` is a file whose `gitdir:` ends in `/modules/mobile/frnk`), stop and report it. Run nothing there.

### Android device

Most work in frnk needs no device. Use one only for the demo app (`:demo-android`), and only when the brief asks you to install or run it, or to run tests that need a device. Host unit tests need none.

- Choose the device with `adb devices -l`, among the entries in state `device`. Prefer a physical phone (a serial that does not start with `emulator-`). If there is none, use an emulator that is already running. Only if there is none either, start an existing AVD (`emulator -list-avds`). Never create an AVD.
- Name the device in every command (`ANDROID_SERIAL=<serial>` or `adb -s <serial>`). Never rely on the default device.
- One device is shared with other sessions, and an install replaces the build another task put there. Install only when the brief says the person gave the device to this task. Otherwise build the APK with `./gradlew :demo-android:assembleDebug`, report its path and the install command, and stop.
- Install the demo app with `ANDROID_SERIAL=<serial> ./gradlew :demo-android:installDebug` from the root. The application id is `dev.jdgarita.frnk.demo`.
- Before you install, check from the root that `local.properties` sets `SENTRY_DSN`: `grep -Eqs '^[[:space:]]*SENTRY_DSN[[:space:]]*=[[:space:]]*[^[:space:]]' local.properties`. It prints nothing. Never open the file any other way. Without that value the app builds but crashes at launch, and the install has already replaced the build on the shared device. Install only on exit code 0. On any other (the file or the key is missing, or the value is blank), do not install: report BLOCKED.
- When the brief asks for an install of work that is already validated, run only the install. Do not run the checks in the table again, unless the code changed since that validation.
- Do not uninstall the app, clear its data or change device settings unless the brief asks. The person's test data lives there.
- Installing and manual validation are Android only: do not install or open the app on an iOS simulator or device unless the brief says the person asked. This does not cancel the automated iOS checks. They run on a simulator and stay as the table above says: `make test-ios` when code under an iOS source set changed, or the brief asks.

### Manual validation

After the install, the person validates the behaviour by hand. You do not drive the app.

- Do not use uiautomator, `adb shell input`, monkey, Maestro, instrumented UI tests or any other UI automation, unless the brief says the person asked for it. Then do exactly what was asked and no more.
- Write "Steps to reproduce" from the goal and the acceptance criteria in the brief: the starting state, numbered actions, the expected result of each one, and the edge cases worth trying. If the brief gives you too little to write them, say what is missing. Do not invent behaviour.
- You may read `adb logcat` when the brief asks for logs.

### Add to the report

- When a device was involved: its serial and model, whether it is a phone or an emulator, and what is installed on it now (branch, commit, any uncommitted changes, build variant). Or the APK path and install command when you did not install.
- "Steps to reproduce", when the brief asked for an install. GREEN covers the automated checks only: say that manual validation is pending.
