# Agent Development Log Entry

- **Date:** 2026-12-16
- **Feature / task:** CORS for browser clients + platform user management endpoints + API doc refresh
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Let the Vite dashboard (`localhost:5173`) call the API, expose platform user management, and document the platform surface for the admin dashboard.

## Requirements / acceptance criteria

- Whitelist `http://localhost:5173` for CORS.
- Platform user endpoints: list all, get by id, update (incl. role), delete, suspend.
- Rewrite `../breezystall-platform-admin-dashboard/BACKEND_API.md` covering user management, RBAC, and settings.

## Implementation decisions

- **CORS:** no config existed. Added `CorsConfig` (`common/infrastructure/security/config/`) exposing a `CorsConfigurationSource` bean for `/**`, and `.cors(Customizer.withDefaults())` on **all three** `SecurityFilterChain`s — required because preflight `OPTIONS` must be handled inside each chain before authorization. Origins from `APP_CORS_ALLOWED_ORIGINS` (comma-separated, default `http://localhost:5173`); credentials allowed.
  - `@Value` uses the env-var name directly (`APP_CORS_ALLOWED_ORIGINS`), matching `APP_FRONTEND_URL` convention — `@Value` does not apply Spring relaxed binding, so a hyphenated property name would not resolve from the env var.
- **Platform users:** extended the existing concrete `PlatformUserService` (no interface/impl split in this package) with `getAll`/`getByIdResponse`/`update`/`delete`/`suspend`; new `PlatformUserController` at `/api/v1/platform/users` mirrors `TenantUserController`/`TenantServiceImpl` patterns (`PageableUtils` + `PageMapper`, `PlatformUserResponse` with nested `RoleResponse`).
- New permissions `platform_user:{read,update,suspend,delete}` added to `PlatformPermissions` + `PlatformPermissionDefinitions.ALL` — seeded and auto-granted to SUPER_ADMIN by the existing bootstrap on next startup.
- Suspend = `enabled=false` + `PlatformRefreshTokenService.revokeAllByUser` (in-flight access token survives until expiry; refresh is dead). Delete = hard delete (platform entities have no soft delete) + same revocation.
- Update reuses the tenant-side rules: email uniqueness checked only when the email actually changes (`existsByEmail`, case-insensitive compare) → 409 `PLATFORM_USER_EMAIL_ALREADY_EXISTS`; `roleId` resolved via `PlatformRoleService.findById` → 404 `ROLE_NOT_FOUND`.
- `enabled` in `UpdatePlatformUserRequest` is a nullable `Boolean` — omitted means unchanged, so `PUT` doubles as the unsuspend path.
- No create endpoint and no password reset — platform users come only from `SUPER_ADMIN_*` env bootstrap.
- `BACKEND_API.md` rewritten for auth + RBAC + users + settings (generic `/platform/settings` CRUD and `/platform/settings/mail` SMTP), including error codes (`PLATFORM_USER_EMAIL_ALREADY_EXISTS`, `PLATFORM_SETTING_NOT_FOUND`, `MAIL_*`) and UI caveats (system roles 500, JWT permission staleness, mail.* keys shouldn't be edited via the generic settings API).

## Files / components affected

- `src/main/java/com/breezystall/common/infrastructure/security/config/CorsConfig.java` (new)
- `WebSecurityConfig`, `PlatformSecurityConfig`, `TenantSecurityConfig` (`.cors(...)`)
- `platform/user/`: `PlatformUserController` (new), `PlatformUserService` (extended), `PlatformUserMapper` (new), `dto/req/UpdatePlatformUserRequest`, `dto/res/PlatformUserResponse` (new)
- `platform/rbac/`: `PlatformPermissions`, `PlatformPermissionDefinitions` (4 new permissions)
- `src/test/java/com/breezystall/platform/user/service/PlatformUserServiceTest.java` (new, 7 tests)
- `.env.example` (`APP_CORS_ALLOWED_ORIGINS`)
- `AGENTS.md`; `../breezystall-platform-admin-dashboard/BACKEND_API.md` and its `AGENTS.md`

## Database / migration changes

- None — new permissions are seeded by `PlatformPermissionBootstrap`/`PlatformRolePermissionBootstrap` from code on startup.

## Permissions / security changes

- New `platform_user:{read,update,suspend,delete}` granted to SUPER_ADMIN automatically.
- CORS allows credentials from `localhost:5173` only (env-configurable).

## Verification performed

- `./mvnw compile` clean; `PlatformUserServiceTest` 7/7 passing.
- Live smoke test: `OPTIONS` preflight returns `Access-Control-Allow-Origin: http://localhost:5173`; super-admin login token contains `platform_user:*`; `GET /api/v1/platform/users` returns the seeded admin in `PageResponseDto` shape.

## Issues encountered

- First backend start accidentally ran against `dev-postgres` (wrong container) before `breezystall-postgres` was started; Flyway applied the same master migrations there — harmless but noted.
- Port 5432 conflict between `dev-postgres` and `breezystall-postgres`; resolved by stopping `dev-postgres`.
- Test compile failed: `id` is not on entity builders (inherited from `BaseEntity`) — set via `setId` after `build()`.

## Follow-up work

- IT coverage for `/platform/users` endpoints (permission granted/denied) still missing.
- No platform-user create/password-reset flow; suspend has no dedicated unsuspend endpoint (`PUT enabled:true` covers it).
- Dashboard: build users + settings screens per `BACKEND_API.md`.

## Git commit

-
