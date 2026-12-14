# Agent Development Log Entry

- **Date:** 2026-12-14
- **Feature / task:** Tenant two-factor authentication (EMAIL + Google Authenticator) and platform mail settings with encrypted SMTP password
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Give SaaS-template tenant users opt-in 2FA and the mail infrastructure it needs, per `docs/tenant-two-factor-auth.md`. Password reset deliberately deferred.

## Requirements / acceptance criteria

- Per-user opt-in 2FA for tenant users; two channels: `EMAIL` (6-digit code) and `GOOGLE_AUTHENTICATOR` (TOTP).
- Enrollment via authenticated `setup`/`request`/`verify`; login challenge via unauthenticated `request`/`verify` with a short-lived `twoFactorToken`.
- `disable` requires password re-confirmation; switching an enabled method requires disable first.
- Platform admin manages SMTP via `GET/PUT /api/v1/platform/settings/mail`; password stored encrypted; log-fallback when unconfigured.

## Implementation decisions

- **Dual-mode endpoints**: `/two-factor/request` and `/verify` are `permitAll` in `TenantSecurityConfig` but the JWT filter still populates the principal when an access token is present — the controller branches on `principal != null` between `TenantTwoFactorService` (enrollment) and `TenantAuthServiceImpl` challenge methods. `setup`/`disable` stay authenticated.
- **Login challenge**: `login` returns `{requiresTwoFactor, twoFactorToken}` — a `purpose=two_factor` JWT (5 min, userId+tenantId claims only) that `extractPrincipal`/`extractAccessClaims` reject, so it cannot be replayed as an access token. Challenge methods resolve slug → tenant context → token → user with the same manual `TenantContextHolder` set/clear pattern as login (no single transaction).
- **Pending state needs no extra column**: `two_factor_method` + `totp_secret` are populated at `setup`, `two_factor_enabled` flips only on successful `verify`.
- **Email codes**: `tenant_two_factor_codes` (V3) — 6-digit SecureRandom, SHA-256 hashed, 10-min TTL, single-use, 5-attempt cap, previous codes bulk-expired on re-request.
- **Mail config caching**: mail is sent while a tenant context routes JPA to the tenant pool, where `platform_settings` does not exist — `MailConfigProvider` keeps a `volatile MailConfig` warmed by a `BootstrapTask` and reloaded on settings update. `SmtpEmailService` builds a fresh `JavaMailSenderImpl` per send (STARTTLS, 10s timeouts); unconfigured/disabled → delegates to `LoggingEmailService`.
- **Encryption**: `AppSecretCipher` AES-256-GCM, key = SHA-256(`APP_SECRETS_KEY`), `enc:v1:` prefix. `APP_SECRETS_KEY` added to `.env` (generated) and `.env.example`.

## Files / components affected

- Tenant migration `V3__tenant_user_two_factor.sql`; `TenantUser` + `TwoFactorMethod`; `TenantTwoFactorCode` entity/repo/service.
- `TotpService` (java-otp + commons-codec Base32, ±1 step); `JwtService.generateTwoFactorToken`/`extractTwoFactorClaims`; `JwtProperties.twoFactorTokenExpiration`.
- `TenantAuthController` +4 endpoints; `TenantAuthServiceImpl` challenge methods; `TenantTwoFactorService(Impl)`; `TenantUserRepository.findByIdWithRole` (eager role for out-of-transaction mapping).
- New `platform/mail` package: `MailConfig(Provider)`, `MailSettingKeys`, `MailSettingsService(Impl)`, DTOs, `PlatformMailSettingsController`, `SmtpEmailService`; `AppSecretCipher` in common; `LoggingEmailService` demoted to non-bean delegate.
- `spring-boot-starter-mail` added to pom.

## Database / migration changes

- Tenant V3: `two_factor_enabled`, `two_factor_method`, `totp_secret` on `tenant_users`; new `tenant_two_factor_codes` table.
- No master migration — mail settings reuse `platform_settings`.

## Permissions / security changes

- Reuses `platform_setting:read/update` for the mail endpoint; no new permissions.
- `APP_SECRETS_KEY` env var required to store the SMTP password (400 `MAIL_SECRETS_KEY_MISSING` otherwise).

## Verification performed

- `./mvnw test` — **80 tests, 0 failures**.
- New unit tests: `TotpServiceTest` (5), `AppSecretCipherTest` (6), `TenantTwoFactorServiceImplTest` (12), `TenantTwoFactorCodeServiceImplTest` (6), `MailSettingsServiceImplTest` (7), `JwtServiceTest` +3 two-factor-token cases.
- New ITs: `TenantTwoFactorIT` (5 — EMAIL enroll→challenge→verify with mocked `EmailService`, GA enroll→challenge→verify, disable password guard, already-enabled/setup-without-verify/wrong-code guards) and `PlatformMailSettingsIT` (2 — roundtrip with encrypted storage + password never echoed, anonymous rejected).
- `AbstractPostgresIT` now sets `APP_SECRETS_KEY` for tests.

## Known gaps / follow-ups

- Password reset not implemented (separate plan; `EmailService` is ready).
- `totp_secret` stored plaintext; no backup codes; no rate limit on TOTP guesses within the 5-min challenge token; no admin 2FA reset; no tenant-level require-2FA policy.
- No SMTP test-connection endpoint; mail password cannot be cleared via API.
