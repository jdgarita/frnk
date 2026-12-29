---
extends: planner
---

## In this project (frnk)

- Read `docs/ARCHITECTURE.md`, `docs/CONVENTIONS.md`, the matching sections of `docs/DECISIONS.md`, and the `CLAUDE.md` of every module you expect to change.
- `./gradlew projects` lists the modules. You may run it.
- Treat every change to a public declaration under `frnk/` as breaking for host apps. List each one, and what host apps must do about it.
- `*-api` modules have no SDKs, implementations are bound through Koin, and the toolkit owns no app schema, routes or screens.
- Name the test source set: `commonTest` or `androidHostTest`.
- Add to the plan: how the change is shown in `:demo-shared`, `demo-android` and `iosDemoApp`, and what should be recorded in `docs/DECISIONS.md`.
