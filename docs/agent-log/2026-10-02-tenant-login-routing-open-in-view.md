# 2026-10-02 - Tenant login routed to the master database (open-in-view pinned the connection)

## Summary
`POST /api/v1/tenant/auth/login` failed with PostgreSQL `42P01: relation "tenant_users" does not exist` even though the tenant database was migrated and the root user existed. The tenant query was executing on the **master** connection.

## Root cause
`spring.jpa.open-in-view` was left at its Boot default (`true`). One `EntityManager` — and the JDBC connection its Hibernate session had already acquired — stayed bound to the request thread for the whole call. Tenant login reads the master database first (`TenantLookupService.resolveActiveTenantBySlug`, no tenant context yet), which pinned the **master** connection. `TenantAuthServiceImpl` then set `TenantContextHolder` and called `TenantUserRepository.findByEmail`, but that query reused the already-held master connection, so `TenantRoutingDataSource.determineTargetDataSource()` was never consulted and the statement ran against the master DB.

Proof (PostgreSQL `log_line_prefix='%m [%p] db=%d '`, one login request):

```
[69] db=supply-chain-master-db  BEGIN READ ONLY
[69] db=supply-chain-master-db  select ... from tenants where slug='testing-2'
[69] db=supply-chain-master-db  COMMIT
[69] db=supply-chain-master-db  BEGIN READ ONLY
[69] db=supply-chain-master-db  ERROR: relation "tenant_users" does not exist
```

Same backend PID (69) for both transactions. A diagnostic `getConnection()` taken through the routing `DataSource` **after** the context was set opened a *different* backend (111) on `testing_2` and saw `tenant_users`, proving the routing DataSource and the tenant pool were correct all along.

Tenant provisioning was unaffected because `TenantRootUserWriter.write` uses `REQUIRES_NEW`, which suspends the caller's master transaction and therefore acquires a fresh, correctly routed connection.

## Changes
- `src/main/resources/application.yml`: `spring.jpa.open-in-view: false` (with a comment explaining why it must stay off).
- `src/main/java/com/supplychain/tenant/user/repository/TenantUserRepository.java`: `@EntityGraph(attributePaths = "role")` on `findByEmail`. With OSIV off there is no session left after the transactional service method returns, and login maps the user (including `role.name`) outside any transaction, so the lazy role proxy would fail with `LazyInitializationException`.
- `AGENTS.md`: recorded the `open-in-view` constraint next to the other multi-tenancy invariants.

## Not changed (deliberately)
- No Flyway/migration changes, no per-tenant EntityManager or DataSource, no hardcoded database names, no duplicate migrations, no manual `tenant_users` in another database.

## Verification performed
Against an isolated PostgreSQL 17 instance (the host could not reach the Docker-published port; see below):
- `./mvnw compile` passes.
- Create tenant → `Tenant database migrated` → `tenant_users` present in `testing_2` with the root user.
- `POST /api/v1/tenant/auth/login` → **200** with access token; PostgreSQL log shows the slug lookup on `supply-chain-master-db` (backend 138) and `tenant_users` / `tenant_role_permissions` on `testing_2` (backend 153) — different backends, correct databases.
- `GET /api/v1/tenant/auth/me`, `GET /api/v1/tenant/users` (JWT → tenant context → tenant DB) → 200.
- `POST /api/v1/tenant/users` → 200; duplicate email → 409; platform `/tenants`, `/roles`, `/permissions`, `/settings`, `/audits`, `/health` → 200.
- Suspend → login → 400, unsuspend → 200. Wrong password → 401 (no longer 500).
- A freshly created tenant (`verify-flow`) logged in successfully end to end.
- Temporary diagnostic logging (routing decisions, context state, `current_database()` through the repository's DataSource) was removed after the diagnosis.

## Issues encountered
- Environment, unrelated to the application: TCP payload from the host to Docker bridge containers is silently dropped (handshake succeeds, no response, nothing logged by Postgres). This breaks the app's connection to `supply-chain-postgres` on `localhost:5432` and needs root (`iptables`/`nftables` inspection) to diagnose. Worked around for verification by running PostgreSQL with `--network host` on port 5433 and pointing the app at `127.0.0.1:5433`.
- Pre-existing, untouched: `GET /api/v1/platform/users` returns 500 because no such controller exists and `GlobalExceptionHandler` maps `NoResourceFoundException` to 500.

## Follow-up work
- Consider failing loudly instead of silently querying the master database when tenant entities are touched without a tenant context (e.g. a guard in `TenantRoutingDataSource` or a repository-level check).
- Tenant `databaseName` values are unvalidated input into a JDBC URL and into `CREATE DATABASE`; the migration runner restricts it to a safe identifier, the datasource provider does not.

## Git commit
-