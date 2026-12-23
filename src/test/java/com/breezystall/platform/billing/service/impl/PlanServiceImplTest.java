package com.breezystall.platform.billing.service.impl;

import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.billing.dto.req.PlanFeatureRequest;
import com.breezystall.platform.billing.dto.req.PlanPriceRequest;
import com.breezystall.platform.billing.dto.req.PlanRequest;
import com.breezystall.platform.billing.dto.res.PlanResponse;
import com.breezystall.platform.billing.entity.Feature;
import com.breezystall.platform.billing.entity.Plan;
import com.breezystall.platform.billing.enums.BillingInterval;
import com.breezystall.platform.billing.mapper.PlanMapper;
import com.breezystall.platform.billing.repository.FeatureRepository;
import com.breezystall.platform.billing.repository.PlanFeatureRepository;
import com.breezystall.platform.billing.repository.PlanPriceRepository;
import com.breezystall.platform.billing.repository.PlanRepository;
import com.breezystall.platform.billing.repository.TenantSubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanServiceImplTest {

    @Mock
    private PlanRepository planRepository;

    @Mock
    private PlanPriceRepository planPriceRepository;

    @Mock
    private PlanFeatureRepository planFeatureRepository;

    @Mock
    private FeatureRepository featureRepository;

    @Mock
    private TenantSubscriptionRepository tenantSubscriptionRepository;

    @Mock
    private PlanMapper planMapper;

    @InjectMocks
    private PlanServiceImpl planService;

    private PlanRequest request;
    private Plan plan;
    private UUID featureId;

    @BeforeEach
    void setUp() {

        featureId = UUID.randomUUID();

        PlanPriceRequest monthly = new PlanPriceRequest();
        monthly.setInterval(BillingInterval.MONTHLY);
        monthly.setAmount(50_000L);
        monthly.setCurrency("MMK");

        PlanFeatureRequest planFeature = new PlanFeatureRequest();
        planFeature.setFeatureId(featureId);
        planFeature.setLimitValue(10L);

        request = new PlanRequest();
        request.setName("Growth Plan");
        request.setTrialDays(14);
        request.setPrices(List.of(monthly));
        request.setFeatures(List.of(planFeature));

        plan = Plan.builder()
                .slug("growth-plan")
                .name("Growth Plan")
                .active(true)
                .sortOrder(0)
                .build();
        plan.setId(UUID.randomUUID());
    }

    private void stubHappyPath() {

        when(planRepository.existsBySlug("growth-plan")).thenReturn(false);
        when(planRepository.save(any(Plan.class))).thenAnswer(i -> {
            Plan p = i.getArgument(0);
            if (p.getId() == null) {
                p.setId(UUID.randomUUID());
            }
            return p;
        });
        when(featureRepository.existsById(featureId)).thenReturn(true);
        when(planPriceRepository.findByPlanId(any())).thenReturn(List.of());
        when(planFeatureRepository.findByPlanId(any())).thenReturn(List.of());
        when(planMapper.toResponse(any(), any(), any())).thenReturn(
                new PlanResponse(null, "growth-plan", "Growth Plan", null, 14,
                        true, 0, false, List.of(), List.of(), null, null));
    }

    @Test
    void create_savesPlanPricesAndFeatures() {

        stubHappyPath();

        planService.create(request);

        verify(planRepository).save(any(Plan.class));
        verify(planPriceRepository).saveAll(any());
        verify(planFeatureRepository).saveAll(any());
    }

    @Test
    void create_duplicateSlugThrows() {

        when(planRepository.existsBySlug("growth-plan")).thenReturn(true);

        assertThatThrownBy(() -> planService.create(request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(planRepository, never()).save(any());
    }

    @Test
    void create_duplicateIntervalThrows() {

        PlanPriceRequest yearly = new PlanPriceRequest();
        yearly.setInterval(BillingInterval.MONTHLY);
        yearly.setAmount(1L);
        yearly.setCurrency("MMK");
        request.setPrices(List.of(
                request.getPrices().get(0), yearly));

        assertThatThrownBy(() -> planService.create(request))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void create_unknownFeatureThrows() {

        when(featureRepository.existsById(featureId)).thenReturn(false);

        assertThatThrownBy(() -> planService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_inUseThrows() {

        UUID id = plan.getId();
        when(planRepository.findById(id)).thenReturn(Optional.of(plan));
        when(tenantSubscriptionRepository.existsByPlanId(id)).thenReturn(true);

        assertThatThrownBy(() -> planService.delete(id))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tenant subscriptions");

        verify(planRepository, never()).delete(any());
    }

    @Test
    void update_replacesPricesAndFeatures() {

        UUID id = plan.getId();
        plan.setId(id);

        when(planRepository.findById(id)).thenReturn(Optional.of(plan));
        when(featureRepository.existsById(featureId)).thenReturn(true);
        when(planPriceRepository.findByPlanId(id)).thenReturn(List.of());
        when(planFeatureRepository.findByPlanId(id)).thenReturn(List.of());
        when(planMapper.toResponse(any(), any(), any())).thenReturn(
                new PlanResponse(id, "growth-plan", "Growth Plan", null, 14,
                        true, 0, false, List.of(), List.of(), null, null));

        planService.update(id, request);

        verify(planPriceRepository).deleteByPlanId(id);
        verify(planFeatureRepository).deleteByPlanId(id);
        verify(planPriceRepository).saveAll(any());
        verify(planFeatureRepository).saveAll(any());
    }

    private void stubToResponse(UUID id) {
        when(planPriceRepository.findByPlanId(id)).thenReturn(List.of());
        when(planFeatureRepository.findByPlanId(id)).thenReturn(List.of());
        when(planMapper.toResponse(any(), any(), any())).thenReturn(
                new PlanResponse(id, "growth-plan", "Growth Plan", null, 14,
                        true, 0, false, List.of(), List.of(), null, null));
    }

    @Test
    void activate_setsActiveAndSaves() {

        UUID id = plan.getId();
        plan.setActive(false);

        when(planRepository.findById(id)).thenReturn(Optional.of(plan));
        stubToResponse(id);

        planService.activate(id);

        assertThat(plan.isActive()).isTrue();
        verify(planRepository).save(plan);
    }

    @Test
    void deactivate_clearsRecommended() {

        UUID id = plan.getId();
        plan.setRecommended(true);

        when(planRepository.findById(id)).thenReturn(Optional.of(plan));
        stubToResponse(id);

        planService.deactivate(id);

        assertThat(plan.isActive()).isFalse();
        assertThat(plan.isRecommended()).isFalse();
        verify(planRepository).save(plan);
    }

    @Test
    void toggleRecommended_enablingClearsOtherPlans() {

        UUID id = plan.getId();
        plan.setRecommended(false);

        when(planRepository.findById(id)).thenReturn(Optional.of(plan));
        stubToResponse(id);

        planService.toggleRecommended(id);

        assertThat(plan.isRecommended()).isTrue();
        verify(planRepository).clearRecommendedExcept(id);
        verify(planRepository).save(plan);
    }

    @Test
    void toggleRecommended_disablingKeepsOthers() {

        UUID id = plan.getId();
        plan.setRecommended(true);

        when(planRepository.findById(id)).thenReturn(Optional.of(plan));
        stubToResponse(id);

        planService.toggleRecommended(id);

        assertThat(plan.isRecommended()).isFalse();
        verify(planRepository, never()).clearRecommendedExcept(any());
        verify(planRepository).save(plan);
    }

    @Test
    void activate_unknownPlanThrows() {

        UUID id = UUID.randomUUID();
        when(planRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> planService.activate(id))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
