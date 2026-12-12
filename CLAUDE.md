@AGENTS.md

# Claude Code

The shared instructions are in `AGENTS.md`, imported above. This file holds only what is specific to Claude
Code.

- Most modules have their own `CLAUDE.md`. It loads when you read a file in that directory. Read it yourself
  if you plan a change before opening any file there.
- The files in `docs/` are not imported, to keep every session small. Open `docs/ARCHITECTURE.md` and
  `docs/CONVENTIONS.md` when the task needs them.
- `.claude/agents/` is generated from `.agents/`. Edit the source there, not the generated files. See
  `.agents/README.md`.
