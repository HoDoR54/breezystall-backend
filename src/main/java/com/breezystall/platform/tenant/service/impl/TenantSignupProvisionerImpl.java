package com.breezystall.platform.tenant.service.impl;

import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.breezystall.platform.tenant.dto.req.TenantSignupRequest;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.enums.TenantStatus;
import com.breezystall.platform.tenant.repository.TenantRepository;
import com.breezystall.platform.tenant.service.TenantSignupProvisioner;
import com.breezystall.tenant.provisioning.TenantRootUserProvisioner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class TenantSignupProvisionerImpl implements TenantSignupProvisioner {

    private static final String DATABASE_NAME_PREFIX = "tenant_";
    private static final int MAX_DATABASE_NAME_LENGTH = 63;

    private final TenantRepository tenantRepository;
    private final TenantRootUserProvisioner tenantRootUserProvisioner;
    private final TenantMigrationRunner tenantMigrationRunner;


    @Override
    public String provision(
            TenantSignupRequest request,
            boolean mustChangePassword
    ) {

        String[] slugAndDatabaseName =
                resolveUniqueNames(request.getShopName());

        String slug = slugAndDatabaseName[0];
        String databaseName = slugAndDatabaseName[1];

        // CREATE DATABASE and Flyway cannot join this transaction — check
        // beforehand so rollback only drops a database we just created.
        boolean databaseExisted =
                tenantMigrationRunner.databaseExists(databaseName);

        Tenant tenant = Tenant.builder()
                .name(request.getShopName().trim())
                .slug(slug)
                .status(TenantStatus.ACTIVE)
                .contactEmail(request.getEmail().trim())
                .contactPhone(request.getPhone() == null
                        ? null
                        : request.getPhone().trim())
                .databaseName(databaseName)
                .build();

        Tenant saved = tenantRepository.save(tenant);

        String[] nameParts = splitName(request.getName().trim());

        try {
            tenantRootUserProvisioner.provisionOwner(
                    saved,
                    nameParts[0],
                    nameParts[1],
                    request.getEmail().trim(),
                    request.getPassword(),
                    mustChangePassword
            );
            return slug;
        } catch (RuntimeException ex) {
            compensateFailedProvisioning(databaseName, databaseExisted, ex);
            throw ex;
        }
    }


    /**
     * Finds a slug derived from the shop name that is free both as a slug and
     * as the derived database name, suffixing with -2, -3, … on collision.
     */
    private String[] resolveUniqueNames(String shopName) {

        String base = slugify(shopName);
        if (base.isBlank()) {
            base = "shop";
        }

        String slug = base;
        int suffix = 2;
        while (true) {
            String databaseName = databaseNameFor(slug);
            if (!tenantRepository.existsBySlug(slug)
                    && !tenantRepository.existsByDatabaseName(databaseName)) {
                return new String[]{slug, databaseName};
            }
            slug = base + "-" + suffix++;
        }
    }


    private String databaseNameFor(String slug) {

        // Slugs allow hyphens; database names don't — underscores instead.
        String name = DATABASE_NAME_PREFIX + slug.replace('-', '_');
        if (name.length() > MAX_DATABASE_NAME_LENGTH) {
            name = name.substring(0, MAX_DATABASE_NAME_LENGTH);
        }
        return name;
    }


    private String slugify(String value) {

        return value
                .trim()
                .toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-{2,}", "-");
    }


    /**
     * Splits a display name into first/last on the first space; a single-word
     * name becomes the first name with an empty last name.
     */
    private String[] splitName(String name) {

        int space = name.indexOf(' ');
        if (space < 0) {
            return new String[]{name, ""};
        }
        return new String[]{
                name.substring(0, space),
                name.substring(space + 1).trim()
        };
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
}
