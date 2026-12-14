# Agent Development Log Entry

- **Date:** 2026-12-14
- **Feature / task:** Define testing strategy and encode it in agent skills
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Give the repo a test plan (packages, usage, scope) and make test-writing part of the standard development workflow via skills.

## Requirements / acceptance criteria

- Document which test packages/libs to use and how
- Define test scope (what must be tested for which change types)
- Update skills so future development includes tests

## Implementation decisions (final)

- Stack: JUnit 5 + Mockito + AssertJ (already in `spring-boot-starter-test`); Spring Boot Test + Testcontainers `postgresql`/`junit-jupiter` (test scope, versions from Boot BOM). No other test libraries.
- Surefire includes `*IT`, so `make test` runs everything; no failsafe phase.
- `AbstractPostgresIT` (`src/test/java/com/supplychain/`): one shared `PostgreSQLContainer` per JVM started in a static block — NOT `@Container` per class, because the cached Spring context's Hikari pools would outlive a per-class container. `@DynamicPropertySource` sets both `spring.datasource.*` and `tenant.datasource.*` plus `JWT_SECRET`, `SUPER_ADMIN_PASSWORD`, `DB_*`, `MASTER_DB_NAME`.
- Tests written: `JwtServiceTest` (5 unit tests), `TenantLifecycleIT` (provision → tenant login → routed tenant call → suspend → `TENANT_NOT_ACTIVE` → unsuspend; security chains 401/403/health; duplicate database name → 409), `TenantUserSoftDeleteIT` (create → 409 duplicate → soft delete → 404 → recreate → 409 `TENANT_USER_EMAIL_ALREADY_EXISTS`).
- **Bugs found by the new tests and fixed:**
  1. `GlobalExceptionHandler` had no handler for Spring Security's `AccessDeniedException`/`AuthorizationDeniedException` thrown by the `@RequirePermission` interceptor — every permission-denied request returned 500 instead of 403. Added an explicit handler (`ACCESS_DENIED`, 403).
  2. `JwtService.generateRefreshToken` produced identical JWTs for logins within the same second (no `jti`), so a second login violated `uc_platform_refresh_tokens_token_hash` → 500. Added `.id(UUID.randomUUID())`.
- Tenant `databaseName` must match `[A-Za-z_][A-Za-z0-9_]*` — tests use `uniqueSuffix()` names.

## Files / components affected

- `pom.xml` (Testcontainers deps, surefire `*IT` includes)
- `src/test/java/com/supplychain/AbstractPostgresIT.java` (new)
- `src/test/java/com/supplychain/platform/tenant/TenantLifecycleIT.java` (new)
- `src/test/java/com/supplychain/tenant/user/TenantUserSoftDeleteIT.java` (new)
- `src/test/java/com/supplychain/common/infrastructure/security/jwt/JwtServiceTest.java` (new)
- `src/main/java/.../GlobalExceptionHandler.java` (AccessDeniedException → 403)
- `src/main/java/.../JwtService.java` (jti on refresh tokens)
- `.agents/skills/write-tests/SKILL.md` (new), `verify-build`, `add-platform-endpoint`, `add-tenant-endpoint`, `add-flyway-migration` (tests required)
- `AGENTS.md`

## Database / migration changes

- None in repo. Operationally: dev DB is `supply-chain-master-db` on the `supply-chain-postgres` container from `../supply-chain-ops-infra` (already provisioned, migrations V1–V6 applied).

## Permissions / security changes

- None.

## Verification performed

- `make test`: 9 tests, 0 failures (5 unit + 4 IT). ITs boot the full app on a Testcontainers `postgres:17`, run master Flyway, provision real tenant databases, and exercise tenant login/routing end to end.
- First IT run exposed the two production bugs listed above; both fixed and re-verified green.

## Issues encountered

- Resolved: `dev-postgres` stopped; `supply-chain-postgres` owns 5432. Note `dev-postgres` still exists (stopped) for the other projects that use it.
- Resolved: per-class `@Container` broke the second IT class (cached context → dead port); switched to a JVM-wide static container.

## Follow-up work

- Add ITs/unit tests for platform auth refresh/logout, RBAC endpoints, audit, and tenant user update flows as those areas change.
- Consider whether a suspended tenant's existing JWT should get a cleaner error than whatever `TenantFilter` currently produces (not yet asserted in tests).

## Git commit

- (pending)
