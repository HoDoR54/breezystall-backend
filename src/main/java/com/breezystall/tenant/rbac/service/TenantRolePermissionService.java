package com.breezystall.tenant.rbac.service;

import com.breezystall.tenant.rbac.repository.TenantRolePermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TenantRolePermissionService {

    private final TenantRolePermissionRepository tenantRolePermissionRepository;


    @Transactional(readOnly = true)
    public Set<String> getPermissionKeys(UUID roleId) {

        return Set.copyOf(
                tenantRolePermissionRepository.findPermissionKeysByRoleId(
                        roleId
                )
        );
    }
}
