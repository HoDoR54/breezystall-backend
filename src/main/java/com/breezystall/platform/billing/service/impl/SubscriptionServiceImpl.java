package com.breezystall.platform.billing.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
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
import com.breezystall.platform.billing.service.SubscriptionService;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    /** Statuses that count as an open subscription — a tenant may not hold two. */
    private static final Set<SubscriptionStatus> OPEN_STATUSES = Set.of(
            SubscriptionStatus.PENDING,
            SubscriptionStatus.TRIALING,
            SubscriptionStatus.ACTIVE,
            SubscriptionStatus.PAST_DUE
    );

    private final TenantSubscriptionRepository subscriptionRepository;
    private final TenantRepository tenantRepository;
    private final PlanRepository planRepository;
    private final PlanPriceRepository planPriceRepository;
    private final SubscriptionMapper subscriptionMapper;


    @Override
    @Audit(
            action = "CREATE",
            resource = "SUBSCRIPTION",
            description = "Assign a subscription plan to a tenant",
            entityId = "#result.id()"
    )
    public SubscriptionResponse create(UUID tenantId, SubscriptionRequest request) {

        Tenant tenant = findTenant(tenantId);
        Plan plan = findPlan(request.getPlanId());
        PlanPrice price = findPrice(plan.getId(), request.getInterval());

        if (subscriptionRepository.existsByTenantIdAndStatusIn(tenantId, OPEN_STATUSES)) {
            throw DuplicateResourceException.of(
                    "tenant subscription",
                    tenant.getSlug(),
                    "TENANT_SUBSCRIPTION_ALREADY_EXISTS"
            );
        }

        Integer trialDays = request.getTrialDays() != null
                ? request.getTrialDays()
                : plan.getTrialDays();

        boolean trial = trialDays != null && trialDays > 0;

        TenantSubscription subscription = TenantSubscription.builder()
                .tenantId(tenant.getId())
                .planId(plan.getId())
                .planPriceId(price.getId())
                .status(trial ? SubscriptionStatus.TRIALING : SubscriptionStatus.PENDING)
                .trialEndsAt(trial ? trialEnd(trialDays) : null)
                .cancelAtPeriodEnd(false)
                .notes(blankToNull(request.getNotes()))
                .build();

        return toResponse(subscriptionRepository.save(subscription));
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<SubscriptionResponse> getAll(PageRequestDto pageRequest) {

        Sort sort = Sort.by(pageRequest.getDirection(), pageRequest.getSortBy());
        Pageable pageable = PageRequest.of(pageRequest.getPage(), pageRequest.getSize(), sort);

        return PageMapper.from(
                subscriptionRepository.findAll(pageable)
                        .map(this::toResponse)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getByTenant(UUID tenantId) {

        findTenant(tenantId);

        TenantSubscription subscription = subscriptionRepository
                .findFirstByTenantIdOrderByCreatedAtDesc(tenantId)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Subscription",
                        tenantId,
                        "SUBSCRIPTION_NOT_FOUND"
                ));

        return toResponse(subscription);
    }


    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getById(UUID id) {

        return toResponse(findSubscription(id));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "SUBSCRIPTION",
            description = "Update tenant subscription status",
            entityId = "#id"
    )
    public SubscriptionResponse updateStatus(UUID id, SubscriptionStatusRequest request) {

        TenantSubscription subscription = findSubscription(id);
        SubscriptionStatus status = request.getStatus();

        subscription.setStatus(status);

        if (status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.PAST_DUE) {
            activatePeriodIfMissing(subscription);
        }

        if (status == SubscriptionStatus.CANCELED || status == SubscriptionStatus.EXPIRED) {
            subscription.setEndedAt(Instant.now());
            subscription.setCancelAtPeriodEnd(false);
        }

        if (status == SubscriptionStatus.TRIALING && subscription.getTrialEndsAt() == null) {
            Integer trialDays = planRepository.findById(subscription.getPlanId())
                    .map(Plan::getTrialDays)
                    .orElse(null);
            if (trialDays != null && trialDays > 0) {
                subscription.setTrialEndsAt(trialEnd(trialDays));
            }
        }

        return toResponse(subscriptionRepository.save(subscription));
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "SUBSCRIPTION",
            description = "Cancel a tenant subscription",
            entityId = "#id"
    )
    public SubscriptionResponse cancel(UUID id, SubscriptionCancelRequest request) {

        TenantSubscription subscription = findSubscription(id);

        if (Boolean.TRUE.equals(request != null ? request.getImmediate() : null)) {
            subscription.setStatus(SubscriptionStatus.CANCELED);
            subscription.setEndedAt(Instant.now());
            subscription.setCancelAtPeriodEnd(false);
        } else {
            subscription.setCancelAtPeriodEnd(true);
        }

        return toResponse(subscriptionRepository.save(subscription));
    }


    private void activatePeriodIfMissing(TenantSubscription subscription) {

        if (subscription.getCurrentPeriodStart() != null) {
            return;
        }

        Instant now = Instant.now();
        PlanPrice price = planPriceRepository.findById(subscription.getPlanPriceId())
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "PlanPrice",
                        subscription.getPlanPriceId(),
                        "PLAN_PRICE_NOT_FOUND"
                ));

        ZonedDateTime start = ZonedDateTime.ofInstant(now, ZoneId.systemDefault());
        ZonedDateTime end = price.getInterval() == BillingInterval.YEARLY
                ? start.plusYears(1)
                : start.plusMonths(1);

        subscription.setCurrentPeriodStart(now);
        subscription.setCurrentPeriodEnd(end.toInstant());

        if (subscription.getStartedAt() == null) {
            subscription.setStartedAt(now);
        }
    }


    private SubscriptionResponse toResponse(TenantSubscription subscription) {

        Tenant tenant = tenantRepository.findById(subscription.getTenantId())
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Tenant",
                        subscription.getTenantId(),
                        "TENANT_NOT_FOUND"
                ));

        Plan plan = planRepository.findById(subscription.getPlanId())
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Plan",
                        subscription.getPlanId(),
                        "PLAN_NOT_FOUND"
                ));

        PlanPrice price = planPriceRepository.findById(subscription.getPlanPriceId())
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "PlanPrice",
                        subscription.getPlanPriceId(),
                        "PLAN_PRICE_NOT_FOUND"
                ));

        return subscriptionMapper.toResponse(subscription, tenant, plan, price);
    }


    private TenantSubscription findSubscription(UUID id) {

        return subscriptionRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Subscription",
                        id,
                        "SUBSCRIPTION_NOT_FOUND"
                ));
    }


    private Tenant findTenant(UUID tenantId) {

        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Tenant",
                        tenantId,
                        "TENANT_NOT_FOUND"
                ));
    }


    private Plan findPlan(UUID planId) {

        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "Plan",
                        planId,
                        "PLAN_NOT_FOUND"
                ));

        if (!plan.isActive()) {
            throw new BusinessException(
                    "Plan is not active",
                    "PLAN_NOT_ACTIVE"
            );
        }

        return plan;
    }


    private PlanPrice findPrice(UUID planId, BillingInterval interval) {

        PlanPrice price = planPriceRepository.findByPlanIdAndInterval(planId, interval)
                .orElseThrow(() -> ResourceNotFoundException.of(
                        "PlanPrice",
                        planId + "/" + interval,
                        "PLAN_PRICE_NOT_FOUND"
                ));

        if (!price.isActive()) {
            throw new BusinessException(
                    "Plan price is not active for interval " + interval,
                    "PLAN_PRICE_NOT_ACTIVE"
                );
        }

        return price;
    }


    private Instant trialEnd(int trialDays) {

        return ZonedDateTime.now(ZoneId.systemDefault())
                .plusDays(trialDays)
                .toInstant();
    }


    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
