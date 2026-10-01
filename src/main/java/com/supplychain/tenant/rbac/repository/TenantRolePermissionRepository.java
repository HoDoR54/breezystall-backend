package com.supplychain.tenant.rbac.repository;

import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.rbac.entity.TenantRolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TenantRolePermissionRepository extends JpaRepository<TenantRolePermission, UUID> {

    @Query("""
            select concat(rp.permission.resource, ':', rp.permission.action)
            from TenantRolePermission rp
            where rp.role.id = :roleId
            """)
    List<String> findPermissionKeysByRoleId(@Param("roleId") UUID roleId);

    long countByRole(TenantRole role);
}
