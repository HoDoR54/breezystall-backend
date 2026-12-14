# Agent Development Log Entry

- **Date:** 2026-12-14
- **Feature / task:** Tenant auth gaps — persisted refresh tokens + tenant role CRUD
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Make the tenant refresh token returned by login actually usable, and add role management endpoints so non-ROOT roles can be created via API.

## Requirements / acceptance criteria

- `tenant_refresh_tokens` table per tenant DB; login stores SHA-256 hash; `/api/v1/tenant/auth/refresh` rotates the pair; `/api/v1/tenant/auth/logout` revokes; cleanup job for expired/revoked rows.
- Tenant role CRUD under `/api/v1/tenant/roles` (+ permission catalog at `/api/v1/tenant/permissions`) guarded by new `tenant_role:*` permissions granted to ROOT.
- Tests per `write-tests` skill: unit tests for services + ITs for authz/happy path.

## Implementation decisions

- Tenant migration `V2__tenant_refresh_tokens_and_role_permissions.sql`: `tenant_refresh_tokens` mirrors `platform_refresh_tokens` (incl. `revoked_at`, both in one migration); seeds `tenant_role:{create,read,update,delete}` permissions (fixed ids `...0105–0108`) and grants them to ROOT (`...0205–0208`).
- `TenantRefreshToken` entity has **no soft delete** — it mirrors the platform auth entity; revocation + cleanup job cover lifecycle.
- Refresh/logout take `tenantSlug` in the request body (`TenantTokenRequest`): tokens live in tenant DBs, so the service resolves the tenant by slug and sets `TenantContextHolder` manually — same no-single-transaction pattern as login. Both endpoints are permitAll in `TenantSecurityConfig` (self-authenticating via the token).
- `TenantRefreshTokenRepository.findByTokenHash` uses `@EntityGraph({"user","user.role"})` because refresh/logout run outside a transaction (open-in-view is off) — lazy proxies would have no session.
- `TenantRefreshTokenCleanupJob` (03:30) iterates all tenants from the master DB, sets context per tenant, and cleans each DB; per-tenant failures are logged, not fatal.
- Role CRUD lives in `TenantRoleService` (concrete, also used by provisioning/users) + `TenantPermissionService` (catalog) + `TenantRoleController`/`TenantPermissionController` under `tenant/rbac/`.
- Role delete guards: system roles → `TENANT_ROLE_SYSTEM_IMMUTABLE` (400); role assigned to live users → `TENANT_ROLE_IN_USE` (400); name duplicates check `existsByNameIncludingDeleted` (native, bypasses `@SQLRestriction`) → 409.
- Permission replacement on role update **hard-deletes** `tenant_role_permissions` rows (`deleteByRole`) — it's a pure join table and soft-deleted rows would occupy the unique index forever.
- MapStruct: `key` on `TenantPermissionResponse` mapped via `expression = "java(permission.key())"` (`key()` isn't a JavaBean getter).

## Files / components affected

- `src/main/resources/db/migration/tenant/V2__tenant_refresh_tokens_and_role_permissions.sql` (new)
- `tenant/auth/`: `TenantRefreshToken` entity, `TenantRefreshTokenRepository`, `TenantRefreshTokenService`, `TenantTokenRequest`, `TenantRefreshTokenCleanupJob`; `TenantAuthService(Impl)` + `TenantAuthController` (refresh/logout), `TenantSecurityConfig` (permitAll)
- `tenant/rbac/`: `TenantPermissions` constants, `TenantRole` (+`softDelete()`), repositories (`existsByNameIncludingDeleted`, `findPermissionsByRole`, `deleteByRole`, `existsByRole` on users), DTOs, `TenantRoleMapper`, `TenantRoleService` (CRUD), `TenantPermissionService`, two controllers
- Tests: `TenantRefreshTokenServiceTest`, `TenantRoleServiceTest`, `TenantAuthRefreshIT`, `TenantRoleIT`
- `AGENTS.md`

## Database / migration changes

- Tenant `V2` (per-tenant DBs only; no master migration).

## Permissions / security changes

- New tenant permissions `tenant_role:{create,read,update,delete}` seeded by V2 and granted to ROOT. `/api/v1/tenant/auth/{login,refresh,logout}` are public; refresh/logout authenticate via the refresh token itself.

## Verification performed

- `make test`: 25 tests, 0 failures. ITs provision real tenant DBs — Flyway log confirms V1+V2 applied; refresh rotation/reuse/logout and role CRUD + 403 enforcement verified end to end.

## Issues encountered

- None beyond compile fixes (MapStruct `key` mapping).

## Follow-up work

- Existing tenant DBs created before V2 have no re-migration path — `TenantMigrationRunner` only runs at provisioning. Needs a maintenance endpoint/job before this ships to real tenants.
- Consider `revokeAllByUser` on password change / user delete (platform has `deleteAllByUserId` unused so far too).
- Suspended-tenant stale-JWT error path still unasserted (see previous log entry).

## Git commit

- (pending)
