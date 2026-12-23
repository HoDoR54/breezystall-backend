# Agent Development Log Entry

- **Date:** 2026-12-23
- **Feature / task:** Landing page CMS — backend endpoints, admin dashboard wiring, landing consumption
- **Agent / model:** Devin (SWE-2 Flash)
- **Goal:** Move editable landing page content (hero, feature cards, how-it-works steps, plan bullets, FAQs) out of hardcoded frontend files into the platform backend, editable from the admin dashboard.

## Requirements / acceptance criteria

- Public GET-only endpoints under `/api/v1/public/`: `home` (headline, headlineAccent, subheadline, desktop/mobile screenshot URLs), `features`, `how-it-works`, `plans`, `faqs` — all ordered by `sort_order` where applicable.
- Admin CRUD + `PUT /{resource}/order` (`{ids: [...]}`) under `/api/v1/platform/cms/` for features, steps, faqs, plan-items; `GET`/`PUT /home` singleton (PUT is multipart, uploads screenshots straight to R2 via `FileUploadService`, deletes replaced objects).
- Screenshot aspect-ratio validation (desktop ~16:9, mobile ~9:19, ±5%) — backend via `ImageIO`, frontend via `naturalWidth/Height` before submit.
- Plan website bullets live in `cms_plan_items` referencing the composite `(plan_id, feature_id)` of `plan_features` so wholesale plan PUTs don't orphan them; billing stays the entitlement truth, CMS owns presentation only.
- `plans.is_recommended` boolean; only one plan may be recommended (`PlanRepository.clearRecommendedExcept`).
- Dashboard: replace stub Content Management tabs (Banners/About Us/Announcements) with Hero, Feature Cards, How It Works, Plan Bullets, FAQs.
- Landing: fetch all five public endpoints, keep hardcoded copy as fallback when the API is unreachable.

## Implementation decisions

- New master Flyway migration `V9__create_cms_tables.sql`: `cms_home` (singleton), `cms_features`, `cms_steps`, `cms_faqs`, `cms_plan_items`, plus `plans.is_recommended`. Seeds copy matching the previously hardcoded landing text.
- Public access via a new `securityMatcher("/api/v1/public/**")` chain in `WebSecurityConfig` (GET permitAll, other methods denied); `TenantFilter.shouldNotFilter` skips the prefix.
- Permissions `cms:{read,create,update,delete}` added to `PlatformPermissions`/`PlatformPermissionDefinitions`.
- Admin dashboard: new `src/features/cms/` module; shared `OrderedItemsManager` + `ItemFormDialog` for the three ordered collections (reorder via up/down arrows calling the bulk order endpoint — no dnd dependency). Plan bullets page is per-plan with a feature picker limited to that plan's `plan_features`.
- `isRecommended` checkbox added to the billing `PlanForm`; plans table shows a "Recommended" badge.
- Landing (`cacheComponents: true`): `src/lib/cms.ts` exposes `'use cache'` getters with `cacheLife({stale:60, revalidate:300, expire:600})` — expire kept under the 15-minute presigned-URL TTL. `next.config.ts` gained `images.remotePatterns` wildcard for R2 hosts. `page.tsx` fetches all five in parallel; each section falls back to its previous hardcoded content on null.

## Files / components affected

- Backend: `platform/cms/**` (entities, repositories, DTOs, services, `PlatformCms*`/`PublicCmsController`), `WebSecurityConfig`, `TenantFilter`, billing `Plan*` files, `PlatformPermissions`, `PlatformPermissionDefinitions`, `V9__create_cms_tables.sql`.
- Dashboard: `src/features/cms/**`, `features/billing/{api.ts,columns.tsx,components/PlanForm.tsx}`, `app/router.tsx`, `app/routePrefetch.ts`, `components/navigation/navigation.ts`; deleted `src/features/content/` stubs.
- Landing: `src/lib/cms.ts`, `src/app/page.tsx`, `components/landing/{hero,hero-visual,features,how-it-works,pricing,faq}.tsx`, `next.config.ts`.

## Database / migration changes

- Master V9: `cms_home`, `cms_features`, `cms_steps`, `cms_faqs`, `cms_plan_items` (FK to `plan_features(plan_id, feature_id)`), `plans.is_recommended`; seeds landing copy.

## Permissions / security changes

- New `cms:*` platform permissions; public chain permits GET only on `/api/v1/public/**`.

## Verification performed

- `./mvnw test` — all unit tests + `PlatformCmsIT` (5 tests) green; fixed stale `TenantLifecycleIT` assertions (tenant catalog is now V5, not V4 — pre-existing failure from the file-upload commit).
- Dashboard `npm run build` (tsc + vite) and eslint on touched dirs — clean.
- Landing `npm run lint`, `tsc --noEmit`, `next build` — clean; `/` prerenders static (revalidate 5m, expire 10m).

## Issues encountered

- IDE-compiled stale `.class` files with "Unresolved compilation problems" broke surefire runs — fixed by `clean` rebuild; watch for Eclipse/VS Code Java writing into `target/`.
- Mockito strict stubbing required `lenient()` on shared stubs in new service tests.
- `TenantLifecycleIT` hardcoded tenant migration count 4 → updated to 5 (V5 tenant file permission landed earlier without updating the test).

## Git commit

- (uncommitted at time of writing)
