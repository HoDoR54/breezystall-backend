package com.breezystall.platform.billing.service.impl;

import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.billing.dto.req.SubscriptionCancelRequest;
import com.breezystall.platform.billing.dto.req.SubscriptionRequest;
import com.breezystall.platform.billing.dto.req.SubscriptionStatusRequest;
import com.breezystall.platform.billing.dto.res.SubscriptionResponse;
import com.breezystall.platform.billing.entity.Plan;
import com.breezystall.platform.billing.entity.PlanPrice;
import com.breezystall.platform.billing.entity.TenantSubscription;
import com.breezystall.platform.billing.enums.BillingInterval;
import com.breezystall.platform.billing.enums.SubscriptionStatus;
import com.breezystall.platform.billing.mapper.SubscriptionMapper;
import com.breezystall.platform.billing.repository.PlanPriceRepository;
import com.breezystall.platform.billing.repository.PlanRepository;
import com.breezystall.platform.billing.repository.TenantSubscriptionRepository;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private TenantSubscriptionRepository subscriptionRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private PlanRepository planRepository;

    @Mock
    private PlanPriceRepository planPriceRepository;

    @Mock
    private SubscriptionMapper subscriptionMapper;

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    private Tenant tenant;
    private Plan plan;
    private PlanPrice price;
    private SubscriptionRequest request;

    @BeforeEach
    void setUp() {

        tenant = Tenant.builder()
                .name("Test School")
                .slug("test-school")
                .build();
        tenant.setId(UUID.randomUUID());

        plan = Plan.builder()
                .slug("growth")
                .name("Growth")
                .trialDays(14)
                .active(true)
                .build();
        plan.setId(UUID.randomUUID());

        price = PlanPrice.builder()
                .planId(plan.getId())
                .interval(BillingInterval.MONTHLY)
                .amount(50_000L)
                .currency("MMK")
                .active(true)
                .build();
        price.setId(UUID.randomUUID());

        request = new SubscriptionRequest();
        request.setPlanId(plan.getId());
        request.setInterval(BillingInterval.MONTHLY);
    }

    private void stubCreateHappyPath() {

        when(tenantRepository.findById(tenant.getId())).thenReturn(Optional.of(tenant));
        when(planRepository.findById(plan.getId())).thenReturn(Optional.of(plan));
        when(planPriceRepository.findByPlanIdAndInterval(plan.getId(), BillingInterval.MONTHLY))
                .thenReturn(Optional.of(price));
        when(planPriceRepository.findById(price.getId())).thenReturn(Optional.of(price));
        when(subscriptionRepository.existsByTenantIdAndStatusIn(any(), any())).thenReturn(false);
        when(subscriptionRepository.save(any(TenantSubscription.class)))
                .thenAnswer(i -> i.getArgument(0));
        when(subscriptionMapper.toResponse(any(), any(), any(), any()))
                .thenReturn(new SubscriptionResponse(
                        null, tenant.getId(), "Test School", "test-school",
                        plan.getId(), "Growth", "growth", price.getId(),
                        BillingInterval.MONTHLY, 50_000L, "MMK",
                        SubscriptionStatus.TRIALING, null, null, null,
                        false, null, null, null, null, null));
    }

    @Test
    void create_withTrial_startsTrialing() {

        stubCreateHappyPath();

        subscriptionService.create(tenant.getId(), request);

        verify(subscriptionRepository).save(org.mockito.ArgumentMatchers.argThat(
                (TenantSubscription s) -> s.getStatus() == SubscriptionStatus.TRIALING
                        && s.getTrialEndsAt() != null
        ));
    }

    @Test
    void create_withoutTrial_startsPending() {

        plan.setTrialDays(null);
        stubCreateHappyPath();

        subscriptionService.create(tenant.getId(), request);

        verify(subscriptionRepository).save(org.mockito.ArgumentMatchers.argThat(
                (TenantSubscription s) -> s.getStatus() == SubscriptionStatus.PENDING
                        && s.getTrialEndsAt() == null
        ));
    }

    @Test
    void create_openSubscriptionExistsThrows() {

        when(tenantRepository.findById(tenant.getId())).thenReturn(Optional.of(tenant));
        when(planRepository.findById(plan.getId())).thenReturn(Optional.of(plan));
        when(planPriceRepository.findByPlanIdAndInterval(plan.getId(), BillingInterval.MONTHLY))
                .thenReturn(Optional.of(price));
        when(subscriptionRepository.existsByTenantIdAndStatusIn(any(), any())).thenReturn(true);

        assertThatThrownBy(() -> subscriptionService.create(tenant.getId(), request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void create_inactivePlanThrows() {

        plan.setActive(false);
        when(tenantRepository.findById(tenant.getId())).thenReturn(Optional.of(tenant));
        when(planRepository.findById(plan.getId())).thenReturn(Optional.of(plan));

        assertThatThrownBy(() -> subscriptionService.create(tenant.getId(), request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not active");
    }

    @Test
    void updateStatus_activeSetsBillingPeriod() {

        UUID id = UUID.randomUUID();
        TenantSubscription subscription = TenantSubscription.builder()
                .tenantId(tenant.getId())
                .planId(plan.getId())
                .planPriceId(price.getId())
                .status(SubscriptionStatus.PENDING)
                .cancelAtPeriodEnd(false)
                .build();

        SubscriptionStatusRequest statusRequest = new SubscriptionStatusRequest();
        statusRequest.setStatus(SubscriptionStatus.ACTIVE);

        when(subscriptionRepository.findById(id)).thenReturn(Optional.of(subscription));
        when(planPriceRepository.findById(price.getId())).thenReturn(Optional.of(price));
        when(subscriptionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(tenantRepository.findById(tenant.getId())).thenReturn(Optional.of(tenant));
        when(planRepository.findById(plan.getId())).thenReturn(Optional.of(plan));
        when(subscriptionMapper.toResponse(any(), any(), any(), any()))
                .thenReturn(new SubscriptionResponse(
                        id, tenant.getId(), null, null, plan.getId(), null, null,
                        price.getId(), BillingInterval.MONTHLY, 50_000L, "MMK",
                        SubscriptionStatus.ACTIVE, null, Instant.now(),
                        Instant.now().plusSeconds(2_592_000), false,
                        Instant.now(), null, null, null, null));

        subscriptionService.updateStatus(id, statusRequest);

        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(subscription.getCurrentPeriodStart()).isNotNull();
        assertThat(subscription.getCurrentPeriodEnd()).isAfter(subscription.getCurrentPeriodStart());
        assertThat(subscription.getStartedAt()).isNotNull();
    }

    @Test
    void cancel_defaultMarksCancelAtPeriodEnd() {

        UUID id = UUID.randomUUID();
        TenantSubscription subscription = TenantSubscription.builder()
                .tenantId(tenant.getId())
                .planId(plan.getId())
                .planPriceId(price.getId())
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .build();

        when(subscriptionRepository.findById(id)).thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(tenantRepository.findById(tenant.getId())).thenReturn(Optional.of(tenant));
        when(planRepository.findById(plan.getId())).thenReturn(Optional.of(plan));
        when(planPriceRepository.findById(price.getId())).thenReturn(Optional.of(price));
        when(subscriptionMapper.toResponse(any(), any(), any(), any()))
                .thenReturn(new SubscriptionResponse(
                        id, tenant.getId(), null, null, plan.getId(), null, null,
                        price.getId(), BillingInterval.MONTHLY, 50_000L, "MMK",
                        SubscriptionStatus.ACTIVE, null, null, null,
                        true, null, null, null, null, null));

        SubscriptionCancelRequest cancelRequest = new SubscriptionCancelRequest();
        subscriptionService.cancel(id, cancelRequest);

        assertThat(subscription.isCancelAtPeriodEnd()).isTrue();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(subscription.getEndedAt()).isNull();
    }

    @Test
    void cancel_immediateEndsSubscription() {

        UUID id = UUID.randomUUID();
        TenantSubscription subscription = TenantSubscription.builder()
                .tenantId(tenant.getId())
                .planId(plan.getId())
                .planPriceId(price.getId())
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .build();

        SubscriptionCancelRequest cancelRequest = new SubscriptionCancelRequest();
        cancelRequest.setImmediate(true);

        when(subscriptionRepository.findById(id)).thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(tenantRepository.findById(tenant.getId())).thenReturn(Optional.of(tenant));
        when(planRepository.findById(plan.getId())).thenReturn(Optional.of(plan));
        when(planPriceRepository.findById(price.getId())).thenReturn(Optional.of(price));
        when(subscriptionMapper.toResponse(any(), any(), any(), any()))
                .thenReturn(new SubscriptionResponse(
                        id, tenant.getId(), null, null, plan.getId(), null, null,
                        price.getId(), BillingInterval.MONTHLY, 50_000L, "MMK",
                        SubscriptionStatus.CANCELED, null, null, null,
                        false, null, Instant.now(), null, null, null));

        subscriptionService.cancel(id, cancelRequest);

        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.CANCELED);
        assertThat(subscription.getEndedAt()).isNotNull();
    }

    @Test
    void getByTenant_missingThrows() {

        UUID tenantId = UUID.randomUUID();
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(subscriptionRepository.findFirstByTenantIdOrderByCreatedAtDesc(tenantId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> subscriptionService.getByTenant(tenantId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
