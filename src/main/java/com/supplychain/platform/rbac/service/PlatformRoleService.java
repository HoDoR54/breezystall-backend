package com.supplychain.platform.rbac.service;

import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.platform.rbac.dto.req.CreatePlatformRoleRequest;
import com.supplychain.platform.rbac.dto.req.UpdatePlatformRoleRequest;
import com.supplychain.platform.rbac.entity.PlatformRole;
import com.supplychain.platform.rbac.repository.PlatformRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.util.PageableUtils;
import org.springframework.data.domain.Page;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformRoleService {

    private static final String ROLE_NOT_FOUND = "ROLE_NOT_FOUND";

    private final PlatformRoleRepository repository;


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


    public PlatformRole update(
            UUID id,
            UpdatePlatformRoleRequest request
    ) {

        PlatformRole role = findById(id);

        if (role.isSystem()) {
            throw new IllegalStateException(
                    "System roles cannot be modified: " + role.getName()
            );
        }

        role.setName(request.name());
        role.setDescription(request.description());
        role.setActive(request.active());

        return repository.save(role);
    }


    public void delete(UUID id) {

        PlatformRole role = findById(id);

        if (role.isSystem()) {
            throw new IllegalStateException(
                    "System roles cannot be deleted: " + role.getName()
            );
        }

        repository.delete(role);
    }
}