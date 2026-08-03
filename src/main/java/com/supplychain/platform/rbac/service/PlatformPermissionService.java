package com.supplychain.platform.rbac.service;

import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.platform.rbac.definition.PermissionDefinition;
import com.supplychain.platform.rbac.dto.req.CreatePlatformPermissionRequest;
import com.supplychain.platform.rbac.dto.req.UpdatePlatformPermissionRequest;
import com.supplychain.platform.rbac.entity.PlatformPermission;
import com.supplychain.platform.rbac.repository.PlatformPermissionRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.util.PageableUtils;
import org.springframework.data.domain.Page;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformPermissionService {

    private static final String PERMISSION_NOT_FOUND = "PERMISSION_NOT_FOUND";

    private final PlatformPermissionRepository repository;


    public PlatformPermission create(
            CreatePlatformPermissionRequest request
    ) {

        PlatformPermission permission =
                PlatformPermission.builder()
                        .resource(request.resource())
                        .action(request.action())
                        .description(request.description())
                        .build();


        return repository.save(permission);
    }


    public PlatformPermission findByResourceAndAction(
            String resource,
            String action
    ) {

        return repository.findByResourceAndAction(resource, action)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Permission not found: "
                                        + resource
                                        + ":"
                                        + action
                        )
                );
    }


    public boolean existsByResourceAndAction(
            String resource,
            String action
    ) {

        return repository.existsByResourceAndAction(
                resource,
                action
        );
    }


    public Page<PlatformPermission> findAll(PageRequestDto request) {

        return repository.findAll(
                PageableUtils.from(request)
        );
    }


    public PlatformPermission findById(UUID id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "PlatformPermission",
                                id,
                                PERMISSION_NOT_FOUND
                        )
                );
    }


    public PlatformPermission update(
            UUID id,
            UpdatePlatformPermissionRequest request
    ) {

        PlatformPermission permission = findById(id);

        permission.setResource(request.resource());
        permission.setAction(request.action());
        permission.setDescription(request.description());

        return repository.save(permission);
    }


    public void delete(UUID id) {

        repository.delete(findById(id));
    }

    @Transactional
    public void createIfNotExists(PermissionDefinition definition) {

        if (existsByResourceAndAction(
                definition.resource(),
                definition.action())) {
            return;
        }

        repository.save(
                PlatformPermission.builder()
                        .resource(definition.resource())
                        .action(definition.action())
                        .description(definition.description())
                        .build()
        );
    }
}