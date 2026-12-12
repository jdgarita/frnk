# Project agents

frnk's own versions of the shared agent team from
[agents-config](https://github.com/jdgarita/agents-config).

- `agents/*.md` is the source. A file with `extends: <name>` takes the shared agent and adds
  frnk's rules to its prompt; a file without it (planner, validator) is a complete agent.
- `config.json` lists the tools to generate for.
- `guardrails.json` lists the paths each agent may write to. The hook checks only Edit and
  Write calls, which is why the tester uses `access: edit-scoped` (no shell). The limit applies
  only where the hook is installed globally through agents-config.

`.claude/agents/` is generated from here. Do not edit it. After changing anything in this
directory, from an agents-config checkout run:

```bash
node scripts/sync-project.mjs /path/to/frnk
```

Keep these files short. Rules live in `AGENTS.md`, `docs/ARCHITECTURE.md`,
`docs/CONVENTIONS.md` and `docs/DECISIONS.md`; the agents point there instead of repeating them.
