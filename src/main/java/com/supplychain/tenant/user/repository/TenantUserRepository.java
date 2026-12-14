package com.supplychain.tenant.user.repository;

import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.user.entity.TenantUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TenantUserRepository extends JpaRepository<TenantUser, UUID> {

    /**
     * Fetches the role in the same statement. Login maps the user outside any
     * transaction, and {@code open-in-view} is off, so a lazy role proxy would
     * have no session left to initialize it.
     */
    @EntityGraph(attributePaths = "role")
    Optional<TenantUser> findByEmail(String email);

    /**
     * Same eager-role fetch as {@link #findByEmail}: the 2FA login-challenge
     * path maps the user outside any transaction, so a lazy role proxy would
     * have no session left to initialize.
     */
    @EntityGraph(attributePaths = "role")
    @Query("select u from TenantUser u where u.id = :id")
    Optional<TenantUser> findByIdWithRole(@Param("id") UUID id);

    /**
     * Deliberately native so the {@code @SQLRestriction} on
     * {@link TenantUser} does not apply. Soft deleted rows still occupy the
     * {@code uc_tenant_users_email} unique index, so duplicate detection has to
     * see them — otherwise the existence check passes and the insert fails with
     * a constraint violation surfaced as a 500 instead of a 409.
     */
    @Query(value = """
            select exists (
                select 1 from tenant_users where lower(email) = lower(:email)
            )
            """, nativeQuery = true)
    boolean existsByEmailIncludingDeleted(@Param("email") String email);

    /**
     * Respects {@code @SQLRestriction}: only live users block role deletion.
     */
    boolean existsByRole(TenantRole role);
}
