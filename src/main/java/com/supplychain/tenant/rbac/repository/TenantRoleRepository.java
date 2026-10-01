package com.supplychain.tenant.rbac.repository;

import com.supplychain.tenant.rbac.entity.TenantRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantRoleRepository extends JpaRepository<TenantRole, UUID> {

    Optional<TenantRole> findByName(String name);

    boolean existsByName(String name);
}
