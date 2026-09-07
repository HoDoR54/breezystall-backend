# Agent Development Log Entry

- **Date:** 2026-09-07
- **Feature / task:** Platform Settings module (admin-managed key-value platform settings)
- **Agent / model:** opencode / zai-anthropic/glm-5.2
- **Goal:** Add a platform-level settings CRUD module (entity, service, API, RBAC, audit, Flyway migration) following existing project conventions, with no tenant-side logic.

## Requirements / acceptance criteria

- Persistent `platform_settings` table (key/value/metadata/timestamps)
- Service layer for reading and updating settings
- Admin REST endpoints under `/api/v1/platform/settings`
- Validation and authorization via `@RequirePermission` + RBAC permissions
- Flyway migration for the schema
- DTOs following project conventions (Jakarta validation, direct response returns)
- Audit logging via existing audit infrastructure
- Sensible handling of unconfigured settings
- Errors consistent with `BaseException` hierarchy / `GlobalExceptionHandler`

## Implementation decisions

- **Upsert instead of separate create/update**: settings are identified by a natural key in the URL (`PUT /{key}` creates or updates), so separate endpoints would force clients to track creation state; upsert is simpler and race-free. Delete is a separate `DELETE /{key}` (204).
- **Generic key-value store** (unique `key` VARCHAR(150), `value` TEXT, nullable `description`) so future settings (platform name, feature flags, defaults) need no schema changes.
- **First adoption of the `@Audit` annotation** (infrastructure existed but was unused): applied to `upsert` (with SpEL `entityId = "#result.id"`) and `deleteByKey` in the service impl. Aspect records success and failure to `platform_audit_logs`.
- Entity extends `AuditableEntity` (`created_by`/`updated_by` columns present, nullable — set manually per project convention, currently unset).
- Mapper uses `@Mapper(config = MapperConfiguration.class)` (documented convention; stricter than legacy `TenantMapper`).
- Unconfigured setting → `ResourceNotFoundException` (`PLATFORM_SETTING_NOT_FOUND`, 404), consistent with tenant lookups.
- Pagination via `PageableUtils.from()` + `PageMapper.from()`, matching the shared utils.

## Files / components affected

- `src/main/java/com/supplychain/platform/setting/entity/PlatformSetting.java` (new)
- `src/main/java/com/supplychain/platform/setting/repository/PlatformSettingRepository.java` (new)
- `src/main/java/com/supplychain/platform/setting/mapper/PlatformSettingMapper.java` (new)
- `src/main/java/com/supplychain/platform/setting/dto/req/UpsertPlatformSettingRequest.java` (new)
- `src/main/java/com/supplychain/platform/setting/dto/res/PlatformSettingResponse.java` (new)
- `src/main/java/com/supplychain/platform/setting/service/PlatformSettingService.java` (new)
- `src/main/java/com/supplychain/platform/setting/service/impl/PlatformSettingServiceImpl.java` (new)
- `src/main/java/com/supplychain/platform/setting/controller/PlatformSettingController.java` (new)
- `src/main/java/com/supplychain/platform/rbac/PlatformPermissions.java` (added SETTING_READ/UPDATE/DELETE constants)
- `src/main/java/com/supplychain/platform/rbac/definition/PlatformPermissionDefinitions.java` (added 3 definitions to ALL)

## Database / migration changes

- `src/main/resources/db/migration/master/V6__create_platform_settings.sql` — `platform_settings` table (`pk_platform_settings`, unique `uc_platform_settings_key`, `created_by`/`updated_by` nullable UUIDs, TEXT `value`), following V5 SQL style.

## Permissions / security changes

- New permissions: `platform_setting:read`, `platform_setting:update` (covers upsert), `platform_setting:delete`.
- Wired into `PlatformPermissionDefinitions.ALL` → `PlatformPermissionBootstrap` seeds them and `PlatformRolePermissionBootstrap` grants them to SUPER_ADMIN automatically on startup.

## Verification performed

- `./mvnw compile` clean (MapStruct strict unmapped-target policy passes).
- App startup against a fresh Postgres: Flyway applies V1–V6, Hibernate `ddl-auto: validate` passes.
- End-to-end HTTP tests with super-admin JWT: upsert (create + update same id), get by key, paginated list, 404 for missing key, 400 `VALIDATION_ERROR` for missing `value`, 401 without token, 204 delete, 404 on double delete.
- Confirmed new permissions seeded via `GET /api/v1/platform/permissions` and audit rows written (success and failure) via `GET /api/v1/platform/audits`.

## Issues encountered

- Dev Postgres (`dev-postgres` container) unreachable from the host: the Outline VPN tunnel (`outline-tun1`) routes Docker's `172.17.0.0/16` into the tunnel, so host→container connections are dropped. Worked around by verifying against a throwaway Postgres started with `--network host`; no changes made to the user's environment.

## Follow-up work

- Wire `createdBy`/`updatedBy` on `PlatformSetting` (and generally) once an auditor-aware helper exists.
- `PlatformSettingBootstrap` (`platform/setting/bootstrap/`) currently seeds one test setting (`platform.name` = "Wyne Supply Chain"); guarded by `existsByKey`, so it never overwrites admin changes on restart. Remove or extend when real defaults are decided.
- No tenant-level settings yet (intentionally out of scope).

## Git commit

- "feat: platform settings module"
