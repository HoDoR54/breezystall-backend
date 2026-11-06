# 2026-11-06 - Optimize development flow for Gemini Agent (Antigravity)

## Summary
Configured native Antigravity skill discovery, added the `add-tenant-endpoint` skill to complement the existing platform and Flyway skills, and aligned `AGENTS.md` with Antigravity conventions while keeping token usage minimal.

## Implementation decisions
- Migrated workspace skills to `.agents/skills/` (`add-flyway-migration`, `add-platform-endpoint`, `typesafe-ai`, `verify-build`) and added standard YAML frontmatter (`name`, `description`) so Antigravity can index and progressively disclose them without context bloat.
- Maintained `.opencode/skill` as a symlink pointing to `.agents/skills` to preserve backward compatibility.
- Added `add-tenant-endpoint` skill to document patterns for tenant resources (`@RequestMapping(ApiPath.API_V1 + "/tenant/...")`, `@RequirePermission(TenantPermissions.*)`, soft delete handling via `@SQLRestriction`, and native queries bypassing soft delete for unique constraint validation).
- Updated `add-flyway-migration` skill to clarify that tenant migrations (`src/main/resources/db/migration/tenant/`) are applied per-tenant via `TenantMigrationRunner`, while master migrations (`src/main/resources/db/migration/master/`) run automatically on startup.
- Kept the workflow lightweight without adding a persistent test suite or heavy test runner dependencies to preserve context and token limits. Verification is anchored on fast `./mvnw compile` checks (2–3s) for MapStruct and Lombok validation.
- Updated `AGENTS.md` to reference `.agents/skills/`.

## Files / components affected
- `.agents/skills/add-flyway-migration/SKILL.md`
- `.agents/skills/add-platform-endpoint/SKILL.md`
- `.agents/skills/add-tenant-endpoint/SKILL.md`
- `.agents/skills/typesafe-ai/SKILL.md`
- `.agents/skills/verify-build/SKILL.md`
- `.opencode/skill` (symlinked to `.agents/skills`)
- `AGENTS.md`
- `docs/agent-log/2026-11-06-optimize-gemini-agent-flow.md`

## Database / migration changes
- None.

## Permissions / security changes
- None.

## Verification performed
- `./mvnw compile` executes cleanly with 0 compilation errors in ~2.7s.
- Verified skill paths and symlink resolution.
- Verified `src/test` remains clean and empty as requested.
