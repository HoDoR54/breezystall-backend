# 2026-10-01 - Tenant User Management with RBAC

## Summary
Implemented tenant-side user management with RBAC, adding tenant user CRUD/management components and supporting infrastructure changes. Work aligned with existing platform patterns while respecting multi-tenant isolation (tenant DB routing via JWT tenantId).

## Rationale
Enable per-tenant administration of users with permission-based authorization (`tenant_user:*`), consistent with platform RBAC model and existing web/validation conventions.

## Changes
- Common: `TenantMigrationException`, adjustments to `TenantMigrationRunner` (tenant DB migration handling)
- Common/platform tenant lookup: `TenantLookupService` (common) and `TenantLookupServiceImpl` (platform) updates
- Shared web: `ResponseWrapperAdvice` adjustments
- Platform: `TenantServiceImpl` updates related to tenant provisioning/lookup
- Tenant auth: `TenantAuthController`, `TenantLoginRequest` updates

## Verification
- Code compiles (`./mvnw compile`)
- Follows project conventions (MapStruct, soft delete with `deletedAt`/`SQLRestriction`, permission strings, DTOs + controller/service/repo layering)

## Notes
Commit: 0bc50c7
