package com.breezystall.platform.billing.repository;

import com.breezystall.platform.billing.entity.PlanFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PlanFeatureRepository extends JpaRepository<PlanFeature, UUID> {

    List<PlanFeature> findByPlanId(UUID planId);

    boolean existsByPlanIdAndFeatureId(UUID planId, UUID featureId);

    boolean existsByFeatureId(UUID featureId);

    /** Bulk delete — see {@code PlanPriceRepository#deleteByPlanId}. */
    @Modifying
    @Query("delete from PlanFeature pf where pf.planId = :planId")
    void deleteByPlanId(@Param("planId") UUID planId);
}
