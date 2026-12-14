# Tenant Two-Factor Authentication — Implementation Plan

Date: 2026-12-14
Status: implemented (steps 1–6 done, tests green — password reset is a separate follow-up)

## Scope

Per-user, opt-in two-factor authentication for **tenant users only**
(`/api/v1/tenant/auth/**`). Platform (master DB) users are out of scope.
Two channels: `EMAIL` (6-digit code via SMTP) and `GOOGLE_AUTHENTICATOR`
(TOTP via authenticator app). Login itself stays unchanged — 2FA is an
account setting managed through dedicated endpoints.

## Data model (tenant migration V3)

`tenant_users` additions:

| column              | type          | notes                                          |
|---------------------|---------------|------------------------------------------------|
| `two_factor_enabled`| boolean       | NOT NULL DEFAULT FALSE                        |
| `two_factor_method` | varchar(30)   | nullable; `EMAIL` or `GOOGLE_AUTHENTICATOR`    |
| `totp_secret`       | varchar(64)   | nullable; Base32 TOTP secret, GA only          |

New table `tenant_two_factor_codes` (email channel only — GA codes are
verified against the TOTP secret directly):

| column         | type          | notes                                   |
|----------------|---------------|-----------------------------------------|
| `id`           | uuid PK       |                                         |
| `user_id`      | uuid FK       | → tenant_users, indexed                |
| `code_hash`    | varchar(255)  | SHA-256 of the 6-digit code, unique     |
| `expires_at`   | timestamp     | ~10 minutes                             |
| `used_at`      | timestamp     | null until consumed                     |
| `attempt_count`| int           | capped (5) to blunt brute force         |
| audit columns  |               | created_at/updated_at via BaseEntity    |

Pending enrollment needs no extra state: `setup` writes `two_factor_method`
(+ `totp_secret` for GA) while `two_factor_enabled` stays false; `verify`
flips it on.

## Endpoints

All under `/api/v1/tenant/auth/`.

### Enrollment — authenticated (normal access token)

| method | path                  | body                                        | result |
|--------|-----------------------|---------------------------------------------|--------|
| POST   | `/two-factor/setup`   | `{type: "EMAIL"\|"GOOGLE_AUTHENTICATOR"}`   | GA: `{secret, otpAuthUri}`; EMAIL: 204. Overwrites pending state only — switching an enabled method requires disable first. |
| POST   | `/two-factor/request` | —                                           | EMAIL: generates + emails code. GA: 400 (no request step). |
| POST   | `/two-factor/verify`  | `{type, code}`                              | 204 on success — activates `two_factor_enabled` + method. |
| POST   | `/two-factor/disable` | `{password}`                                | 204; password re-confirm required; clears method + totp_secret. |

### Login challenge — unauthenticated (`twoFactorToken` only)

| method | path                          | body                                                        | result |
|--------|-------------------------------|--------------------------------------------------------------|--------|
| POST   | `/login`                      | existing + response gains `requiresTwoFactor`, `twoFactorToken` when enabled | |
| POST   | `/two-factor/request`         | `{tenantSlug, twoFactorToken}`                               | EMAIL: sends code. GA: 204 no-op (client prompts for app code). |
| POST   | `/two-factor/verify`          | `{tenantSlug, twoFactorToken, code}`                         | real token pair (same `TenantLoginResponse` as login). |

`request`/`verify` are dual-mode: authenticated callers use the bearer
token (enrollment); unauthenticated callers pass `twoFactorToken`.

`twoFactorToken`: short-lived JWT (`purpose=two_factor`, ~5 min,
`security.jwt.two-factor-token-expiration`), carries userId + tenantId +
`enrolling` flag. Cannot be replayed as an access token.

## Security details

- Codes: 6 digits, `SecureRandom`, stored SHA-256 hashed, single-use,
  10-minute expiry, max 5 verify attempts per code.
- `disable` requires the account password — a stolen access token alone
  must not strip the second factor.
- `verify`/`request`/`forgot`-style endpoints are permitAll in
  `TenantSecurityConfig` only where unauthenticated access is required;
  enrollment endpoints stay authenticated.
- Login response for 2FA accounts: `accessToken`/`refreshToken`/`user`
  are null; `requiresTwoFactor=true` + `twoFactorToken` set.

## Email / SMTP settings (platform side)

- `EmailService` interface (`common/infrastructure/mail`) with two impls:
  - `SmtpEmailService` — active when platform mail settings are configured;
    builds `JavaMailSenderImpl` from DB settings (host, port, username,
    password, from-address).
  - `LoggingEmailService` — fallback when unconfigured or SMTP send fails
    validation; logs recipient/subject/body (incl. codes) at WARN so dev
    works with zero mail infra.
- SMTP password stored **encrypted** in `platform_settings` (key from
  `APP_SECRETS_KEY` env); never returned by the API — write-only field.
- Platform endpoints (permission `platform_setting:update` / `:read`,
  already seeded):
  - `GET /api/v1/platform/settings/mail` — non-secret config + `configured` flag
  - `PUT /api/v1/platform/settings/mail` — upsert host/port/username/password/from
- Mail settings are read per-send (or cached with invalidation on PUT) —
  `JavaMailSender` is NOT built at startup from these values.

## Services / components

- `TotpService` (`common/infrastructure/security/totp`) — secret gen,
  otpauth URI, verify ±1 step (java-otp + commons-codec Base32).
- `TenantTwoFactorService` — setup/request/verify/disable (enrollment, tx OK:
  context set by filter).
- Login-challenge verify lives in `TenantAuthServiceImpl.verifyTwoFactor`
  (no surrounding tx — manual `TenantContextHolder`, same as login/refresh).
- `TenantTwoFactorCodeService` + entity/repo — code lifecycle.
- `TenantPasswordReset…` — NOT in this plan (separate follow-up; reset tokens
  will reuse `tenant_two_factor_codes`-style hashing pattern).

## Tests

- Unit: `TotpServiceTest`, `TenantTwoFactorServiceImplTest` (setup/enable/
  disable guards), code service (hash/expiry/attempt cap).
- IT `TenantTwoFactorIT`: GA enroll→login→verify; EMAIL enroll (mock
  `EmailService`, capture code)→login→verify; wrong code → 401; disable
  wrong password → 401; method switch guard.
- IT for mail settings endpoint: PUT/GET roundtrip, password never echoed.

## Step order (one approval each)

1. Tenant migration V3 (this doc's data model)
2. Domain core: entities, repositories, TotpService, code service
3. Endpoints: setup/request/verify/disable + login challenge + JWT purpose
4. Mail: EmailService + platform settings endpoint + encryption
5. Tests: unit + ITs above
6. Docs: AGENTS.md known-gaps update + agent-log entry
