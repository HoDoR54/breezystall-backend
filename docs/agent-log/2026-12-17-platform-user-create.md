# Agent Development Log Entry

- **Date:** 2026-12-17
- **Feature / task:** Platform user create endpoint + admin dashboard create-user page
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Allow platform admins to create platform user accounts from the dashboard.

## Requirements / acceptance criteria

- `POST /api/v1/platform/users` guarded by a new `platform_user:create` permission.
- Request: `{firstName, lastName, email, password (min 8), roleId}`; response: `PlatformUserResponse` (200, wrapped by `ResponseWrapperAdvice`).
- Duplicate email → 409 `PLATFORM_USER_EMAIL_ALREADY_EXISTS`; bad role → 404 `ROLE_NOT_FOUND`.
- Frontend create page at `/users/new` with RHF + zod form.

## Implementation decisions

- Repurposed the existing internal `CreatePlatformUserRequest` record (used only by `PlatformUserBootstrap`) into the API DTO class, mirroring `CreateTenantUserRequest`. Bootstrap now passes plaintext `SUPER_ADMIN_PASSWORD` + `roleId` through the same `create` path — password encoding moved into the service.
- `PlatformUserService.create` now returns `PlatformUserResponse`, checks `existsByEmail`, resolves the role via `PlatformRoleService.findById`, BCrypt-encodes via injected `PasswordEncoder`, and sets `enabled=true`/`emailVerified=true` (no platform verification flow exists). Annotated with `@Audit(CREATE, PLATFORM_USER)`.
- New `PLATFORM_USER_CREATE` permission added to `PlatformPermissions` + `PlatformPermissionDefinitions.ALL`; seeded to SUPER_ADMIN by bootstrap on next startup.

## Files / components affected

- `platform/user/dto/req/CreatePlatformUserRequest.java` (record → validated class)
- `platform/user/service/PlatformUserService.java` (create rework + PasswordEncoder)
- `platform/user/controller/PlatformUserController.java` (POST endpoint)
- `platform/user/bootstrap/PlatformUserBootstrap.java` (uses new DTO)
- `platform/rbac/PlatformPermissions.java`, `platform/rbac/definition/PlatformPermissionDefinitions.java`
- `PlatformUserServiceTest` (+3 create tests)
- Dashboard: `features/users/{api,hooks}.ts`, `pages/CreateUserPage.tsx`, `pages/UsersPage.tsx` (New user button), `app/router.tsx`

## Database / migration changes

- None (permission row seeded by `PlatformPermissionBootstrap`, not Flyway).

## Permissions / security changes

- New permission `platform_user:create`; SUPER_ADMIN auto-granted on startup.

## Verification performed

- `./mvnw compile` clean; `PlatformUserServiceTest` 10/10 pass.
- Dashboard `npm run build` (tsc + vite) and eslint clean.
- Not yet exercised end-to-end against a running backend.
