package com.supplychain.tenant.rbac.service;

import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.tenant.rbac.TenantRoles;
import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.rbac.repository.TenantRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TenantRoleService {

    private static final String ROLE_NOT_FOUND = "TENANT_ROLE_NOT_FOUND";

    private final TenantRoleRepository tenantRoleRepository;


    @Transactional(readOnly = true)
    public TenantRole findById(UUID roleId) {

        return tenantRoleRepository.findById(roleId)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantRole",
                                roleId,
                                ROLE_NOT_FOUND
                        )
                );
    }


    @Transactional(readOnly = true)
    public TenantRole findByName(String name) {

        return tenantRoleRepository.findByName(name)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantRole",
                                name,
                                ROLE_NOT_FOUND
                        )
                );
    }


    /**
     * The ROOT role is inserted by the tenant migration, so it is resolved by
     * its fixed id rather than by name lookup.
     */
    @Transactional(readOnly = true)
    public TenantRole findRootRole() {

        return tenantRoleRepository.findById(TenantRoles.ROOT_ROLE_ID)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "TenantRole",
                                TenantRoles.ROOT_ROLE_NAME,
                                ROLE_NOT_FOUND
                        )
                );
    }
}
