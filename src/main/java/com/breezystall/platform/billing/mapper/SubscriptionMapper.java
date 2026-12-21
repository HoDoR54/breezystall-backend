package com.breezystall.platform.billing.mapper;

import com.breezystall.common.infrastructure.config.MapperConfiguration;
import com.breezystall.platform.billing.dto.res.SubscriptionResponse;
import com.breezystall.platform.billing.entity.Plan;
import com.breezystall.platform.billing.entity.PlanPrice;
import com.breezystall.platform.billing.entity.TenantSubscription;
import com.breezystall.platform.tenant.entity.Tenant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapperConfiguration.class)
public interface SubscriptionMapper {

    @Mapping(target = "id", source = "subscription.id")
    @Mapping(target = "tenantId", source = "subscription.tenantId")
    @Mapping(target = "planId", source = "subscription.planId")
    @Mapping(target = "planPriceId", source = "subscription.planPriceId")
    @Mapping(target = "status", source = "subscription.status")
    @Mapping(target = "trialEndsAt", source = "subscription.trialEndsAt")
    @Mapping(target = "currentPeriodStart", source = "subscription.currentPeriodStart")
    @Mapping(target = "currentPeriodEnd", source = "subscription.currentPeriodEnd")
    @Mapping(target = "cancelAtPeriodEnd", source = "subscription.cancelAtPeriodEnd")
    @Mapping(target = "startedAt", source = "subscription.startedAt")
    @Mapping(target = "endedAt", source = "subscription.endedAt")
    @Mapping(target = "notes", source = "subscription.notes")
    @Mapping(target = "createdAt", source = "subscription.createdAt")
    @Mapping(target = "updatedAt", source = "subscription.updatedAt")
    @Mapping(target = "tenantName", source = "tenant.name")
    @Mapping(target = "tenantSlug", source = "tenant.slug")
    @Mapping(target = "planName", source = "plan.name")
    @Mapping(target = "planSlug", source = "plan.slug")
    @Mapping(target = "interval", source = "price.interval")
    @Mapping(target = "amount", source = "price.amount")
    @Mapping(target = "currency", source = "price.currency")
    SubscriptionResponse toResponse(TenantSubscription subscription, Tenant tenant,
                                    Plan plan, PlanPrice price);
}
