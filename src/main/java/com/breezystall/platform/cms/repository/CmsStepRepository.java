package com.breezystall.platform.cms.repository;

import com.breezystall.platform.cms.entity.CmsStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CmsStepRepository extends JpaRepository<CmsStep, UUID> {

    List<CmsStep> findAllByOrderBySortOrderAsc();
}
