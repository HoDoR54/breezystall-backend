---
name: write-tests
description: Testing conventions for this repo — JUnit 5 + Mockito + AssertJ + Spring Boot Test + Testcontainers PostgreSQL. Use when adding or changing tests, or when a feature change requires tests.
---

# Write tests

## Stack (already on the classpath)

- `spring-boot-starter-test` (test scope) brings JUnit 5, Mockito, AssertJ, Spring Test.
- Add when integration tests land: `org.testcontainers:postgresql` + `org.testcontainers:junit-jupiter` (test scope). Docker must be available (`docker info`).
- No other test libs. No `@MockBean` — Spring Boot 3.5 uses `@MockitoBean`. No PowerMock, no DBUnit, no `@Sql` fixtures — seed via repositories/services or API calls inside the test.

## Layout

Mirror `src/main/java` under `src/test/java`:

```
src/test/java/com/supplychain/
  common/infrastructure/security/jwt/JwtServiceTest.java
  platform/tenant/service/impl/TenantServiceImplTest.java
  platform/tenant/TenantLifecycleIT.java        # *IT = integration test
  tenant/user/TenantUserFlowIT.java
```

- `*Test` — plain unit tests (no Spring context).
- `*IT` — `@SpringBootTest` integration tests extending `AbstractPostgresIT` (`src/test/java/com/supplychain/`). Surefire is configured to include `*IT`, so `make test` / `./mvnw test` runs everything — there is no separate failsafe phase.

## Integration test base class

`AbstractPostgresIT` already exists — extend it, don't re-create the wiring:

- One shared `PostgreSQLContainer` (`postgres:17`) per test JVM, started in a static block. **Do not** use `@Testcontainers`/`@Container` on a per-class field: the Spring context and its Hikari pools are cached across IT classes, so a per-class container leaves later classes pointing at a dead port.
- `@DynamicPropertySource` sets both `spring.datasource.*` and `tenant.datasource.*` (tenant pools are built from the latter) plus `JWT_SECRET`, `SUPER_ADMIN_PASSWORD`, and the `DB_*`/`MASTER_DB_NAME` placeholders.
- Helpers: `platformAccessToken()` (bootstrapped super admin), `createTenant(name, email, dbName, token)` (returns the `data` node incl. `slug` and `rootUser.temporaryPassword`), `tenantAccessToken(slug, email, password)`, `postForData(...)`, `exchange(method, path, body, token)`, `uniqueSuffix()`.
- Master Flyway + `BootstrapRunner` (RBAC, super admin `hponetaukyou@gmail.com` / `it-super-admin-password`) run at context startup.
- Response envelopes: non-paginated 2xx → `DataResponseDto` (`body.data`); lists → `PageResponseDto` (`body.data` array + `pageMetadata`); errors → `ErrorResponse` (`errorCode`, `path`). Assert on `errorCode` for precision.
- Tenant `databaseName` must match `[A-Za-z_][A-Za-z0-9_]*` (no hyphens) — `TenantMigrationRunner.requireSafeIdentifier`. Use `uniqueSuffix()` for names/emails/db names; all IT classes share one container and one master DB.

## Unit tests (default for service/mapper/util changes)

- Instantiate the class directly or `@ExtendWith(MockitoExtension.class)` + `@Mock` repositories/collaborators + `@InjectMocks`.
- Assert with AssertJ (`assertThat(...)`), never JUnit asserts.
- Cover: happy path, not-found → `ResourceNotFoundException`, duplicate → `DuplicateResourceException`, validation/business rules. Don't test getters/setters, Lombok, or MapStruct internals.
- Mappers: a few representative mappings are enough; `unmappedTargetPolicy = ERROR` already guarantees field coverage at compile time.

## Integration tests (extend `AbstractPostgresIT` — see above)

Priority coverage already in place: `TenantLifecycleIT` (provision → login → route → suspend → unsuspend, security chains, duplicate db name) and `TenantUserSoftDeleteIT` (soft-delete 409/404 contract). Add ITs for each new endpoint's authz + happy path, and for any change to routing, JWT, tenancy, or security.

## What requires tests

| Change | Required tests |
|---|---|
| New platform/tenant endpoint | Unit test for service logic + IT covering authz (permission granted/denied) and the happy path |
| Service logic change (rules, duplicates, state transitions) | Unit tests for each rule |
| Flyway migration / entity change | IT must boot cleanly (validates entity↔migration parity — `ddl-auto` is `none`, nothing else checks this) |
| Security/routing/jwt/tenant-context change | IT mandatory — unit tests cannot catch routing bugs |
| Mapper/DTO-only change | Compile check is enough (`ReportingPolicy.ERROR`) |
| Docs/config-comment only | None |

## Rules

- Tests must not depend on `../supply-chain-ops-infra` or the dev Postgres container — Testcontainers is self-contained. The infra compose stack is for `make run` only.
- Never run tests against `supply-chain-master-db` (the dev database).
- All IT classes share one container and one cached Spring context — no shared mutable state between tests; use `uniqueSuffix()` for every tenant/db/user name you create.
- If Docker is unavailable, unit tests still run; ITs should fail loudly, not silently skip, unless the user says otherwise.
- Keep tests deterministic: no `Thread.sleep`, no reliance on token expiry timing (inject short expirations via test properties if needed).
