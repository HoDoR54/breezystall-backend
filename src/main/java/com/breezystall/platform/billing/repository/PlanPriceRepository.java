package com.breezystall.platform.billing.repository;

import com.breezystall.platform.billing.entity.PlanPrice;
import com.breezystall.platform.billing.enums.BillingInterval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanPriceRepository extends JpaRepository<PlanPrice, UUID> {

    List<PlanPrice> findByPlanId(UUID planId);

    Optional<PlanPrice> findByPlanIdAndInterval(UUID planId, BillingInterval interval);

    /**
     * Bulk delete — a derived {@code deleteByPlanId} queues entity removals
     * that Hibernate flushes *after* inserts, so re-inserting the same
     * (plan_id, interval) rows in one transaction would hit the unique
     * constraint. The bulk DML runs in call order instead.
     */
    @Modifying
    @Query("delete from PlanPrice p where p.planId = :planId")
    void deleteByPlanId(@Param("planId") UUID planId);
}
