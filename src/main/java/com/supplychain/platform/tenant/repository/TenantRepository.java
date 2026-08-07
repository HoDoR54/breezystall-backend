package com.supplychain.platform.tenant.repository;

import com.supplychain.platform.tenant.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    boolean existsBySlug(String slug);

    boolean existsByDatabaseName(String databaseName);

    Optional<Tenant> findBySlug(String slug);
}