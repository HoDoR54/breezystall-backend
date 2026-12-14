package com.supplychain.tenant.rbac.repository;

import com.supplychain.tenant.rbac.entity.TenantRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TenantRoleRepository extends JpaRepository<TenantRole, UUID> {

    Optional<TenantRole> findByName(String name);

    boolean existsByName(String name);

    /**
     * Native so {@code @SQLRestriction} does not apply: soft deleted roles
     * still occupy {@code uc_tenant_roles_name}, so duplicate checks must see
     * them or the insert surfaces as a 500 instead of a 409.
     */
    @Query(value = """
            select exists (
                select 1 from tenant_roles where name = :name
            )
            """, nativeQuery = true)
    boolean existsByNameIncludingDeleted(@Param("name") String name);
}
