package com.breezystall.platform.rbac.service;

import com.breezystall.common.shared.exception.BadRequestException;
import com.breezystall.platform.rbac.dto.req.UpdateRolePermissionsRequest;
import com.breezystall.platform.rbac.entity.PlatformPermission;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.entity.PlatformRolePermission;
import com.breezystall.platform.rbac.repository.PlatformPermissionRepository;
import com.breezystall.platform.rbac.repository.PlatformRolePermissionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatformRolePermissionServiceTest {

    @Mock
    private PlatformPermissionRepository permissionRepository;

    @Mock
    private PlatformRolePermissionRepository rolePermissionRepository;

    @Mock
    private PlatformRoleService roleService;

    @InjectMocks
    private PlatformRolePermissionService service;


    private PlatformRole role;
    private PlatformPermission keepPermission;
    private PlatformPermission newPermission;
    private PlatformPermission revokedPermission;


    @BeforeEach
    void setUp() {
        role = PlatformRole.builder().name("editor").build();
        keepPermission = permission("tenant", "read");
        newPermission = permission("tenant", "update");
        revokedPermission = permission("tenant", "delete");
    }


    private PlatformPermission permission(String resource, String action) {
        PlatformPermission permission = PlatformPermission.builder()
                .resource(resource)
                .action(action)
                .build();
        permission.setId(UUID.randomUUID());
        return permission;
    }


    private PlatformRolePermission grant(PlatformPermission permission) {
        return PlatformRolePermission.builder()
                .role(role)
                .permission(permission)
                .build();
    }


    @Test
    void syncPermissions_grantsNewAndRevokesRemoved() {
        UUID roleId = UUID.randomUUID();
        when(roleService.findById(roleId)).thenReturn(role);
        when(permissionRepository.findAllById(anyCollection()))
                .thenReturn(List.of(keepPermission, newPermission));
        when(rolePermissionRepository.findByRoleId(roleId))
                .thenReturn(List.of(
                        grant(keepPermission),
                        grant(revokedPermission)
                ));

        Set<String> result = service.syncPermissions(
                roleId,
                UpdateRolePermissionsRequest.builder()
                        .permissionIds(List.of(
                                keepPermission.getId(),
                                newPermission.getId()
                        ))
                        .build()
        );

        verify(rolePermissionRepository).delete(any(PlatformRolePermission.class));
        verify(rolePermissionRepository).save(
                any(PlatformRolePermission.class)
        );
        assertThat(result).containsExactlyInAnyOrder(
                "tenant:read",
                "tenant:update"
        );
    }


    @Test
    void syncPermissions_emptyListRevokesEverything() {
        UUID roleId = UUID.randomUUID();
        when(roleService.findById(roleId)).thenReturn(role);
        when(permissionRepository.findAllById(anyCollection()))
                .thenReturn(List.of());
        when(rolePermissionRepository.findByRoleId(roleId))
                .thenReturn(List.of(grant(revokedPermission)));

        Set<String> result = service.syncPermissions(
                roleId,
                UpdateRolePermissionsRequest.builder()
                        .permissionIds(List.of())
                        .build()
        );

        verify(rolePermissionRepository).delete(any(PlatformRolePermission.class));
        verify(rolePermissionRepository, never()).save(any());
        assertThat(result).isEmpty();
    }


    @Test
    void syncPermissions_unknownPermissionIdThrowsBadRequest() {
        UUID roleId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        when(roleService.findById(roleId)).thenReturn(role);
        when(permissionRepository.findAllById(anyCollection()))
                .thenReturn(List.of(keepPermission));

        assertThatThrownBy(() ->
                service.syncPermissions(
                        roleId,
                        UpdateRolePermissionsRequest.builder()
                                .permissionIds(List.of(
                                        keepPermission.getId(),
                                        missingId
                                ))
                                .build()
                )
        ).isInstanceOf(BadRequestException.class);

        verify(rolePermissionRepository, never()).delete(any());
        verify(rolePermissionRepository, never()).save(any());
    }


    @Test
    void syncPermissions_nullListRevokesEverything() {
        UUID roleId = UUID.randomUUID();
        when(roleService.findById(roleId)).thenReturn(role);
        when(permissionRepository.findAllById(anyCollection()))
                .thenReturn(List.of());
        when(rolePermissionRepository.findByRoleId(roleId))
                .thenReturn(List.of());

        Set<String> result = service.syncPermissions(
                roleId,
                UpdateRolePermissionsRequest.builder().build()
        );

        assertThat(result).isEmpty();
        verify(rolePermissionRepository, never()).save(any());
    }
}
