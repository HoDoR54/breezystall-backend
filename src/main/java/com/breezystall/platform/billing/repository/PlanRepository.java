package com.breezystall.platform.billing.repository;

import com.breezystall.platform.billing.entity.Plan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PlanRepository extends JpaRepository<Plan, UUID> {

    boolean existsBySlug(String slug);
}
