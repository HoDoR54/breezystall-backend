---
name: add-tenant-endpoint
description: Add a new REST resource under /api/v1/tenant/... following the multi-tenant pattern (tenant DB routing, soft delete handling, TenantPermissions, and tenant JWT security).
---

# Add a tenant endpoint

## 1. Pick a reference feature

- User management: `tenant/user/` (`TenantUserController`, `TenantUserServiceImpl`, `TenantUserRepository`, etc.)
- RBAC: `tenant/rbac/` (`TenantRole`, `TenantPermission`, etc.)

Feature package layout (under `src/main/java/com/breezystall/tenant/<feature>/`):
`controller/`, `service/`, `repository/`, `mapper/`, `dto/`, `entity/`

## 2. Multi-tenancy & Security

- Tenant endpoints live under `@RequestMapping(ApiPath.API_V1 + "/tenant/<resource>s")`.
- Covered by Security chain `@Order(3)` (JWT token carrying `tenantId` claim).
- The `TenantFilter` automatically resolves `tenantId` from JWT and sets `TenantContextHolder`.
- Authorization: `@RequirePermission(TenantPermissions.<CONST>)` backed by `tenant_permissions` table in the tenant DB.

## 3. Entity & Soft Delete

- Tenant entities use **soft delete**:
  - `private LocalDateTime deletedAt;`
  - Class annotation: `@SQLRestriction("deleted_at IS NULL")`
- **Important**: Soft-deleted rows still occupy unique database indexes. Any duplicate checks before inserting or updating MUST bypass the restriction (e.g. using a native query like `existsBy...IncludingDeleted` on the repository).

## 4. Migrations

- Migrations belong in `src/main/resources/db/migration/tenant/` (e.g. `V2__create_...sql`).
- These are run per-tenant via `TenantMigrationRunner`, not on master startup.

## 5. Tests (required — see the `write-tests` skill)

1. Unit test the service logic (Mockito + AssertJ): happy path, not-found, duplicate including the soft-delete-bypass check, business rules.
2. Integration test (`*IT`, Testcontainers Postgres via `AbstractPostgresIT`): provision a tenant (API or service), log in via `/api/v1/tenant/auth/login`, call the endpoint with the tenant JWT — this exercises tenant DB routing, which unit tests cannot. Assert the permission-denied case (403) too.
3. `./mvnw compile` to catch MapStruct mapping errors.
4. `./mvnw test` / `./mvnw verify` for the focused tests.
