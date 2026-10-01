package com.supplychain.tenant.rbac.repository;

import com.supplychain.tenant.rbac.entity.TenantPermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantPermissionRepository extends JpaRepository<TenantPermission, UUID> {

    Optional<TenantPermission> findByResourceAndAction(String resource, String action);
}
