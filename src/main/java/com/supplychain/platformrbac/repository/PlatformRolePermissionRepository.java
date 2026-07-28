package com.supplychain.platformrbac.repository;

import com.supplychain.platformrbac.entity.PlatformPermission;
import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformrbac.entity.PlatformRolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PlatformRolePermissionRepository extends JpaRepository<PlatformRolePermission, UUID> {

    boolean existsByRoleAndPermission(
            PlatformRole role,
            PlatformPermission permission
    );

    @Query("""
            select concat(rp.permission.resource, ':', rp.permission.action)
            from PlatformRolePermission rp
            where rp.role.id = :roleId
            """)
    List<String> findPermissionKeysByRoleId(@Param("roleId") UUID roleId);

}