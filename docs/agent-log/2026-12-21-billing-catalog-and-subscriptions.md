# Agent Development Log Entry

- **Date:** 2026-12-21
- **Feature / task:** Billing catalog — features, plans, plan prices/features, tenant subscriptions (payments deferred)
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Build the subscription/billing data model and platform admin APIs first; MMQR payments come later (merchant application in progress, ~1 month).

## Requirements / acceptance criteria

- ERD approved with user: `plans`, `features`, `plan_features`, `plan_prices`, `tenant_subscriptions` — all master DB.
- Features: flags + optional `limit_value`/`config` jsonb on the join; monthly + yearly prices (BIGINT MMK); trials supported; no tenant-side feature enforcement yet.
- Starter feature catalog seeded from already-implemented tenant capabilities + ANALYTICS.
- Full platform CRUD + subscription lifecycle endpoints with RBAC permissions.

## Implementation decisions

- Single `com.scm.platform.billing` package (entity/repository/service/controller/dto/mapper/enums) — the five tables are one cohesive module.
- Entities use plain UUID columns (`planId`, `featureId`, `tenantId`, `planPriceId`) rather than JPA associations — matches the codebase's relation-free entity style; services resolve related rows explicitly.
- `plan_features.config` is `Map<String,Object>` with `@JdbcTypeCode(SqlTypes.JSON)` on the jsonb column (same pattern as `PlatformAuditLog.metadata` but typed).
- `tenant_subscriptions` keeps history rows; at most one open status (PENDING/TRIALING/ACTIVE/PAST_DUE) per tenant enforced in the service. Creating with `trialDays>0` (request override or plan default) → TRIALING + `trial_ends_at`; otherwise PENDING. `PUT .../status` to ACTIVE/PAST_DUE lazily sets the first billing period (now → +1 month/+1 year by price interval) and `started_at`; CANCELED/EXPIRED set `ended_at`.
- `POST .../cancel` defaults to `cancel_at_period_end=true`; `{immediate:true}` ends now.
- Plan PUT replaces `plan_prices`/`plan_features` wholesale — implemented as `@Modifying` bulk deletes, NOT derived `deleteByPlanId`: Hibernate flushes queued entity deletes *after* inserts, so delete-then-reinsert of the same `(plan_id, interval)` hit `uc_plan_prices_plan_interval`. Bulk DML runs in call order.
- Slug auto-generated from name (same regex as tenants) when not provided; feature `code` normalized to UPPER_SNAKE.
- In-use deletes (feature in plan_features, plan in subscriptions) throw `BusinessException` → 400 `*_IN_USE`, matching the `TENANT_ROLE_IN_USE` convention.
- New permissions `plan:{create,read,update,delete}`, `feature:{create,read,update,delete}`, `subscription:{read,create,update}` added to `PlatformPermissions` + `PlatformPermissionDefinitions.ALL` (auto-seeded to SUPER_ADMIN).

## Files / components affected

- `db/migration/master/V7__create_billing_tables.sql` (5 tables + feature seed)
- `platform/billing/**` — 5 entities, 2 enums, 5 repositories, 3 mappers, 6 request + 5 response DTOs, 3 services + impls, 3 controllers
- `platform/rbac/PlatformPermissions.java`, `platform/rbac/definition/PlatformPermissionDefinitions.java`
- Tests: `FeatureServiceImplTest`, `PlanServiceImplTest`, `SubscriptionServiceImplTest`, `PlatformBillingIT`
- `AGENTS.md` (module list, billing bullet, known gaps)

## Database / migration changes

- Master Flyway V7: `features`, `plans`, `plan_prices`, `plan_features`, `tenant_subscriptions` + indexes/FKs. Feature seed rows use fixed UUIDs (`...0301`–`...0305`).

## Permissions / security changes

- 11 new platform permissions (see above); all platform-chain endpoints, no new security chain needed.

## Verification performed

- `./mvnw compile` + `test-compile` clean.
- Unit tests: 20/20 pass across the three new service test classes.
- `PlatformBillingIT` (Testcontainers): 4/4 pass — seeded catalog, feature CRUD + 409, plan CRUD with nested prices/features + slug generation + update-replace + delete, subscription lifecycle (trial → duplicate 409 → activate period → cancel-at-end → immediate cancel → plan delete blocked), permission denied (403) + unauthenticated (401).
- Full `./mvnw test` suite passes (all `com.scm.*` tests; `com.supplychain.*` surefire reports in `target/` are stale from a pre-rename run).

## Issues encountered

- MapStruct multi-source ambiguity (`id`, `planId`, `status`, timestamps) — fixed with explicit `source` on every target in `SubscriptionMapper`/`PlanMapper.toFeatureResponse`.
- Derived `deleteByPlanId` + reinsert unique violation (see decisions).
- Discovered pre-existing limitation: `platform_audit_logs.description` VARCHAR(255) overflows when `AuditAspect` appends long exception messages on failure — audit insert fails (swallowed, request unaffected). Logged in AGENTS.md known gaps.

## Follow-up work

- MMQR integration once merchant account arrives: `payment.*`/`mmqr.*` platform settings (mirror mail pattern), `billing_invoices` table, QR payload generation (EMVCo TLV), tenant self-serve billing endpoints, manual-reconciliation admin path.
- Dashboard: `/settings/payment-credentials`, `/subscriptions`, `/plans`, `/features` stub pages need real UI.
- Feature enforcement on tenant requests (needs master-DB access pattern under tenant context).
- Add-on/feature-override model (deferred by user).

## Git commit

-
