package com.breezystall.platform.rbac.service;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.shared.exception.BusinessException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.platform.rbac.dto.req.CreatePlatformRoleRequest;
import com.breezystall.platform.rbac.dto.req.UpdatePlatformRoleRequest;
import com.breezystall.platform.rbac.entity.PlatformRole;
import com.breezystall.platform.rbac.repository.PlatformRolePermissionRepository;
import com.breezystall.platform.rbac.repository.PlatformRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.util.PageableUtils;
import org.springframework.data.domain.Page;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformRoleService {

    private static final String ROLE_NOT_FOUND = "ROLE_NOT_FOUND";

    private static final String SYSTEM_ROLE_PROTECTED = "SYSTEM_ROLE_PROTECTED";

    private static final String ROLE_IN_USE = "ROLE_IN_USE";

    private final PlatformRoleRepository repository;
    private final PlatformRolePermissionRepository rolePermissionRepository;


    @Audit(
            action = "CREATE",
            resource = "PLATFORM_ROLE",
            description = "Create a platform role",
            entityId = "#result.id"
    )
    public PlatformRole create(
            CreatePlatformRoleRequest request
    ) {

        PlatformRole role =
                PlatformRole.builder()
                        .name(request.name())
                        .description(request.description())
                        .system(request.system())
                        .active(request.active())
                        .build();


        return repository.save(role);
    }


    public PlatformRole findByName(String name) {

        return repository.findByName(name)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Platform role not found: " + name
                        )
                );
    }


    public boolean existsByName(String name) {

        return repository.existsByName(name);
    }


    public Page<PlatformRole> findAll(PageRequestDto request) {

        return repository.findAll(
                PageableUtils.from(request)
        );
    }


    public PlatformRole findById(UUID id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "PlatformRole",
                                id,
                                ROLE_NOT_FOUND
                        )
                );
    }


    @Audit(
            action = "UPDATE",
            resource = "PLATFORM_ROLE",
            description = "Update a platform role",
            entityId = "#id"
    )
    public PlatformRole update(
            UUID id,
            UpdatePlatformRoleRequest request
    ) {

        PlatformRole role = findById(id);

        if (role.isSystem()) {
            throw new BusinessException(
                    "System roles cannot be modified: " + role.getName(),
                    SYSTEM_ROLE_PROTECTED
            );
        }

        role.setName(request.name());
        role.setDescription(request.description());
        role.setActive(request.active());

        return repository.save(role);
    }


    @Transactional
    @Audit(
            action = "DELETE",
            resource = "PLATFORM_ROLE",
            description = "Delete a platform role",
            entityId = "#id"
    )
    public void delete(UUID id) {

        PlatformRole role = findById(id);

        if (role.isSystem()) {
            throw new BusinessException(
                    "System roles cannot be deleted: " + role.getName(),
                    SYSTEM_ROLE_PROTECTED
            );
        }

        if (!role.getUsers().isEmpty()) {
            throw new BusinessException(
                    "Role is assigned to " + role.getUsers().size()
                            + " user(s) and cannot be deleted: "
                            + role.getName(),
                    ROLE_IN_USE
            );
        }

        rolePermissionRepository.deleteByRoleId(id);
        repository.delete(role);
    }
}