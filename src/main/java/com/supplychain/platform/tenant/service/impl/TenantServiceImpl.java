package com.supplychain.platform.tenant.service.impl;

import com.supplychain.common.infrastructure.persistence.datasource.TenantDataSourceProvider;
import com.supplychain.common.infrastructure.persistence.migration.TenantMigrationRunner;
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
    private final TenantMigrationRunner tenantMigrationRunner;
    private final TenantDataSourceProvider tenantDataSourceProvider;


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


        // CREATE DATABASE and Flyway cannot join this transaction — check
        // beforehand so rollback only drops a database we just created.
        boolean databaseExisted =
                tenantMigrationRunner.databaseExists(request.getDatabaseName());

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
        // leave the tenant database behind — compensate by dropping it, but only
        // when it did not exist before provisioning.
        try {
            ProvisionedRootUser rootUser =
                    tenantRootUserProvisioner.provision(saved);

            return tenantMapper.toCreatedResponse(saved, rootUser);
        } catch (RuntimeException ex) {
            compensateFailedProvisioning(
                    request.getDatabaseName(),
                    databaseExisted,
                    ex
            );
            throw ex;
        }
    }


    private void compensateFailedProvisioning(
            String databaseName,
            boolean databaseExisted,
            RuntimeException cause
    ) {

        if (databaseExisted) {
            return;
        }

        try {
            tenantMigrationRunner.dropDatabase(databaseName);
        } catch (RuntimeException dropEx) {
            cause.addSuppressed(dropEx);
        }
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

        // Close the tenant's connection pool; TenantLookupService rejects
        // suspended tenants, and unsuspend recreates it lazily.
        tenantDataSourceProvider.evict(tenantId);
    }


    @Override
    public void unsuspend(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        tenant.setStatus(TenantStatus.ACTIVE);

        tenantRepository.save(tenant);
    }


    @Override
    public TenantResponse migrate(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        // Flyway is idempotent — already-current databases are a no-op.
        tenantMigrationRunner.migrate(tenant.getDatabaseName());

        return tenantMapper.toResponse(tenant);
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