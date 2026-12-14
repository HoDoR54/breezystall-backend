package com.supplychain.tenant.rbac.service;

import com.supplychain.common.shared.exception.BusinessException;
import com.supplychain.common.shared.exception.DuplicateResourceException;
import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.tenant.rbac.dto.req.CreateTenantRoleRequest;
import com.supplychain.tenant.rbac.dto.req.UpdateTenantRoleRequest;
import com.supplychain.tenant.rbac.dto.res.TenantRoleResponse;
import com.supplychain.tenant.rbac.entity.TenantPermission;
import com.supplychain.tenant.rbac.entity.TenantRole;
import com.supplychain.tenant.rbac.mapper.TenantRoleMapper;
import com.supplychain.tenant.rbac.repository.TenantPermissionRepository;
import com.supplychain.tenant.rbac.repository.TenantRolePermissionRepository;
import com.supplychain.tenant.rbac.repository.TenantRoleRepository;
import com.supplychain.tenant.user.repository.TenantUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantRoleServiceTest {

    @Mock
    private TenantRoleRepository tenantRoleRepository;

    @Mock
    private TenantRolePermissionRepository tenantRolePermissionRepository;

    @Mock
    private TenantPermissionRepository tenantPermissionRepository;

    @Mock
    private TenantUserRepository tenantUserRepository;

    @Mock
    private TenantRoleMapper tenantRoleMapper;

    @InjectMocks
    private TenantRoleService service;

    private TenantRole role(boolean system) {
        TenantRole role = TenantRole.builder()
                .name(system ? "ROOT" : "MANAGER")
                .system(system)
                .active(true)
                .build();
        role.setId(UUID.randomUUID());
        return role;
    }

    private TenantRoleResponse response(TenantRole role) {
        return TenantRoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .build();
    }

    // ---------- create ----------

    @Test
    void create_duplicateName_throwsConflict() {
        when(tenantRoleRepository.existsByNameIncludingDeleted("MANAGER"))
                .thenReturn(true);

        CreateTenantRoleRequest request = new CreateTenantRoleRequest();
        request.setName("MANAGER");

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .extracting("errorCode")
                .isEqualTo("TENANT_ROLE_NAME_ALREADY_EXISTS");

        verify(tenantRoleRepository, never()).save(any());
    }

    @Test
    void create_validRole_savesAndGrantsPermissions() {
        UUID permissionId = UUID.randomUUID();
        TenantPermission permission = TenantPermission.builder()
                .resource("tenant_user")
                .action("read")
                .build();
        permission.setId(permissionId);

        when(tenantRoleRepository.existsByNameIncludingDeleted("MANAGER"))
                .thenReturn(false);
        when(tenantRoleRepository.save(any(TenantRole.class)))
                .thenAnswer(inv -> {
                    TenantRole r = inv.getArgument(0);
                    r.setId(UUID.randomUUID());
                    return r;
                });
        when(tenantPermissionRepository.findAllById(Set.of(permissionId)))
                .thenReturn(List.of(permission));
        when(tenantRolePermissionRepository.findPermissionsByRole(any()))
                .thenReturn(List.of(permission));
        when(tenantRoleMapper.toResponse(any(), any()))
                .thenAnswer(inv -> response(inv.getArgument(0)));

        CreateTenantRoleRequest request = new CreateTenantRoleRequest();
        request.setName("MANAGER");
        request.setPermissionIds(Set.of(permissionId));

        TenantRoleResponse result = service.create(request);

        assertThat(result.getName()).isEqualTo("MANAGER");
        verify(tenantRolePermissionRepository).save(any());
    }

    @Test
    void create_unknownPermissionId_throwsNotFound() {
        UUID missing = UUID.randomUUID();

        when(tenantRoleRepository.existsByNameIncludingDeleted("MANAGER"))
                .thenReturn(false);
        when(tenantRoleRepository.save(any(TenantRole.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(tenantPermissionRepository.findAllById(Set.of(missing)))
                .thenReturn(List.of());

        CreateTenantRoleRequest request = new CreateTenantRoleRequest();
        request.setName("MANAGER");
        request.setPermissionIds(Set.of(missing));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("errorCode")
                .isEqualTo("TENANT_PERMISSION_NOT_FOUND");
    }

    // ---------- update ----------

    @Test
    void update_systemRolePermissionChange_isRejected() {
        TenantRole root = role(true);
        when(tenantRoleRepository.findById(root.getId()))
                .thenReturn(Optional.of(root));

        UpdateTenantRoleRequest request = new UpdateTenantRoleRequest();
        request.setName("ROOT");
        request.setPermissionIds(Set.of(UUID.randomUUID()));

        assertThatThrownBy(() -> service.update(root.getId(), request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("TENANT_ROLE_SYSTEM_IMMUTABLE");
    }

    // ---------- delete ----------

    @Test
    void delete_systemRole_isRejected() {
        TenantRole root = role(true);
        when(tenantRoleRepository.findById(root.getId()))
                .thenReturn(Optional.of(root));

        assertThatThrownBy(() -> service.delete(root.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("TENANT_ROLE_SYSTEM_IMMUTABLE");

        verify(tenantRoleRepository, never()).save(any());
    }

    @Test
    void delete_roleAssignedToUsers_isRejected() {
        TenantRole manager = role(false);
        when(tenantRoleRepository.findById(manager.getId()))
                .thenReturn(Optional.of(manager));
        when(tenantUserRepository.existsByRole(manager)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(manager.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("TENANT_ROLE_IN_USE");
    }

    @Test
    void delete_unusedRole_softDeletes() {
        TenantRole manager = role(false);
        when(tenantRoleRepository.findById(manager.getId()))
                .thenReturn(Optional.of(manager));
        when(tenantUserRepository.existsByRole(manager)).thenReturn(false);
        when(tenantRoleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.delete(manager.getId());

        assertThat(manager.getDeletedAt()).isNotNull();
        verify(tenantRoleRepository).save(manager);
    }
}
