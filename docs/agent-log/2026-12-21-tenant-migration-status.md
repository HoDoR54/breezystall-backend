# Agent Development Log Entry

- **Date:** 2026-12-21
- **Feature / task:** Tenant migration status in tenant responses + per-tenant migrations list endpoint
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Let platform admins see each tenant database's Flyway migration state without running `POST /{id}/migrate` blindly.

## Requirements / acceptance criteria

- `GET /api/v1/platform/tenants/{id}/migrations` returns the tenant DB's full Flyway migration list.
- `GET /api/v1/platform/tenants/migrations` returns the classpath migration catalog — migration info only, no tenant data.
- Tenant responses embed a `migration` object: `lastMigrationId`, `lastMigration`, `lastMigratedAt`, `behindBy`, plus counts and a state.
- Migration-read endpoints guarded by a dedicated `tenant_migration:read` permission.

## Implementation decisions

- `TenantMigrationRunner` gained `info(databaseName)` returning Flyway's `MigrationInfoService`; the Flyway config was extracted into a private `flyway()` helper shared with `migrate()`. `info()` does not create the database — unreachable DBs surface as connection failures.
- New `TenantMigrationService` (`platform/tenant/service/`) maps Flyway `MigrationInfo` to DTOs. `status()` is fault-tolerant: any failure yields `state=UNAVAILABLE` so one broken tenant DB cannot fail the paginated tenant list. `migrations()` lets failures propagate — an operator asking for the list of a broken DB should see the error, not an empty list.
- `TenantMigrationStatus` fields: `lastMigrationId` (version), `lastMigration` (description), `lastMigratedAt`, `behindBy` (pending count), `appliedCount`, `totalCount`, `state` (`UP_TO_DATE`/`PENDING_MIGRATIONS`/`FAILED`/`UNAVAILABLE`).
- `TenantResponse` and `TenantCreatedResponse` gained a `migration` field; `TenantMapper` methods now take a `TenantMigrationStatus` parameter mapped via `@Mapping(source = "status")`.
- `TenantMigrationCatalog` (`common/.../migration/`) scans `classpath*:db/migration/tenant/*` via `PathMatchingResourcePatternResolver`, parses Flyway `V__`/`R__` filenames (underscores → dots in version, → spaces in description, matching `flyway_schema_history`), sorts by `MigrationVersion`, caches the result. No database involved.
- Catalog endpoint is `GET /platform/tenants/migrations` — the literal segment wins over `/{id}` in Spring MVC matching.
- New permission `tenant_migration:read` (`PlatformPermissions.TENANT_MIGRATION_READ` + `PlatformPermissionDefinitions`) guards both migration-read endpoints; SUPER_ADMIN receives it via bootstrap.
- Cost note: every tenant response (including each row of the paginated list) opens a Flyway `info()` connection to that tenant DB — N extra round-trips per page, acceptable for an admin dashboard.

## Files / components affected

- `common/infrastructure/persistence/migration/TenantMigrationRunner.java` — `info()` + `flyway()` refactor
- `common/infrastructure/persistence/migration/TenantMigrationCatalog.java` — new
- `platform/tenant/service/TenantMigrationService.java` — new (`status`, `migrations`, `catalog`)
- `platform/tenant/dto/res/MigrationCatalogEntry.java`, `TenantMigrationStatus.java`, `TenantMigrationResponse.java`, `enums/TenantMigrationState.java` — new
- `platform/tenant/dto/res/TenantResponse.java`, `TenantCreatedResponse.java`, `mapper/TenantMapper.java`, `service/TenantService.java`, `service/impl/TenantServiceImpl.java`, `controller/TenantController.java`
- `platform/rbac/PlatformPermissions.java`, `platform/rbac/definition/PlatformPermissionDefinitions.java` — `tenant_migration:read`

## Database / migration changes

- None (read-only Flyway `info()` against existing `flyway_schema_history` tables).

## Permissions / security changes

- New `tenant_migration:read` permission guards `GET /{id}/migrations` (was briefly `tenant:read`) and `GET /migrations` (catalog).

## Verification performed

- `./mvnw compile` clean (MapStruct parameter-source mapping accepted).
- Unit: `TenantMigrationServiceTest` (up-to-date/pending/failed/unavailable/list/propagation), `TenantMigrationCatalogTest` (classpath scan → V1–V4), `TenantServiceImplTest` updated + new delegation tests — all pass.
- IT: `TenantLifecycleIT` asserts embedded `migration.state=UP_TO_DATE`, `behindBy=0`, `lastMigrationId=4`, the 4-entry all-SUCCESS per-tenant list, and the 4-entry catalog — 4/4 pass on Testcontainers Postgres.

## Issues encountered

- Flyway 11 `MigrationType` is an interface (no `SQL` constant) — tests mock it.
- Mockito strict stubs required `lenient()` on the shared `MigrationInfo` fixture.

## Follow-up work

- If tenant counts grow, consider caching `status()` or an opt-in `?include=migration` flag for the list endpoint.

## Git commit

- (uncommitted at time of writing)
