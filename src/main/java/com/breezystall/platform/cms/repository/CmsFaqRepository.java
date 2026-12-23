package com.breezystall.platform.cms.repository;

import com.breezystall.platform.cms.entity.CmsFaq;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CmsFaqRepository extends JpaRepository<CmsFaq, UUID> {

    List<CmsFaq> findAllByOrderBySortOrderAsc();
}
