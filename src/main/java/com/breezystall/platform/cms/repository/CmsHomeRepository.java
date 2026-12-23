package com.breezystall.platform.cms.repository;

import com.breezystall.platform.cms.entity.CmsHome;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CmsHomeRepository extends JpaRepository<CmsHome, UUID> {

    Optional<CmsHome> findFirstByOrderByCreatedAtAsc();
}
