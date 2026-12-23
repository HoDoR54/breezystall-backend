package com.breezystall.platform.billing.repository;

import com.breezystall.platform.billing.entity.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PlanRepository extends JpaRepository<Plan, UUID> {

    boolean existsBySlug(String slug);

    long countByActiveTrue();

    List<Plan> findByActiveTrueOrderBySortOrderAsc();

    /** Clears the recommended flag on every plan — used when a plan is created
     *  or updated with {@code isRecommended = true}. */
    @Modifying
    @Query("update Plan p set p.isRecommended = false where p.isRecommended = true")
    void clearAllRecommended();

    @Modifying
    @Query("update Plan p set p.isRecommended = false where p.isRecommended = true and p.id <> :id")
    void clearRecommendedExcept(@Param("id") UUID id);
}
