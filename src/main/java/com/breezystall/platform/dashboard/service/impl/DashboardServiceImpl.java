package com.breezystall.platform.dashboard.service.impl;

import com.breezystall.platform.billing.entity.TenantSubscription;
import com.breezystall.platform.billing.enums.SubscriptionStatus;
import com.breezystall.platform.billing.repository.TenantSubscriptionRepository;
import com.breezystall.platform.dashboard.dto.res.DashboardSummaryResponse;
import com.breezystall.platform.dashboard.dto.res.DashboardSummaryResponse.AttentionItem;
import com.breezystall.platform.dashboard.dto.res.DashboardSummaryResponse.AttentionType;
import com.breezystall.platform.dashboard.service.DashboardService;
import com.breezystall.platform.tenant.dto.res.TenantMigrationStatus;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.enums.TenantMigrationState;
import com.breezystall.platform.tenant.enums.TenantStatus;
import com.breezystall.platform.tenant.repository.TenantRepository;
import com.breezystall.platform.tenant.service.TenantMigrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final int ENDING_SOON_DAYS = 7;
    private static final int TREND_DAYS = 30;
    private static final int GROWTH_MONTHS = 6;
    private static final int ENDING_WEEKS = 4;

    private final TenantRepository tenantRepository;
    private final TenantSubscriptionRepository tenantSubscriptionRepository;
    private final TenantMigrationService tenantMigrationService;


    @Override
    public DashboardSummaryResponse summary() {

        Map<SubscriptionStatus, Long> byStatus = subscriptionCountsByStatus();
        Instant now = Instant.now();
        Instant last30 = now.minus(TREND_DAYS, ChronoUnit.DAYS);
        Instant previous30 = now.minus(TREND_DAYS * 2L, ChronoUnit.DAYS);

        DashboardSummaryResponse.Kpis kpis = new DashboardSummaryResponse.Kpis(
                byStatus.getOrDefault(SubscriptionStatus.ACTIVE, 0L),
                byStatus.getOrDefault(SubscriptionStatus.PAST_DUE, 0L),
                byStatus.getOrDefault(SubscriptionStatus.TRIALING, 0L),
                tenantRepository.countByStatus(TenantStatus.ACTIVE),
                tenantRepository.countByStatus(TenantStatus.SUSPENDED),
                tenantRepository.countByCreatedAtGreaterThanEqual(last30),
                tenantRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(previous30, last30)
        );

        List<TenantSubscription> openSubscriptions =
                tenantSubscriptionRepository.findByStatusIn(List.of(
                        SubscriptionStatus.PAST_DUE,
                        SubscriptionStatus.TRIALING,
                        SubscriptionStatus.ACTIVE
                ));

        return new DashboardSummaryResponse(
                kpis,
                attentionItems(openSubscriptions),
                recentTenants(),
                tenantGrowth(),
                upcomingEndings(openSubscriptions, now)
        );
    }


    private Map<SubscriptionStatus, Long> subscriptionCountsByStatus() {

        Map<SubscriptionStatus, Long> byStatus = new EnumMap<>(SubscriptionStatus.class);
        for (Object[] row : tenantSubscriptionRepository.countByStatusGrouped()) {
            byStatus.put((SubscriptionStatus) row[0], (Long) row[1]);
        }
        return byStatus;
    }



    private List<AttentionItem> attentionItems(List<TenantSubscription> attentionWorthy) {

        List<Tenant> tenants = tenantRepository.findAll();
        List<AttentionItem> items = new ArrayList<>();

        // Tenant migration health — one Flyway info() call per tenant DB.
        for (Tenant tenant : tenants) {
            TenantMigrationStatus status =
                    tenantMigrationService.status(tenant.getDatabaseName());

            if (status.getState() == TenantMigrationState.UP_TO_DATE) {
                continue;
            }

            items.add(new AttentionItem(
                    AttentionType.TENANT_MIGRATION,
                    tenant.getId(),
                    tenant.getName(),
                    migrationDetail(status),
                    status.getState(),
                    null
            ));
        }

        Instant now = Instant.now();
        Instant horizon = now.plus(ENDING_SOON_DAYS, ChronoUnit.DAYS);

        List<AttentionItem> subscriptionItems = new ArrayList<>();

        for (TenantSubscription subscription : attentionWorthy) {
            if (subscription.getStatus() == SubscriptionStatus.PAST_DUE) {
                subscriptionItems.add(new AttentionItem(
                        AttentionType.SUBSCRIPTION_PAST_DUE,
                        subscription.getTenantId(),
                        null,
                        "Subscription is past due",
                        null,
                        null
                ));
                continue;
            }

            Instant end = endsAt(subscription);

            if (end == null || end.isBefore(now) || end.isAfter(horizon)) {
                continue;
            }

            subscriptionItems.add(new AttentionItem(
                    AttentionType.SUBSCRIPTION_ENDING_SOON,
                    subscription.getTenantId(),
                    null,
                    subscription.getStatus() == SubscriptionStatus.TRIALING
                            ? "Trial ends soon"
                            : "Billing period ends soon",
                    null,
                    end
            ));
        }

        List<UUID> tenantIds = subscriptionItems.stream()
                .map(AttentionItem::tenantId)
                .distinct()
                .toList();

        Map<UUID, Tenant> namedTenants = tenantRepository.findAllById(tenantIds)
                .stream()
                .collect(Collectors.toMap(Tenant::getId, Function.identity()));

        for (AttentionItem item : subscriptionItems) {
            Tenant tenant = namedTenants.get(item.tenantId());
            items.add(new AttentionItem(
                    item.type(),
                    item.tenantId(),
                    tenant == null ? "Unknown tenant" : tenant.getName(),
                    item.detail(),
                    item.migrationState(),
                    item.date()
            ));
        }

        items.sort(Comparator.comparingInt(DashboardServiceImpl::attentionPriority)
                .thenComparing(AttentionItem::tenantName, Comparator.nullsLast(String::compareToIgnoreCase)));

        return items;
    }


    private static Instant endsAt(TenantSubscription subscription) {
        return subscription.getStatus() == SubscriptionStatus.TRIALING
                ? subscription.getTrialEndsAt()
                : subscription.getCurrentPeriodEnd();
    }


    private List<DashboardSummaryResponse.MonthlyCount> tenantGrowth() {

        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        List<DashboardSummaryResponse.MonthlyCount> months = new ArrayList<>();

        for (int i = GROWTH_MONTHS - 1; i >= 0; i--) {
            YearMonth month = current.minusMonths(i);
            months.add(new DashboardSummaryResponse.MonthlyCount(
                    month.toString(),
                    tenantRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                            startOf(month), startOf(month.plusMonths(1)))
            ));
        }

        return months;
    }


    private static Instant startOf(YearMonth month) {
        return month.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }


    private List<DashboardSummaryResponse.WeekEndings> upcomingEndings(
            List<TenantSubscription> subscriptions, Instant now) {

        long[] trials = new long[ENDING_WEEKS];
        long[] billingPeriods = new long[ENDING_WEEKS];
        Instant horizon = now.plus(ENDING_WEEKS * 7L, ChronoUnit.DAYS);

        for (TenantSubscription subscription : subscriptions) {
            if (subscription.getStatus() == SubscriptionStatus.PAST_DUE) {
                continue;
            }

            Instant end = endsAt(subscription);
            if (end == null || end.isBefore(now) || !end.isBefore(horizon)) {
                continue;
            }

            int week = (int) (ChronoUnit.DAYS.between(now, end) / 7);
            if (subscription.getStatus() == SubscriptionStatus.TRIALING) {
                trials[week]++;
            } else {
                billingPeriods[week]++;
            }
        }

        List<DashboardSummaryResponse.WeekEndings> weeks = new ArrayList<>();
        for (int i = 0; i < ENDING_WEEKS; i++) {
            weeks.add(new DashboardSummaryResponse.WeekEndings(trials[i], billingPeriods[i]));
        }
        return weeks;
    }


    private static int attentionPriority(AttentionItem item) {
        return switch (item.type()) {
            case TENANT_MIGRATION -> item.migrationState() == TenantMigrationState.FAILED ? 0 : 1;
            case SUBSCRIPTION_PAST_DUE -> 2;
            case SUBSCRIPTION_ENDING_SOON -> 3;
        };
    }


    private List<DashboardSummaryResponse.RecentTenant> recentTenants() {

        return tenantRepository.findTop5ByOrderByCreatedAtDesc().stream()
                .map(tenant -> new DashboardSummaryResponse.RecentTenant(
                        tenant.getId(),
                        tenant.getName(),
                        tenant.getSlug(),
                        tenant.getStatus(),
                        tenant.getCreatedAt()
                ))
                .toList();
    }


    private static String migrationDetail(TenantMigrationStatus status) {

        return switch (status.getState()) {
            case FAILED -> "Tenant migration failed";
            case UNAVAILABLE -> "Tenant database unavailable";
            case PENDING_MIGRATIONS ->
                    status.getBehindBy() + " tenant migration(s) pending";
            case UP_TO_DATE -> "Tenant migrations up to date";
        };
    }
}