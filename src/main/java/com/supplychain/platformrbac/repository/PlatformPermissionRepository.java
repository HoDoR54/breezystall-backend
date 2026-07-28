package com.supplychain.platformrbac.repository;

import com.supplychain.platformrbac.entity.PlatformPermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlatformPermissionRepository extends JpaRepository<PlatformPermission, UUID> {

    Optional<PlatformPermission> findByResourceAndAction(
            String resource,
            String action
    );

    boolean existsByResourceAndAction(
            String resource,
            String action
    );

}