# Agent Development Log Entry

- **Date:** 2026-12-21
- **Feature / task:** Sync role permissions endpoint
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Let the admin dashboard replace a role's permission set in one call instead of N grant/revoke requests.

## Requirements / acceptance criteria

- Update role page needs to read and write the full permission set for a role.
- Existing endpoints only supported per-permission grant/revoke.

## Implementation decisions

- New `PUT /api/v1/platform/roles/{id}/permissions` accepting `{permissionIds: [...]}`; replaces the role's permission set transactionally (revoke missing, grant new) and returns the resulting `resource:action` keys. Empty/null list revokes everything.
- Guarded by `platform_role:manage_permissions` (same as the other permission-management endpoints) — deliberately separate from `platform_role:update` so role editors can't escalate privileges through the update endpoint.
- Unknown permission ids → 400 `INVALID_PERMISSION_IDS` via `BadRequestException`.
- Audited as `SYNC` on `PLATFORM_ROLE_PERMISSION` (on both controller and service, matching the existing grant/revoke double-`@Audit` pattern).

## Files / components affected

- `platform/rbac/dto/req/UpdateRolePermissionsRequest.java` (new)
- `platform/rbac/repository/PlatformRolePermissionRepository.java` — added `findByRoleId`
- `platform/rbac/service/PlatformRolePermissionService.java` — added `syncPermissions`
- `platform/rbac/controller/PlatformRoleController.java` — added `PUT /{id}/permissions`
- `src/test/.../PlatformRolePermissionServiceTest.java` (new)

## API / contract changes

- New endpoint `PUT /api/v1/platform/roles/{id}/permissions` → `DataResponseDto<Set<String>>` of `resource:action` keys; 400 `INVALID_PERMISSION_IDS` on unknown ids; 403 without `platform_role:manage_permissions`.

## Permissions / security changes

- Sync endpoint uses existing `platform_role:manage_permissions`; no new permission seeded.
- `@RequirePermission` now accepts `String[]` (ALL must be granted; single-string usages unchanged). `POST /roles` requires `platform_role:create` + `platform_role:manage_permissions`; `PUT /roles/{id}` requires `platform_role:update` + `platform_role:manage_permissions` — closes the hole where `role:create` alone could grant permissions via `permissionIds`.

## Verification performed

- `./mvnw compile` clean; `PlatformRolePermissionServiceTest` (4 cases: grant+revoke diff, empty list, null list, invalid id) passes.

## Issues encountered

- None.

## Follow-up work

- None — create/update now require `manage_permissions` too.

## Git commit

-
