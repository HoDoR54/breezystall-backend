# Agent Development Log Entry

- **Date:** 2026-12-23
- **Feature / task:** Platform dashboard summary endpoint + admin dashboard page
- **Agent / model:** Devin (SWE-2 Flash Medium)
- **Goal:** Replace the placeholder index route with a real dashboard: KPI cards, a "needs attention" panel, recent tenants, and an enquiries placeholder — backed by a single aggregate endpoint.

## Requirements / acceptance criteria

- Dashboard data comes from a dedicated backend endpoint (chosen over client-side aggregation of list APIs).
- Widgets: KPI stat cards, needs-attention items, recent tenants, enquiries (empty placeholder).
- No charts/trends or revenue widgets for now (payments not implemented; no time-series data).

## Implementation decisions

- New `platform/dashboard` package: read-only aggregate service over existing repositories — no entity or Flyway migration needed.
- `GET /api/v1/platform/dashboard/summary` returns `DashboardSummaryResponse` (Java records with nested types): tenant/user/subscription/catalog stats, flat `attention` item list, `recentTenants` (top 5 by `createdAt`), and `enquiries` (always `[]` until that module exists).
- Attention items cover three types: `TENANT_MIGRATION` (state != `UP_TO_DATE`, resolved live via `TenantMigrationService.status()` — one Flyway `info()` call per tenant DB, same cost profile as the tenant list), `SUBSCRIPTION_PAST_DUE`, and `SUBSCRIPTION_ENDING_SOON` (trial/period end within 7 days).
- Subscription status counts use a `GROUP BY` query (`countByStatusGrouped`) returning `Object[]` rows.
- New permission `platform_dashboard:read` — single gate for the aggregate (it spans tenant/user/subscription domains). SUPER_ADMIN picks it up via `PlatformPermissionBootstrap` on next startup.
- Tenant names on subscription attention items are resolved with one `findAllById` batch after collecting `tenantId`s.

## Files / components affected

- `platform/dashboard/{controller,service,service/impl,dto/res}/` — new module
- `platform/rbac/PlatformPermissions.java`, `rbac/definition/PlatformPermissionDefinitions.java` — new permission
- Repository additions: `TenantRepository` (`countByStatus`, `findTop5ByOrderByCreatedAtDesc`), `PlatformUserRepository` (`countByEnabledTrue`), `TenantSubscriptionRepository` (`findByStatusIn`, `countByStatusGrouped`), `PlanRepository`/`FeatureRepository` (`countByActiveTrue`)
- Tests: `DashboardServiceImplTest` (unit), `PlatformDashboardIT` (shape + 403/401)

## API / contract changes

- New endpoint `GET /api/v1/platform/dashboard/summary`, enveloped `{success, data, timestamp}` via `ResponseWrapperAdvice`. `byStatus` is an object keyed by `SubscriptionStatus` name (absent statuses omitted). `attention[].date` is an ISO instant or null; `migrationState` set only for `TENANT_MIGRATION`.

## Permissions / security changes

- New `platform_dashboard:read` permission; endpoint returns 403 without it, 401 unauthenticated.

## Verification performed

- `./mvnw compile` clean; `DashboardServiceImplTest` and `PlatformDashboardIT` pass (IT: 2 tests, Testcontainers).

## Issues encountered

- `BaseEntity.createdAt` is `Instant`, not `LocalDateTime` — `TenantResponse`'s `LocalDateTime` is a mapper conversion; the dashboard DTO uses `Instant` directly.

## Follow-up work

- Enquiries widget is a placeholder (`enquiries: []`) pending a contact/enquiry module.
- Migration attention scan costs one tenant-DB connection per tenant per dashboard load — fine at current scale; consider caching if tenant count grows.
- Frontend dashboard page lives in `breezystall-admin-dashboard` (`src/features/dashboard/`).

## Git commit

-
