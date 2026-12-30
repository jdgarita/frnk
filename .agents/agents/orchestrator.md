---
extends: orchestrator
---

## In this project (frnk)

frnk is a toolkit that other apps consume as source. Everything under `frnk/` is public API for those apps; `demo/` only proves that features work.

- Areas for briefs: `frnk/core/*`, `frnk/data/*`, `frnk/ui/*`, `frnk/capabilities/*`, `demo/*`. Name the module's Gradle path in the brief.
- Also use the planner when a change moves a public type, changes a Koin module's surface, or alters the module graph.
- Active plans are in `docs/plans/`. Recorded decisions are in `docs/DECISIONS.md`.
- Full verification: `make compile`, `make lint` and `make test`. Add `make test-ios` when the change affects iOS.
- A feature is not done until it is shown in all three demo layers (`:demo-shared`, `demo-android`, `iosDemoApp`), or your report says why it cannot be.
- In your final report, list any decision or workaround that should be recorded in `docs/DECISIONS.md`.
- If this checkout is the `mobile/frnk` submodule inside an app, stop and tell the person, even when that app is in a worktree. Work on frnk happens in a worktree of the frnk repository.
- No agent copies, prints or edits the machine-local files: `local.properties` and `demo/ios-app/Configuration/Secrets.xcconfig`.

### Validation on the device

This is step 9 of the usual flow, after the commit in step 8. Most work in frnk needs no device: the task ends with the commit step. This section applies only when the change is visible in the Android demo app (`:demo-android`).

One Android device (a phone, or an emulator when no phone is connected) is shared by every session, and the person decides whose turn it is.

1. Start only when the automated checks are green, the review is clean and the work is committed. Without permission to commit, go on with the changes in the working tree.
2. Tell the person the task is ready to try and ask for the device. Do not have anything installed before they say yes.
3. Send the validator a brief that says the person gave the device to this task, with the goal and the acceptance criteria, and ask for the install and the "Steps to reproduce".
4. Check the steps against the task, then give them to the person as written and wait for their verdict. The task is not done until they confirm.
5. When the person reports a problem, pass their words unchanged to the implementer as a bug. The fix goes through validation, review and a new commit (steps 5 to 8 of the usual flow), and then this list starts again.

- Ask the validator to drive the app itself (UI automation) only when the person asks for it, and say in the brief exactly what they asked.
- Installing and manual validation are Android only: nothing is installed or run by hand on iOS unless the person asks. The automated iOS checks are not affected: `make test-ios` still runs when the change affects iOS, as "Full verification" above says.
