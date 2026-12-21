---
name: add-platform-endpoint
description: Add a new REST resource under /api/v1/platform/... following this repo's per-feature pattern (entity, repository, mapper, DTOs, service, controller, permission wiring). Use when creating a new platform CRUD feature or endpoint.
---

# Add a platform endpoint

## 1. Pick a reference feature

Find the closest existing feature and copy its structure — do not invent a new layout:
- CRUD resource with pagination: `platform/tenant/` (TenantController/Service/Mapper/repository/dto) — the best full reference
- Auth-style flows: `platform/auth/`
- Read-only listing: `platform/rbac/` permission/role controllers

Feature package layout (all under `src/main/java/com/breezystall/platform/<feature>/`):
`controller/`, `service/`, `repository/`, `mapper/`, `dto/`, `entity/` — mirror the reference exactly.

## 2. Entity

- Extend `AuditableEntity` (adds `createdBy`/`updatedBy` UUIDs) or `BaseEntity` (timestamps only) from `common/infrastructure/persistence/entity/`. UUID id and `createdAt`/`updatedAt` are inherited — do not redeclare.
- Lombok annotations as on existing entities: `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor`, `@Table(name = "snake_case_table", uniqueConstraints = ..., indexes = ...)`.
- Every entity needs a Flyway migration in `src/main/resources/db/migration/master` (see the `add-flyway-migration` skill). `ddl-auto: validate` fails startup on mismatch.
- There is **no soft delete** — don't add `deleted` flags.

## 3. Repository

Plain `interface XxxRepository extends JpaRepository<Xxx, UUID>` in `<feature>/repository/`. No custom base classes.

## 4. Mapper

- `@Mapper(config = MapperConfiguration.class)` — `MapperConfiguration` (in `common/infrastructure/config/`) sets Spring component model and `unmappedTargetPolicy = ReportingPolicy.ERROR`, so every target field must be mapped or the build fails (use `@Mapping(ignore = ...)` or `@Named` helpers; see `TenantMapper` for a custom `Instant → LocalDateTime` conversion).
- Convention: `XxxMapper.toResponse(entity)` returning a response DTO.
- Generated impls land in `target/generated-sources/annotations/...` — read them when a compile error is unclear.

## 5. DTOs

- Request DTOs: records or classes with Jakarta validation annotations **with custom `message = "..."` strings** (see `platform/tenant/dto/CreateTenantRequest`). Controllers use `@Valid @RequestBody`.
- Response DTOs: `XxxResponse` records. Controllers return these **directly** — never wrap in `ApiResponse` (it exists in `common/shared/web/response/` but is unused).
- Void mutating endpoints: `@ResponseStatus(HttpStatus.NO_CONTENT)`.

## 6. Service

- Throw the `BaseException` hierarchy from `common/shared/exception/`, never build error bodies:
  - not found → `ResourceNotFoundException` (404)
  - duplicate → `DuplicateResourceException` (409)
  - business rule → `BusinessException`/`BadRequestException` (400)
  - `GlobalExceptionHandler` does the rest.
- Check the reference service for how existence/duplicate checks are done (repository `findBy...` + throw).
- Optional: annotate mutating methods with `@Audit(action, resource, description, entityId)` from `common/infrastructure/audit/`. Note: **no code uses `@Audit` yet** — if you add it, you are the first; the aspect writes to `platform_audit_logs` only for `UserType.PLATFORM` principals.

## 7. Controller

- `@RestController @RequestMapping(ApiPath.API_V1 + "/platform/<resource>s")` (the only constant in `ApiPath` is `API_V1 = "/api/v1"`; platform is written out literally — see `TenantController`).
- Every method: `@RequirePermission(PlatformPermissions.<CONST>)` + springdoc `@Operation(summary = ...)`; class-level `@Tag(name = ..., description = ...)`.
- Pagination for list endpoints: `@ModelAttribute PageRequestDto` → `PageableUtils.from(dto)` → repository returns `Page<T>` → `PageMapper.from(page)` returns `PageResponseDto<XxxResponse>` (both in `common/shared/util/` and `common/shared/web/pagination/`).

## 8. Wire the permission

- Add a `PermissionDefinition("resource_name", "action", "description")` to `PlatformPermissionDefinitions.ALL` (`platform/rbac/definition/`).
- Add the constant string to `PlatformPermissions` (`platform/rbac/`), format `"resource:action"` (e.g. `"platform_tenant:create"`).
- `PlatformPermissionBootstrap`/`PlatformRolePermissionBootstrap` seed and grant it to SUPER_ADMIN automatically on next startup — no data work needed.

## 9. Tests (required — see the `write-tests` skill)

1. Unit test the service: happy path, not-found → `ResourceNotFoundException`, duplicate → `DuplicateResourceException`, and any business rules. Mockito + AssertJ, no Spring context.
2. Integration test (`*IT`, Testcontainers Postgres via `AbstractPostgresIT`): call the endpoint with a platform JWT — once with a role that has the permission (expect success) and once without (expect 403). For list endpoints, assert the `PageResponseDto` envelope shape.
3. `./mvnw compile` — catches MapStruct unmapped-target errors.
4. If schema was added: an IT boot also validates Flyway + entity parity; `make run` against the dev DB additionally re-runs RBAC bootstrap, which inserts the new permission.
5. Verify auth manually if needed: login as super admin, check `GET /api/v1/platform/permissions` includes the new permission.
