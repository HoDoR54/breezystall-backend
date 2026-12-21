package com.breezystall.platform.tenant.service.impl;

import com.breezystall.common.infrastructure.audit.Audit;
import com.breezystall.common.infrastructure.persistence.datasource.TenantDataSourceProvider;
import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.breezystall.common.shared.exception.DuplicateResourceException;
import com.breezystall.common.shared.exception.ResourceNotFoundException;
import com.breezystall.common.shared.util.PageMapper;
import com.breezystall.common.shared.web.pagination.PageRequestDto;
import com.breezystall.common.shared.web.pagination.PageResponseDto;
import com.breezystall.platform.tenant.dto.req.CreateTenantRequest;
import com.breezystall.platform.tenant.dto.req.UpdateTenantRequest;
import com.breezystall.platform.tenant.dto.res.MigrationCatalogEntry;
import com.breezystall.platform.tenant.dto.res.TenantCreatedResponse;
import com.breezystall.platform.tenant.dto.res.TenantMigrationResponse;
import com.breezystall.platform.tenant.dto.res.TenantResponse;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.enums.TenantStatus;
import com.breezystall.platform.tenant.mapper.TenantMapper;
import com.breezystall.platform.tenant.repository.TenantRepository;
import com.breezystall.platform.tenant.service.TenantMigrationService;
import com.breezystall.platform.tenant.service.TenantService;
import com.breezystall.tenant.provisioning.ProvisionedRootUser;
import com.breezystall.tenant.provisioning.TenantRootUserProvisioner;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final TenantMapper tenantMapper;
    private final TenantRootUserProvisioner tenantRootUserProvisioner;
    private final TenantMigrationRunner tenantMigrationRunner;
    private final TenantMigrationService tenantMigrationService;
    private final TenantDataSourceProvider tenantDataSourceProvider;


    @Override
    @Audit(
            action = "CREATE",
            resource = "TENANT",
            description = "Create a tenant",
            entityId = "#result.id()"
    )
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

            return tenantMapper.toCreatedResponse(
                    saved,
                    rootUser,
                    tenantMigrationService.status(saved.getDatabaseName())
            );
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

        Tenant tenant = findTenant(tenantId);

        return tenantMapper.toResponse(
                tenant,
                tenantMigrationService.status(tenant.getDatabaseName())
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
                        .map(this::toResponse)
        );
    }


    @Override
    @Audit(
            action = "UPDATE",
            resource = "TENANT",
            description = "Update a tenant",
            entityId = "#tenantId"
    )
    public TenantResponse update(
            UUID tenantId,
            UpdateTenantRequest request
    ) {

        Tenant tenant = findTenant(tenantId);


        tenant.setName(request.getName());
        tenant.setContactEmail(request.getContactEmail());
        tenant.setContactPhone(request.getContactPhone());


        return toResponse(
                tenantRepository.save(tenant)
        );
    }


    @Override
    @Audit(
            action = "SUSPEND",
            resource = "TENANT",
            description = "Suspend a tenant",
            entityId = "#tenantId"
    )
    public void suspend(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        tenant.setStatus(TenantStatus.SUSPENDED);

        tenantRepository.save(tenant);

        // Close the tenant's connection pool; TenantLookupService rejects
        // suspended tenants, and unsuspend recreates it lazily.
        tenantDataSourceProvider.evict(tenantId);
    }


    @Override
    @Audit(
            action = "UNSUSPEND",
            resource = "TENANT",
            description = "Unsuspend a tenant",
            entityId = "#tenantId"
    )
    public void unsuspend(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        tenant.setStatus(TenantStatus.ACTIVE);

        tenantRepository.save(tenant);
    }


    @Override
    @Audit(
            action = "MIGRATE",
            resource = "TENANT",
            description = "Migrate tenant database",
            entityId = "#tenantId"
    )
    public TenantResponse migrate(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        // Flyway is idempotent — already-current databases are a no-op.
        tenantMigrationRunner.migrate(tenant.getDatabaseName());

        return toResponse(tenant);
    }


    @Override
    @Transactional(readOnly = true)
    public List<TenantMigrationResponse> getMigrations(UUID tenantId) {

        Tenant tenant = findTenant(tenantId);

        return tenantMigrationService.migrations(tenant.getDatabaseName());
    }


    @Override
    @Transactional(readOnly = true)
    public List<MigrationCatalogEntry> getMigrationCatalog() {

        return tenantMigrationService.catalog();
    }


    private TenantResponse toResponse(Tenant tenant) {

        return tenantMapper.toResponse(
                tenant,
                tenantMigrationService.status(tenant.getDatabaseName())
        );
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