package com.breezystall.platform.dashboard.dto.res;

import com.breezystall.platform.tenant.enums.TenantMigrationState;
import com.breezystall.platform.tenant.enums.TenantStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Aggregate payload for the admin dashboard landing page.
 *
 * <p>Contains only operationally meaningful data: business KPIs with period
 * comparison, actionable attention items, and recent tenant activity.
 */
public record DashboardSummaryResponse(
        Kpis kpis,
        List<AttentionItem> attention,
        List<RecentTenant> recentTenants,
        List<MonthlyCount> tenantGrowth,
        List<WeekEndings> upcomingEndings
) {

    public record Kpis(
            long activeSubscriptions,
            long pastDueSubscriptions,
            long trialingSubscriptions,
            long activeTenants,
            long suspendedTenants,
            long newTenantsLast30Days,
            long newTenantsPrevious30Days
    ) {
    }

    public enum AttentionType {
        TENANT_MIGRATION,
        SUBSCRIPTION_PAST_DUE,
        SUBSCRIPTION_ENDING_SOON
    }

    public record AttentionItem(
            AttentionType type,
            UUID tenantId,
            String tenantName,
            String detail,
            TenantMigrationState migrationState,
            Instant date
    ) {
    }

    /** New tenants in one calendar month (UTC). {@code month} is formatted yyyy-MM. */
    public record MonthlyCount(String month, long count) {
    }

    /** Trials and billing periods ending in one 7-day window, counted from now. */
    public record WeekEndings(long trials, long billingPeriods) {
    }

    public record RecentTenant(
            UUID id,
            String name,
            String slug,
            TenantStatus status,
            Instant createdAt
    ) {
    }
}