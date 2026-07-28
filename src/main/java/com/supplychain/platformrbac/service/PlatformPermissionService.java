package com.supplychain.platformrbac.service;

import com.supplychain.platformrbac.entity.PlatformPermission;
import com.supplychain.platformrbac.repository.PlatformPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlatformPermissionService {

    private final PlatformPermissionRepository repository;

    public PlatformPermission save(PlatformPermission permission) {
        return repository.save(permission);
    }

    public PlatformPermission findByResourceAndAction(
            String resource,
            String action
    ) {
        return repository.findByResourceAndAction(resource, action)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Permission not found: " +
                                        resource + ":" + action
                        )
                );
    }

    public boolean existsByResourceAndAction(
            String resource,
            String action
    ) {
        return repository.existsByResourceAndAction(resource, action);
    }

    public List<PlatformPermission> findAll() {
        return repository.findAll();
    }
}