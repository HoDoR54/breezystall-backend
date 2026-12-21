package com.breezystall.platform.billing.repository;

import com.breezystall.platform.billing.entity.TenantSubscription;
import com.breezystall.platform.billing.enums.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantSubscriptionRepository extends JpaRepository<TenantSubscription, UUID> {

    Optional<TenantSubscription> findFirstByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    List<TenantSubscription> findByTenantId(UUID tenantId);

    boolean existsByPlanId(UUID planId);

    boolean existsByTenantIdAndStatusIn(UUID tenantId, Collection<SubscriptionStatus> statuses);
}
