package com.breezystall.platform.rbac.repository;

import com.breezystall.platform.rbac.entity.PlatformPermission;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.entity.PlatformRolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlatformRolePermissionRepository extends JpaRepository<PlatformRolePermission, UUID> {

    boolean existsByRoleAndPermission(
            PlatformRole role,
            PlatformPermission permission
    );

    Optional<PlatformRolePermission> findByRoleAndPermission(
            PlatformRole role,
            PlatformPermission permission
    );

    List<PlatformRolePermission> findByRoleId(UUID roleId);

    void deleteByRoleId(UUID roleId);

    @Query("""
            select concat(rp.permission.resource, ':', rp.permission.action)
            from PlatformRolePermission rp
            where rp.role.id = :roleId
            """)
    List<String> findPermissionKeysByRoleId(@Param("roleId") UUID roleId);

}