package com.breezystall.platform.cms.repository;

import com.breezystall.platform.cms.entity.CmsPlanItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsPlanItemRepository extends JpaRepository<CmsPlanItem, UUID> {

    List<CmsPlanItem> findByPlanIdOrderBySortOrderAsc(UUID planId);

    List<CmsPlanItem> findByVisibleTrueOrderBySortOrderAsc();

    Optional<CmsPlanItem> findTopByPlanIdOrderBySortOrderDesc(UUID planId);

    boolean existsByPlanIdAndFeatureId(UUID planId, UUID featureId);
}
