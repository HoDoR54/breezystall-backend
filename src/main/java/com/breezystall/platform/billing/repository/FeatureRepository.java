package com.breezystall.platform.billing.repository;

import com.breezystall.platform.billing.entity.Feature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FeatureRepository extends JpaRepository<Feature, UUID> {

    boolean existsByCode(String code);

    long countByActiveTrue();
}
