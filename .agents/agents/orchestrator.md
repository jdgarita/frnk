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
