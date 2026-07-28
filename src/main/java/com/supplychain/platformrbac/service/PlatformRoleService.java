package com.supplychain.platformrbac.service;

import com.supplychain.common.exception.ResourceNotFoundException;
import com.supplychain.platformrbac.dto.req.CreatePlatformRoleRequest;
import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformrbac.repository.PlatformRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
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


    public List<PlatformRole> findAll() {

        return repository.findAll();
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
}