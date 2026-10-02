package com.supplychain.platform.tenant.service.impl;

import com.supplychain.common.shared.exception.DuplicateResourceException;
import com.supplychain.common.shared.exception.ResourceNotFoundException;
import com.supplychain.common.shared.util.PageMapper;
import com.supplychain.common.shared.web.pagination.PageRequestDto;
import com.supplychain.common.shared.web.pagination.PageResponseDto;
import com.supplychain.platform.tenant.dto.req.CreateTenantRequest;
import com.supplychain.platform.tenant.dto.req.UpdateTenantRequest;
import com.supplychain.platform.tenant.dto.res.TenantCreatedResponse;
import com.supplychain.platform.tenant.dto.res.TenantResponse;
import com.supplychain.platform.tenant.entity.Tenant;
import com.supplychain.platform.tenant.enums.TenantStatus;
import com.supplychain.platform.tenant.mapper.TenantMapper;
import com.supplychain.platform.tenant.repository.TenantRepository;
import com.supplychain.platform.tenant.service.TenantService;
import com.supplychain.tenant.provisioning.ProvisionedRootUser;
import com.supplychain.tenant.provisioning.TenantRootUserProvisioner;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final TenantMapper tenantMapper;
    private final TenantRootUserProvisioner tenantRootUserProvisioner;


    @Override
    public TenantCreatedResponse create(CreateTenantRequest request) {

        String slug = generateSlug(request.getName());

        if (tenantRepository.existsBySlug(slug)) {
            throw DuplicateResourceException.of(
                    "tenant slug",
                    slug,
                    "TENANT_SLUG_ALREADY_EXISTS"
            );
        }

        if (tenantRepository.existsByDatabaseName(request.getDatabaseName())) {
            throw DuplicateResourceException.of(
                    "database name",
                    request.getDatabaseName(),
                    "TENANT_DATABASE_ALREADY_EXISTS"
            );
        }


        Tenant tenant = Tenant.builder()
                .name(request.getName())
                .slug(slug)
                .status(TenantStatus.ACTIVE)
                .contactEmail(request.getContactEmail())
                .contactPhone(request.getContactPhone())
                .databaseName(request.getDatabaseName())
                .build();


        Tenant saved =
                tenantRepository.save(tenant);

        // Creates and migrates the tenant database, then inserts the ROOT user.
        // Runs inside this master transaction, so a later rollback here would
        // leave the tenant database behind.
        ProvisionedRootUser rootUser =
                tenantRootUserProvisioner.provision(saved);


        return tenantMapper.toCreatedResponse(saved, rootUser);
    }


    @Override
    @Transactional(readOnly = true)
    public TenantResponse getById(UUID tenantId) {

        return tenantMapper.toResponse(
                findTenant(tenantId)
        );
    }


    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<TenantResponse> getAll(
            PageRequestDto request
    ) {

        Sort sort = Sort.by(
                request.getDirection(),
                request.getSortBy()
        );


        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                sort
        );


        return PageMapper.from(
                tenantRepository.findAll(pageable)
                        .map(tenantMapper::toResponse)
        );
    }


    @Override
    public TenantResponse update(
            UUID tenantId,
            UpdateTenantRequest request
    ) {

        Tenant tenant = findTenant(tenantId);


        tenant.setName(request.getName());
        tenant.setContactEmail(request.getContactEmail());
        tenant.setContactPhone(request.getContactPhone());


        return tenantMapper.toResponse(
                tenantRepository.save(tenant)
        );
    }


    @Override
    public void suspend(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        tenant.setStatus(TenantStatus.SUSPENDED);

        tenantRepository.save(tenant);
    }


    @Override
    public void unsuspend(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        tenant.setStatus(TenantStatus.ACTIVE);

        tenantRepository.save(tenant);
    }


    private Tenant findTenant(UUID tenantId) {

        return tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        ResourceNotFoundException.of(
                                "Tenant",
                                tenantId,
                                "TENANT_NOT_FOUND"
                        )
                );
    }


    private String generateSlug(String value) {

        return value
                .trim()
                .toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-{2,}", "-");
    }
}