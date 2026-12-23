package com.breezystall.platform.billing.repository;

import com.breezystall.platform.billing.entity.TenantSubscription;
import com.breezystall.platform.billing.enums.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantSubscriptionRepository extends JpaRepository<TenantSubscription, UUID> {

    Optional<TenantSubscription> findFirstByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    List<TenantSubscription> findByTenantId(UUID tenantId);

    List<TenantSubscription> findByStatusIn(Collection<SubscriptionStatus> statuses);

    boolean existsByPlanId(UUID planId);

    boolean existsByTenantIdAndStatusIn(UUID tenantId, Collection<SubscriptionStatus> statuses);

    /** Per-status subscription counts for the dashboard summary. */
    @Query("select s.status, count(s) from TenantSubscription s group by s.status")
    List<Object[]> countByStatusGrouped();
}
