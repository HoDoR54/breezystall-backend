package com.breezystall.platform.cms.repository;

import com.breezystall.platform.cms.entity.CmsFeature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CmsFeatureRepository extends JpaRepository<CmsFeature, UUID> {

    List<CmsFeature> findAllByOrderBySortOrderAsc();
}
