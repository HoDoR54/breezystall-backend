package com.supplychain.platformrbac.repository;

import com.supplychain.platformrbac.entity.PlatformPermission;
import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformrbac.entity.PlatformRolePermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PlatformRolePermissionRepository extends JpaRepository<PlatformRolePermission, UUID> {

    boolean existsByRoleAndPermission(
            PlatformRole role,
            PlatformPermission permission
    );

}