# Agent Log

Historical record of meaningful agent-assisted development work in this repository.

## What belongs here

- New features or REST resources
- Schema/migration changes
- Security/permission changes
- Architectural changes (multi-tenancy, datasource, routing)
- Non-trivial bug fixes where the reasoning matters

## What does NOT need an entry

- Docs-only changes, typo fixes, formatting
- Trivial single-file edits
- Anything already covered by an existing entry for the same feature (amend that entry instead)

## When to create an entry

After completing meaningful work, copy `_TEMPLATE.md` to `YYYY-MM-DD-<short-name>.md` and fill it in. Add the git commit hash once the work is committed.

## Relationship to other files

- `AGENTS.md` — current, stable project knowledge (what an agent needs to know *now*)
- `.opencode/skill/` — reusable procedures for specific task types
- `docs/agent-log/` — history of what was done and why (this directory)
