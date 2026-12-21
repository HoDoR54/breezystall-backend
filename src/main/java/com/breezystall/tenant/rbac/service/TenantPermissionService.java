package com.breezystall.tenant.rbac.service;

import com.breezystall.tenant.rbac.dto.res.TenantPermissionResponse;
import com.breezystall.tenant.rbac.mapper.TenantRoleMapper;
import com.breezystall.tenant.rbac.repository.TenantPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Read-only catalog of permissions that exist in the tenant database — the
 * assignable set shown when editing a role.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TenantPermissionService {

    private final TenantPermissionRepository tenantPermissionRepository;
    private final TenantRoleMapper tenantRoleMapper;


    public List<TenantPermissionResponse> getAll() {

        return tenantPermissionRepository
                .findAll(Sort.by("resource", "action"))
                .stream()
                .map(tenantRoleMapper::toPermissionResponse)
                .toList();
    }
}
