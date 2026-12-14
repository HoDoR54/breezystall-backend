# AGENTS.md

Spring Boot 3.5 / Java 21 backend (Maven, `./mvnw`). Multi-tenant supply chain ops platform on PostgreSQL with master/tenant database split.

## Commands

- Run app: `make run` (or `./mvnw spring-boot:run`) — requires `.env` (copy from `.env.example`; loaded via spring-dotenv)
- Seed DB: `make db-seed` (runs app with `--seed`; `SeederRunner` is an `ApplicationRunner` gated on the `seed` option). Note: bootstrap tasks (RBAC, super admin) run on **every** startup via `BootstrapRunner` on `ApplicationReadyEvent` — seeding with `--seed` is separate.
- Tests: `make test` (`./mvnw test`) runs unit `*Test` and integration `*IT` classes — ITs use a shared Testcontainers Postgres (see `write-tests` skill and `AbstractPostgresIT`); they need Docker but never touch the dev DB. Dev DB: `supply-chain-master-db` on the `supply-chain-postgres` container from `../supply-chain-ops-infra/docker-compose.yml` (localhost:5432).
- Compile check: `./mvnw compile`

## Architecture

- Base package `com.supplychain`, entrypoint `SupplyChainOpsApplication` (`@EnableScheduling`). Modules: `common` (shared infra + shared web/exception/util), `platform` (master-DB APIs: auth, rbac, tenant, user, audit), `health`, and `tenant` (tenant-side code: `rbac`, `user`, `auth`, `provisioning`).
- **Multi-tenancy**: a single `@Primary` `TenantRoutingDataSource` (extends `AbstractRoutingDataSource`) is the only Spring `DataSource`; JPA auto-config builds one EMF/TransactionManager on it. `determineTargetDataSource()` is overridden: if `TenantContextHolder.getContext() == null` → platform (master) datasource, else `TenantDataSourceProvider` builds/caches a per-tenant Hikari pool (`ConcurrentHashMap<UUID, HikariDataSource>`, JDBC URL from `tenant.datasource.*` + tenant's `databaseName`).
- **Tenant context is resolved from the JWT `tenantId` claim, not an HTTP header.** `TenantFilter` (skips `/api/v1/auth/**` and `/api/v1/platform/**`) calls `TenantResolver` → `TenantLookupService` (impl in `platform/tenant/adapter/`) which loads the `Tenant` from the master DB, rejects non-ACTIVE tenants, and sets `TenantContextHolder` (ThreadLocal, cleared in `finally`). Platform requests run with no context → master DB.
- **No separate repository/EMF packages for tenant DB** — routing is per-connection via the ThreadLocal. Adding tenant-DB entities requires the request to carry a tenant JWT; master-DB repositories work only because platform paths skip the tenant filter.
- **Three security chains**: `@Order(1)` public (swagger/`/health`), `@Order(2)` `/api/v1/platform/**` (JWT + `DaoAuthenticationProvider`), `@Order(3)` `/api/v1/tenant/**` (JWT only, no `UserDetailsService` — credentials live in per-tenant DBs). A path matching **no** chain runs with no `SecurityContext`, so any new URL prefix needs its own chain.
- **Login cannot be wrapped in one transaction** (`TenantAuthServiceImpl`): the first statement must read the master DB to turn a slug into a database name, and a transaction opened before the context exists binds the master connection. It sets/clears `TenantContextHolder` manually instead.
- **`spring.jpa.open-in-view` must stay `false`.** With it on, one EntityManager and the JDBC connection its Hibernate session already holds live for the whole request: the master lookup at the start of login pins the *master* connection, so the later tenant query reuses it and routing is never re-evaluated — it fails with `relation "tenant_users" does not exist` even though `determineTargetDataSource()` would have returned the tenant pool. Turning it off means each transaction resolves the routing DataSource at `getConnection()` time. Because there is then no session left after a service method returns, entities returned out of a transaction must be fully fetched: `TenantUserRepository.findByEmail` carries `@EntityGraph(attributePaths = "role")` for the login path, which maps the user outside a transaction.

## Persistence

- Flyway: master migrations in `src/main/resources/db/migration/master` (V1–V6, run by Spring at startup); tenant migrations in `db/migration/tenant` are applied **per tenant database** by `TenantMigrationRunner`, invoked from `TenantServiceImpl.create` — not by Spring. Each tenant DB keeps its own `flyway_schema_history`. The runner `CREATE DATABASE`s first if absent and opens connections via `DriverManager` (never the routing `DataSource`, which would resolve to master).
- **`ddl-auto: none`.** A single routing EMF validates against the master DB at startup, where tenant tables do not exist, so `validate` cannot be used while tenant entities exist. Entity/migration drift is no longer caught at startup — check it by hand.
- `BaseEntity` (`common/infrastructure/persistence/entity/`): UUID id (`GenerationType.UUID`), `createdAt`/`updatedAt` via JPA auditing. `AuditableEntity` adds `createdBy`/`updatedBy` UUIDs (set manually — no `@CreatedBy` auditor wired).
- **Soft delete exists on tenant entities only.** Each carries `deletedAt` + `@SQLRestriction("deleted_at IS NULL")`, so deleted rows read as 404. Consequence: a soft-deleted row still occupies its unique index, so duplicate detection must bypass the restriction (`TenantUserRepository.existsByEmailIncludingDeleted`, a native query) or the insert fails as a 500 rather than a 409. Master/platform entities have no soft delete.
- MapStruct mappers: `@Mapper(config = MapperConfiguration.class)` with `unmappedTargetPolicy = ReportingPolicy.ERROR` — unmapped target fields fail the build. Component model is Spring.
- Lombok + MapStruct processor order in `pom.xml` (Lombok → `lombok-mapstruct-binding` → MapStruct) — don't reorder.
- `org.postgresql` is `runtime` scoped, so the driver class cannot be named in Java source.

## Security

- Three `SecurityFilterChain`s: `@Order(1)` public chain (`/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`, `/health` — permitAll); `@Order(2)` platform chain matching `/api/v1/platform/**` (stateless, JWT, permitAll on `/api/v1/platform/auth/**`); `@Order(3)` tenant chain matching `/api/v1/tenant/**` (stateless, JWT only, permitAll on `/api/v1/tenant/auth/login|refresh|logout` and the dual-mode `/api/v1/tenant/auth/two-factor/request|verify`).
- Authorization is a custom `@RequirePermission("resource:action")` annotation (method + type), enforced by an interceptor in `MethodSecurityConfig`. Authorities are **permission strings**, not `ROLE_*`. No `@PreAuthorize`.
- Permission strings are split by scope: `PlatformPermissions` (`platform_role:read`, `tenant:read`, …) are backed by `platform_permissions` rows in the master DB; `TenantPermissions` (`tenant_user:read`, …) are backed by `tenant_permissions` rows inside each tenant DB.
- JWT via jjwt: access token carries `purpose=access`, `email`, `roleId`, `tenantId`, `type`, `enabled`, `permissions`; refresh tokens are stored **SHA-256 hashed** and carry a `jti` (without it, same-second logins collide on the unique `token_hash` index). Platform tokens live in `platform_refresh_tokens` (cleaned daily 03:00 by `RefreshTokenCleanupJob`); tenant tokens live in `tenant_refresh_tokens` inside each tenant DB — login/refresh/logout take a `tenantSlug` so the service can set `TenantContextHolder` manually (same pattern as login, no single transaction), and `TenantRefreshTokenCleanupJob` iterates all tenants nightly at 03:30.
- Super admin bootstrap: `PlatformUserBootstrap` runs every startup and reads `SUPER_ADMIN_EMAIL` (defaults to `hponetaukyou@gmail.com` when unset) and `SUPER_ADMIN_PASSWORD`. RBAC bootstrap (`PlatformRoleBootstrap`, `PlatformPermissionBootstrap`, `PlatformRolePermissionBootstrap`) seeds roles/permissions from `PlatformPermissionDefinitions`.
- **Tenant two-factor auth** is opt-in per user (`tenant_users.two_factor_enabled/method/totp_secret`, tenant migration V3; codes in `tenant_two_factor_codes`). Endpoints under `/api/v1/tenant/auth/two-factor/`: `setup`/`disable` require an access token; `request`/`verify` are permitAll **and** dual-mode — the JWT filter still populates the principal when an access token is present, so the same endpoint serves enrollment (authenticated) and the login challenge (unauthenticated, `tenantSlug`+`twoFactorToken` in the body). Login returns `{requiresTwoFactor, twoFactorToken}` instead of tokens when 2FA is on; the two-factor JWT has `purpose=two_factor`, userId+tenantId claims only, 5-min expiry, and is rejected by `extractPrincipal`/`extractAccessClaims`.
- **Outbound email** goes through `EmailService` (single bean `SmtpEmailService`): sends via SMTP when `mail.*` platform settings are enabled, otherwise delegates to `LoggingEmailService` (logs the full message — 2FA codes readable in dev logs). Settings live in `platform_settings` keys (`mail.enabled`, `mail.smtp.*`, `mail.from`), editable via `GET/PUT /api/v1/platform/settings/mail` (`platform_setting:read/update`); the SMTP password is stored AES-256-GCM encrypted (`enc:v1:` prefix) via `AppSecretCipher` keyed by `APP_SECRETS_KEY`. **`MailConfigProvider` caches the resolved config in memory** — mail is sent while a tenant context routes JPA to the tenant pool, where `platform_settings` does not exist; the cache is warmed by a `BootstrapTask` and reloaded on settings update.

## Web conventions

- URL prefix `/api/v1` (`ApiPath.API_V1`); platform routes `/api/v1/platform/...`. `GET /health` is public and uses plain `JdbcTemplate` (no actuator).
- Controllers return DTOs directly (records / `XxxResponse`). `ResponseWrapperAdvice` (`common/shared/web/response/`) then wraps non-paginated `/api/v1` 2xx bodies into `DataResponseDto` (`{success, message, data, timestamp}` — same four fields as `ApiResponse`, `message` omitted when null); paginated `PageResponseDto`, `ApiResponse`, `ErrorResponse`, null and binary bodies are passed through unwrapped. Void mutations use `@ResponseStatus(NO_CONTENT)`.
- Pagination: `@ModelAttribute PageRequestDto` (page=0, size≤100, default sort `createdAt` DESC) → `PageableUtils.from()`; responses via `PageMapper.from(Page)` → `PageResponseDto` (`{success, message, data, timestamp, pageMetadata{page, size, totalElements, totalPages, first, last, empty}}`).
- Errors: `GlobalExceptionHandler` (`common/shared/web/exception/`) maps the `BaseException` hierarchy (`ResourceNotFoundException`→404, `DuplicateResourceException`→409, `UnauthorizedException`→401, `ForbiddenException`→403, `BusinessException`/`BadRequestException`→400, validation→400 `VALIDATION_ERROR` with `validationErrors` map) to `ErrorResponse` (`errorCode`, `path`, optional `validationErrors`). Throw these, don't build error bodies manually.
- Validation: Jakarta annotations with custom messages on request DTOs; `@Valid @RequestBody` in controllers.
- `RequestIdFilter` propagates `X-Request-Id` into MDC (`[%X{requestId}]` in log pattern) and the response header.

## Auditing

- `@Audit(action, resource, description, entityId)` on service/controller methods; `AuditAspect` records success/failure without breaking the request. Dispatches by `UserPrincipal.type` to `AuditRecorder` implementations (only `PlatformAuditRecorder` exists, `REQUIRES_NEW`, writes `platform_audit_logs` with `jsonb` metadata). `entityId` supports SpEL (`#result`, args). Exposed at `/api/v1/platform/audits` (`AUDIT_READ`), including `/request/{requestId}`.

## Agent tooling

- Skills live in `.agents/skills/` (with `.opencode/skill/` symlinked for backwards compatibility). Gemini Agent discovers them automatically:
  - `add-platform-endpoint` — new REST resource under `/api/v1/platform/...` (entity → repository → mapper → DTOs → service → controller → permission wiring)
  - `add-tenant-endpoint` — new REST resource under `/api/v1/tenant/...` (tenant DB routing, soft delete handling, TenantPermissions, and tenant JWT security)
  - `add-flyway-migration` — Flyway schema migration for master or tenant DBs, and entity parity
  - `write-tests` — testing stack and conventions (unit vs `*IT` integration tests, Testcontainers base class, what requires tests)
  - `verify-build` — standard verification workflow (`./mvnw compile`, MapStruct/Lombok failure diagnosis, startup validation, running tests)
  - `typesafe-ai` — TypeSafe System One / Jev typed judgments (routing, ranking, extraction, verification); load when a feature needs LLM-based semantic decisions, and read the live docs it links to
- Meaningful agent-assisted work is logged in `docs/agent-log/` (see its README). This file holds current project knowledge; the log holds history.

## Known gaps

- `POST /api/v1/platform/tenants/{id}/migrate` re-runs `TenantMigrationRunner` for an existing tenant DB (Flyway-idempotent). Tenant DBs created before a new tenant migration existed can be brought current this way; there is still no bulk "migrate all tenants" path.
- Tenant provisioning compensates on failure: `TenantServiceImpl.create` drops the tenant database only if it did not exist before provisioning (`TenantMigrationRunner.databaseExists`/`dropDatabase`, `DROP DATABASE ... WITH (FORCE)`).
- `.opencode/skill` is a tracked symlink to `.agents/skills/` kept for backwards compatibility — intentional, not dead weight.
- Test suite is young: unit tests for JWT/TOTP/secrets/2FA/mail-settings/refresh-token/role services plus ITs covering tenant lifecycle, soft-delete, refresh rotation/logout, role CRUD, the full 2FA flows (`TenantTwoFactorIT`, with `EmailService` mocked to capture codes), and mail settings (`PlatformMailSettingsIT`). Coverage of platform auth/RBAC/audit endpoints is still missing — see the `write-tests` skill for what each new change requires.
- Password reset is **not implemented** — no `tenant_password_reset_tokens` table, no forgot/reset endpoints. `EmailService` is ready for it.
- 2FA gaps: `totp_secret` is stored plaintext (encryption-at-rest not wired); no backup codes; no per-user/IP rate limiting on `/two-factor/verify` beyond the 5-attempt cap on emailed codes (TOTP guesses are unlimited within the token's 5-min life); no admin-side 2FA reset; no tenant-level "require 2FA" policy.
- Mail gaps: no SMTP test-connection endpoint (bad config surfaces only as send failures in logs); `MailConfigProvider.reload()` keeps the previous config if the DB read fails (deliberate); password can be set but never cleared via the API (delete the `mail.smtp.password` setting directly).
- Suspending a tenant evicts its Hikari pool (`TenantServiceImpl.suspend` → `TenantDataSourceProvider.evict`); in-flight requests on that pool may error, and the pool lazily recreates on unsuspend.
- The root user's temporary password is returned once, in `rootUser.temporaryPassword` of the tenant creation response (`TenantCreatedResponse`); it is not stored anywhere in clear text.
- `TenantRefreshToken` has no soft delete (mirrors the platform entity; rows are revoked or removed by the cleanup job).
