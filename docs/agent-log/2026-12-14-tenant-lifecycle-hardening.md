# Agent Development Log Entry

- **Date:** 2026-12-14
- **Feature / task:** Tenant lifecycle hardening — re-migration endpoint, provisioning rollback compensation, connection-pool eviction on suspend
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Close the three tenant-lifecycle gaps flagged after the refresh-token/role-CRUD work: no way to migrate existing tenant DBs, orphaned tenant databases on provisioning failure, and dead `TenantDataSourceProvider.evict()`.

## Requirements / acceptance criteria

- `POST /api/v1/platform/tenants/{id}/migrate` runs `TenantMigrationRunner` for an existing tenant DB; Flyway-idempotent so repeat calls are safe.
- New explicit `tenant:migrate` platform permission (auto-seeded to SUPER_ADMIN by bootstrap — no master migration needed).
- Provisioning failure must not orphan a database the app just created, and must never drop a pre-existing database (databaseName is user-supplied).
- Suspending a tenant closes its Hikari pool; unsuspend recreates it lazily.

## Implementation decisions

- `TenantMigrationRunner.databaseExists` made public (was private) and reused for the pre-provisioning check; added public `dropDatabase` using `DROP DATABASE IF EXISTS "name" WITH (FORCE)` (PostgreSQL 13+; `FORCE` terminates lingering sessions). Both validate the identifier via the existing `requireSafeIdentifier`.
- `TenantServiceImpl.create` records `databaseExists` **before** saving the tenant row; on `RuntimeException` from the provisioner it calls `compensateFailedProvisioning`, which drops the DB only when it did not pre-exist. Drop failures are added as suppressed exceptions so the original provisioning error is never masked.
- `TenantServiceImpl.suspend` calls `tenantDataSourceProvider.evict(tenantId)` after saving SUSPENDED. `TenantLookupService` already rejects suspended tenants, so no new request can reach the closed pool; `unsuspend` needs nothing (`computeIfAbsent` recreates lazily).
- `TenantService.migrate` returns `TenantResponse` (tenant row unchanged) rather than a custom result type.

## Files / components affected

- `platform/rbac/definition/PlatformPermissionDefinitions.java` — new `TENANT_MIGRATE` definition + `ALL` entry
- `platform/rbac/PlatformPermissions.java` — `TENANT_MIGRATE = "tenant:migrate"`
- `platform/tenant/service/TenantService.java` + `impl/TenantServiceImpl.java` — `migrate`, create compensation, suspend eviction
- `platform/tenant/controller/TenantController.java` — `POST /{id}/migrate`
- `common/infrastructure/persistence/migration/TenantMigrationRunner.java` — public `databaseExists`, new `dropDatabase`
- Tests: new `platform/tenant/service/impl/TenantServiceImplTest` (7 unit tests); `TenantLifecycleIT` extended with migrate 200/404 assertions

## Database / migration changes

- None. The new permission is seeded by `PlatformPermissionBootstrap`/`PlatformRolePermissionBootstrap` on startup.

## Permissions / security changes

- New platform permission `tenant:migrate`; SUPER_ADMIN receives it automatically via `grantAllPermissions` on next boot.

## Verification performed

- `./mvnw test` — 32 tests green (7 new unit + extended lifecycle IT). Note: a stale `target/surefire-reports` entry from Nov 6 (`ResponseWrapperAdviceTest`, file no longer in the repo) can show a phantom failure — it is not part of the current suite.
- Unit coverage: drop-on-failure only for newly created DBs, no drop for pre-existing DBs or success, evict on suspend / not on unsuspend, migrate delegation + 404.

## Follow-ups

- No bulk "migrate all tenants" endpoint — add when a real need appears (e.g. post-deploy hook).
- Consider marking tenants FAILED vs. relying on transaction rollback when provisioning fails (tenant row rolls back today; only the DB needed compensating).
