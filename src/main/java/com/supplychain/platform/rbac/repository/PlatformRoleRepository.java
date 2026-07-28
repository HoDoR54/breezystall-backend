package com.supplychain.platform.rbac.repository;

import com.supplychain.platform.rbac.entity.PlatformRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlatformRoleRepository extends JpaRepository<PlatformRole, UUID> {

    Optional<PlatformRole> findByName(String name);

    boolean existsByName(String name);

}