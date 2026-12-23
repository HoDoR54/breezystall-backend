package com.breezystall.platform.dashboard.service.impl;

import com.breezystall.platform.billing.entity.TenantSubscription;
import com.breezystall.platform.billing.enums.SubscriptionStatus;
import com.breezystall.platform.billing.repository.TenantSubscriptionRepository;
import com.breezystall.platform.dashboard.dto.res.DashboardSummaryResponse;
import com.breezystall.platform.dashboard.dto.res.DashboardSummaryResponse.AttentionItem;
import com.breezystall.platform.dashboard.dto.res.DashboardSummaryResponse.AttentionType;
import com.breezystall.platform.tenant.dto.res.TenantMigrationStatus;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.enums.TenantMigrationState;
import com.breezystall.platform.tenant.enums.TenantStatus;
import com.breezystall.platform.tenant.repository.TenantRepository;
import com.breezystall.platform.tenant.service.TenantMigrationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantSubscriptionRepository tenantSubscriptionRepository;

    @Mock
    private TenantMigrationService tenantMigrationService;

    @InjectMocks
    private DashboardServiceImpl dashboardService;


    @Test
    void summary_aggregatesOperationalKpisAndRecentTenants() {

        Tenant recent = tenant(UUID.randomUUID(), "Newest School", "tenant_newest");
        recent.setStatus(TenantStatus.ACTIVE);
        recent.setCreatedAt(Instant.now());

        when(tenantSubscriptionRepository.countByStatusGrouped()).thenReturn(List.of(
                new Object[]{SubscriptionStatus.ACTIVE, 2L},
                new Object[]{SubscriptionStatus.TRIALING, 1L},
                new Object[]{SubscriptionStatus.PAST_DUE, 1L}
        ));
        when(tenantRepository.countByStatus(TenantStatus.ACTIVE)).thenReturn(2L);
        when(tenantRepository.countByStatus(TenantStatus.SUSPENDED)).thenReturn(1L);
        when(tenantRepository.countByCreatedAtGreaterThanEqual(any(Instant.class))).thenReturn(3L);
        when(tenantRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(Instant.class), any(Instant.class)))
                .thenReturn(2L);
        when(tenantRepository.findAll()).thenReturn(List.of());
        when(tenantSubscriptionRepository.findByStatusIn(anyCollection()))
                .thenReturn(List.of());
        when(tenantRepository.findTop5ByOrderByCreatedAtDesc())
                .thenReturn(List.of(recent));

        DashboardSummaryResponse summary = dashboardService.summary();

        assertThat(summary.kpis().activeSubscriptions()).isEqualTo(2);
        assertThat(summary.kpis().pastDueSubscriptions()).isEqualTo(1);
        assertThat(summary.kpis().trialingSubscriptions()).isEqualTo(1);
        assertThat(summary.kpis().activeTenants()).isEqualTo(2);
        assertThat(summary.kpis().suspendedTenants()).isEqualTo(1);
        assertThat(summary.kpis().newTenantsLast30Days()).isEqualTo(3);
        assertThat(summary.kpis().newTenantsPrevious30Days()).isEqualTo(2);

        assertThat(summary.attention()).isEmpty();
        assertThat(summary.recentTenants()).hasSize(1);
        assertThat(summary.recentTenants().get(0).name()).isEqualTo("Newest School");
    }


    @Test
    void summary_flagsMigrationAndSubscriptionAttention() {

        UUID tenantAId = UUID.randomUUID();
        UUID tenantBId = UUID.randomUUID();

        Tenant tenantA = tenant(tenantAId, "Alpha School", "tenant_alpha");
        Tenant tenantB = tenant(tenantBId, "Beta School", "tenant_beta");

        TenantSubscription pastDue = subscription(
                tenantAId, SubscriptionStatus.PAST_DUE, null, null);
        TenantSubscription trialEnding = subscription(
                tenantBId, SubscriptionStatus.TRIALING,
                Instant.now().plus(3, ChronoUnit.DAYS), null);
        TenantSubscription trialFarOut = subscription(
                tenantBId, SubscriptionStatus.TRIALING,
                Instant.now().plus(30, ChronoUnit.DAYS), null);
        TenantSubscription periodEnding = subscription(
                tenantAId, SubscriptionStatus.ACTIVE, null,
                Instant.now().plus(5, ChronoUnit.DAYS));

        when(tenantSubscriptionRepository.countByStatusGrouped()).thenReturn(List.of());
        when(tenantRepository.countByStatus(any(TenantStatus.class))).thenReturn(0L);
        when(tenantRepository.countByCreatedAtGreaterThanEqual(any(Instant.class))).thenReturn(0L);
        when(tenantRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(Instant.class), any(Instant.class)))
                .thenReturn(0L);
        when(tenantRepository.findAll()).thenReturn(List.of(tenantA, tenantB));
        when(tenantMigrationService.status("tenant_alpha"))
                .thenReturn(migrationStatus(TenantMigrationState.PENDING_MIGRATIONS, 2));
        when(tenantMigrationService.status("tenant_beta"))
                .thenReturn(migrationStatus(TenantMigrationState.UP_TO_DATE, 0));
        when(tenantSubscriptionRepository.findByStatusIn(anyCollection()))
                .thenReturn(List.of(pastDue, trialEnding, trialFarOut, periodEnding));
        when(tenantRepository.findAllById(any()))
                .thenReturn(List.of(tenantA, tenantB));
        when(tenantRepository.findTop5ByOrderByCreatedAtDesc())
                .thenReturn(List.of());

        DashboardSummaryResponse summary = dashboardService.summary();

        List<AttentionItem> attention = summary.attention();
        assertThat(attention).hasSize(4);

        AttentionItem migration = attention.stream()
                .filter(i -> i.type() == AttentionType.TENANT_MIGRATION)
                .findFirst().orElseThrow();
        assertThat(migration.tenantId()).isEqualTo(tenantAId);
        assertThat(migration.tenantName()).isEqualTo("Alpha School");
        assertThat(migration.migrationState())
                .isEqualTo(TenantMigrationState.PENDING_MIGRATIONS);
        assertThat(migration.detail()).contains("2");

        assertThat(attention).anySatisfy(i -> {
            assertThat(i.type()).isEqualTo(AttentionType.SUBSCRIPTION_PAST_DUE);
            assertThat(i.tenantId()).isEqualTo(tenantAId);
            assertThat(i.tenantName()).isEqualTo("Alpha School");
        });
        assertThat(attention).anySatisfy(i -> {
            assertThat(i.type()).isEqualTo(AttentionType.SUBSCRIPTION_ENDING_SOON);
            assertThat(i.tenantId()).isEqualTo(tenantBId);
            assertThat(i.detail()).isEqualTo("Trial ends soon");
            assertThat(i.date()).isNotNull();
        });
        assertThat(attention).anySatisfy(i -> {
            assertThat(i.type()).isEqualTo(AttentionType.SUBSCRIPTION_ENDING_SOON);
            assertThat(i.tenantId()).isEqualTo(tenantAId);
            assertThat(i.detail()).isEqualTo("Billing period ends soon");
        });
        assertThat(attention.stream()
                .filter(i -> i.type() == AttentionType.SUBSCRIPTION_ENDING_SOON)
                .count()).isEqualTo(2);
    }


    private static Tenant tenant(UUID id, String name, String databaseName) {
        Tenant tenant = Tenant.builder()
                .name(name)
                .slug(name.toLowerCase().replace(' ', '-'))
                .status(TenantStatus.ACTIVE)
                .databaseName(databaseName)
                .build();
        tenant.setId(id);
        return tenant;
    }


    private static TenantSubscription subscription(
            UUID tenantId, SubscriptionStatus status, Instant trialEndsAt, Instant periodEnd) {
        TenantSubscription subscription = TenantSubscription.builder()
                .tenantId(tenantId)
                .status(status)
                .trialEndsAt(trialEndsAt)
                .currentPeriodEnd(periodEnd)
                .build();
        subscription.setId(UUID.randomUUID());
        return subscription;
    }


    private static TenantMigrationStatus migrationStatus(
            TenantMigrationState state, int behindBy) {
        return TenantMigrationStatus.builder()
                .state(state)
                .behindBy(behindBy)
                .build();
    }
}
