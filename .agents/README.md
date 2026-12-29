# Project agents

What frnk adds to the shared agent team from
[agents-config](https://github.com/jdgarita/agents-config).

- The process lives in the shared agents: how to plan, delegate, test, validate, review and
  report. Change it there, not here.
- `agents/*.md` holds only what is specific to frnk: paths, commands, priorities. Every file
  has `extends: <name>`, so its text is added after the shared prompt.
- The coding rules live in `AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/CONVENTIONS.md` and `docs/DECISIONS.md`.
  The agents point there instead of repeating them.
- `config.json` lists the tools to generate for.
- `guardrails.json` lists the paths each agent may write to. The limit applies only where the
  hook is installed globally through agents-config.

`.claude/agents/` is generated: the shared prompt plus the text here. Do not edit it. After
changing this directory, or after the shared agents change, run from an agents-config checkout:

```bash
node scripts/sync-project.mjs /path/to/frnk
```
