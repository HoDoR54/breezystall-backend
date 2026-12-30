# Agent Development Log Entry

- **Date:** 2026-12-31
- **Feature / task:** Mandatory manual password reset on first login (platform admins + tenant users)
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Accounts created with an admin-issued temporary password must set a new password before any non-auth endpoint is usable.

## Requirements / acceptance criteria

- `must_change_password` flag on `platform_users` and `tenant_users`; set for admin-created/temporary-password accounts only.
- Flag surfaced in login response, `/me`, and the JWT (`mustChangePassword` claim).
- Flagged sessions can call only `/platform/auth/{me,change-password}` and `/tenant/auth/{me,change-password}`; everything else → 401.
- Any successful change-password or password-reset clears the flag and revokes refresh tokens.
- Self-service tenant signup (owner-chosen password) and bootstrap/system users are NOT flagged.

## Implementation decisions

- Enforcement lives in `JwtAuthenticationFilter` (claim check against an allowlist of auth paths) rather than per-endpoint checks — one place covers every current and future endpoint.
- `PlatformSecurityConfig` public auth endpoints narrowed from `/platform/auth/**` to `login|refresh|logout` so `/me` and `/change-password` actually require a token (previously permitAll made them anonymous-reachable, harmless but sloppy).
- `TenantSignupProvisioner.provision(request, mustChangePassword)` gained a flag param: `TenantSignupServiceImpl` passes `false` (self-signup), `DemoRequestServiceImpl.approve` passes `true` (admin-generated temp password).
- `TenantRootUserWriter.write(email, password)` (admin-created tenants) always flags; the 5-arg overload takes the flag explicitly.
- Both change-password services reject `newPassword == currentPassword` with `AUTH_PASSWORD_UNCHANGED` (400).
- Frontends: forced `/change-password` route inside `ProtectedRoute`; `ProtectedRoute` redirects flagged users there; on success the session is cleared (refresh tokens are revoked server-side) and the user re-logs in with `?passwordChanged=1` notice.

## Files / components affected

- Migrations: `db/migration/master/V11__platform_user_must_change_password.sql`, `db/migration/tenant/V6__tenant_user_must_change_password.sql`
- Entities: `PlatformUser`, `TenantUser`; responses: `PlatformUserResponse`, `TenantUserResponse`, `AuthenticatedUserResponse`, `TenantAuthenticatedUserResponse`
- Security: `UserPrincipal`, `JwtService`, `PlatformUserPrincipalMapper`, `TenantUserPrincipalMapper`, `JwtAuthenticationFilter`, `PlatformSecurityConfig`
- Platform auth: `ChangePasswordRequest` (new), `PlatformAuthService(Impl)`, `PlatformAuthController`, `PlatformUserService` (`updatePassword`)
- Tenant: `TenantUserServiceImpl`, `TenantRootUserWriter`, `TenantRootUserProvisioner`, `TenantSignupProvisioner(Impl)`, `TenantSignupServiceImpl`, `DemoRequestServiceImpl`, `TenantAuthServiceImpl`, `TenantPasswordResetService`
- Tests: `AbstractPostgresIT` helpers (`tenantAccessTokenAfterPasswordChange`, `platformAccessTokenAfterPasswordChange`), new `TenantMustChangePasswordIT` + `PlatformMustChangePasswordIT`, updated 8 existing ITs
- Frontends (separate repos): admin dashboard `features/auth/{api,hooks,ChangePasswordPage,LoginPage}`, `ProtectedRoute`, `router`; tenant app `features/auth/{api,errors,ForcePasswordChangePage}`, `ProtectedRoute`, `router`

## Database / migration changes

- Master V11: `platform_users.must_change_password BOOLEAN NOT NULL DEFAULT FALSE` (existing rows unflagged).
- Tenant V6: same column on `tenant_users`; applied per tenant DB — existing tenants need `POST /platform/tenants/{id}/migrate`.

## Permissions / security changes

- New authenticated endpoint `POST /api/v1/platform/auth/change-password` (no permission — self-service like `/me`).
- Flagged tokens are rejected with 401 before RBAC runs; `/me` + change-password remain reachable.

## Verification performed

- `./mvnw clean test-compile` clean; `./mvnw test` on 4 new/updated auth ITs (5 tests) + 8 affected ITs (23 tests) + 8 unit-test classes (69 tests) — all pass.
- Admin dashboard `npm run build` + `npm run lint` (lint failures are pre-existing in generated `ui/` primitives); tenant app `typecheck`/`lint`/`build` pass.

## Issues encountered

- Stale `target/classes` produced MapStruct impls with `interfaces: 0`, breaking the whole Spring context ("No qualifying bean PlatformUserMapper"). `./mvnw clean` fixed it — if ITs fail with missing mapper beans, clean first.

## Follow-up work

- Existing tenant DBs need the migrate endpoint run to pick up V6.
- Admin dashboard has no admin-initiated password reset for platform users (still true — only self-service change).

## Git commit

- (pending — uncommitted across breezystall-backend, breezystall-admin-dashboard, breezystall-tenant-app)
