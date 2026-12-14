# Agent Development Log Entry

- **Date:** 2026-12-14
- **Feature / task:** Tenant password reset — forgot/reset endpoints, hashed single-use tokens, session revocation
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Complete the auth-hardening set for the SaaS template: self-service password reset for tenant users, reusing the `EmailService` mail infrastructure built for 2FA.

## Requirements / acceptance criteria

- `POST /api/v1/tenant/auth/forgot-password` emails a reset token; always returns success so accounts cannot be enumerated.
- `POST /api/v1/tenant/auth/reset-password` redeems the token: sets the new password and revokes all refresh tokens.
- Tokens are random, stored hashed, short-lived, single-use.

## Implementation decisions

- **Tenant migration V4** creates `tenant_password_reset_tokens` (user_id FK, unique `token_hash`, `expires_at`, `used_at`) — mirrors `tenant_refresh_tokens` minus `revoked`.
- `TenantPasswordResetService.createForUser` generates a 32-byte URL-safe token (SHA-256 hashed via `TokenHashService`, 30-min TTL) and bulk-invalidates previous unused tokens (`used_at = now`) so only the newest link works.
- `resetPassword` runs as **one transaction**: token lookup (eager user via `@EntityGraph`) → validity check → `passwordEncoder.encode` + save → `markUsed` → `refreshTokenService.deleteAllForUser` (new method wrapping the repo's `deleteAllByUserId`). Atomicity matters: a mid-flow failure must not leave a changed password with live sessions.
- `forgot-password` resolves the tenant by slug (same `resolveActiveTenantBySlug` as login → 404 for unknown/inactive tenants, same as login), then `findByEmail` + `isEnabled` filter — missing/disabled users get the identical 200 with no email.
- Reset email body: `APP_FRONTEND_URL` set → `{url}/reset-password?token=...` link; unset → raw token (dev/log-fallback). `APP_FRONTEND_URL` added to `.env.example`.
- Both endpoints added to `TENANT_PUBLIC_ENDPOINTS`; password rules match `CreateTenantUserRequest` (@Size 8–255).
- `TenantRefreshTokenCleanupJob` renamed to `TenantAuthTokenCleanupJob` and extended to also clean `tenant_two_factor_codes` and `tenant_password_reset_tokens` — previously the 2FA-code cleanup existed but was never scheduled.

## Files / components affected

- `db/migration/tenant/V4__tenant_password_reset_tokens.sql`
- `tenant/auth/entity/TenantPasswordResetToken.java`, `repository/TenantPasswordResetTokenRepository.java`
- `tenant/auth/service/TenantPasswordResetService.java` (create/reset/cleanup)
- `tenant/auth/service/TenantAuthService(Impl)` — `forgotPassword`, `resetPassword` (manual `TenantContextHolder` like login)
- `tenant/auth/service/TenantRefreshTokenService` — `deleteAllForUser`
- `tenant/auth/dto/req/TenantForgotPasswordRequest.java`, `TenantResetPasswordRequest.java`
- `tenant/auth/controller/TenantAuthController` — `POST /forgot-password`, `POST /reset-password`
- `tenant/auth/security/TenantSecurityConfig` — both permitAll
- `tenant/auth/job/TenantAuthTokenCleanupJob.java` (renamed + extended)
- `.env.example` — `APP_FRONTEND_URL`

## Database / migration changes

- Tenant V4: `tenant_password_reset_tokens` table + indexes + FK. Verified applied by `TenantPasswordResetIT` provisioning.

## Permissions / security changes

- None — both endpoints are public by design (pre-auth); enumeration resistance comes from the uniform 200 + silent no-op.

## Verification performed

- `./mvnw test` — **87 tests, 0 failures**.
- New: `TenantPasswordResetServiceTest` (5 unit — hash storage, happy-path atomicity, unknown/used/expired token) and `TenantPasswordResetIT` (2 — full flow: unknown-email 200 + no email, token capture, old password 401, new password login, pre-reset refresh token revoked, token single-use; invalid token → 401).

## Known gaps / follow-ups

- Platform (master-DB) users have no reset flow.
- No rate limiting on `/forgot-password` (email-bombing a user is possible; each request invalidates the previous token).
- No password-reset audit event; consider `@Audit` or a dedicated log when this matters.
