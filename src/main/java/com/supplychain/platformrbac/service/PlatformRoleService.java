package com.supplychain.platformrbac.service;

import com.supplychain.platformrbac.entity.PlatformRole;
import com.supplychain.platformrbac.repository.PlatformRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlatformRoleService {

    private final PlatformRoleRepository repository;

    public PlatformRole save(PlatformRole role) {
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
}