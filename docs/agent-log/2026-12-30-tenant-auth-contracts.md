# Agent Development Log Entry

- **Date:** 2026-12-30
- **Feature / task:** Tenant auth contract fixes for account/security UI
- **Agent / model:** Devin (SWE-2 Flash Medium)
- **Goal:** Prepare the tenant backend for the tenant app's account/security screens by fixing the password-reset link contract, exposing profile/security state on `/me`, and adding self-service password change.

## Requirements / acceptance criteria

- Password reset emails must produce a link the frontend can use without asking the user to re-enter the workspace slug.
- `/tenant/auth/me` must expose enough state for profile/security UI: `enabled`, `emailVerified`, `twoFactorEnabled`, `twoFactorMethod`.
- Authenticated tenant users need a self-service change-password endpoint that verifies the current password and invalidates sessions.

## Implementation decisions

- Reset links now include both `tenantSlug` and `token` query params, URL-encoded: `{APP_FRONTEND_URL}/reset-password?tenantSlug=...&token=...`. Dev mode still emails the raw token when `APP_FRONTEND_URL` is unset.
- `TenantAuthenticatedUserResponse` gained `enabled`, `emailVerified`, `twoFactorEnabled`, and `twoFactorMethod`; MapStruct maps them from `TenantUser` by name.
- Added `POST /api/v1/tenant/auth/change-password` (`TenantChangePasswordRequest`: `currentPassword`, `newPassword`). It is authenticated but not permission-gated or permitAll, so the tenant JWT chain requires a valid access token.
- Change password verifies the current password, updates the BCrypt hash via `TenantUserService.updatePassword`, then deletes all refresh tokens for the user. The current access token remains valid until expiry.

## Files / components affected

- `tenant/auth/dto/res/TenantAuthenticatedUserResponse.java`
- `tenant/auth/dto/req/TenantChangePasswordRequest.java` (new)
- `tenant/auth/controller/TenantAuthController.java`
- `tenant/auth/service/TenantAuthService.java`
- `tenant/auth/service/impl/TenantAuthServiceImpl.java`
- `tenant/user/service/TenantUserService.java`
- `tenant/user/service/impl/TenantUserServiceImpl.java`
- Tests: `TenantAuthRefreshIT`, `TenantPasswordResetIT`, `TenantChangePasswordIT` (new)
- `AGENTS.md` security notes

## Database / migration changes

- None.

## Permissions / security changes

- New authenticated endpoint `POST /tenant/auth/change-password`; wrong current password returns 401 `AUTH_INVALID_CURRENT_PASSWORD`.
- Password change revokes all tenant refresh tokens; old access tokens still work until natural expiry.
- `/tenant/auth/me` now exposes security state but never exposes `totpSecret`.

## Verification performed

- `./mvnw compile` — clean.
- `./mvnw test -Dtest=TenantChangePasswordIT,TenantPasswordResetIT,TenantAuthRefreshIT` — 6 tests, all passing (Testcontainers Postgres).

## Issues encountered

- `ResponseStatus` was initially imported from `org.springframework.http`; corrected to `org.springframework.web.bind.annotation.ResponseStatus`.

## Follow-up work

- Tenant app Phase 2: forgot/reset password pages, profile/security UI, 2FA enrollment/disable UI, change-password form.
- Decide whether profile name/email editing needs a separate self-service endpoint.

## Git commit

-
