package com.supplychain.platform.rbac.service;

import com.supplychain.platform.rbac.dto.req.CreatePlatformPermissionRequest;
import com.supplychain.platform.rbac.entity.PlatformPermission;
import com.supplychain.platform.rbac.repository.PlatformPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlatformPermissionService {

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


    public List<PlatformPermission> findAll() {

        return repository.findAll();
    }
}