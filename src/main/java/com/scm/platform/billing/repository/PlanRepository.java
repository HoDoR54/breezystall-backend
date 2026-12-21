package com.scm.platform.billing.repository;

import com.scm.platform.billing.entity.Plan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PlanRepository extends JpaRepository<Plan, UUID> {

    boolean existsBySlug(String slug);
}
