package com.breezystall.platform.tenant.service;

import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationCatalog;
import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.breezystall.platform.tenant.dto.res.MigrationCatalogEntry;
import com.breezystall.platform.tenant.dto.res.TenantMigrationResponse;
import com.breezystall.platform.tenant.dto.res.TenantMigrationStatus;
import com.breezystall.platform.tenant.enums.TenantMigrationState;
import lombok.RequiredArgsConstructor;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationInfoService;
import org.flywaydb.core.api.MigrationState;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * Read-only view of a tenant database's Flyway migration state, used to embed
 * a {@link TenantMigrationStatus} in tenant responses and to serve the
 * per-tenant migrations endpoint.
 *
 * <p>Every call opens a fresh connection to the tenant database through
 * {@link TenantMigrationRunner#info} — the routing {@code DataSource} is not
 * involved, so this works for platform requests with no tenant context.
 */
@Service
@RequiredArgsConstructor
public class TenantMigrationService {

    private final TenantMigrationRunner tenantMigrationRunner;

    private final TenantMigrationCatalog tenantMigrationCatalog;

    /**
     * Migration summary for embedding in tenant responses. Never throws for
     * an unreachable or missing database — it reports
     * {@link TenantMigrationState#UNAVAILABLE} instead, so one broken tenant
     * cannot fail a whole tenant listing.
     */
    public TenantMigrationStatus status(String databaseName) {

        try {
            MigrationInfoService info =
                    tenantMigrationRunner.info(databaseName);

            MigrationInfo[] all = info.all();
            MigrationInfo[] pending = info.pending();
            MigrationInfo current = info.current();

            TenantMigrationState state = migrationState(all, pending);

            return TenantMigrationStatus.builder()
                    .lastMigrationId(versionOf(current))
                    .lastMigration(current == null ? null : current.getDescription())
                    .lastMigratedAt(installedOnOf(current))
                    .behindBy(pending.length)
                    .appliedCount(all.length - pending.length)
                    .totalCount(all.length)
                    .state(state)
                    .build();

        } catch (RuntimeException ex) {
            return TenantMigrationStatus.builder()
                    .state(TenantMigrationState.UNAVAILABLE)
                    .build();
        }
    }

    /**
     * The tenant migration scripts shipped on the classpath, with no
     * per-database state — the catalog every tenant database is migrated
     * towards.
     */
    public List<MigrationCatalogEntry> catalog() {

        return tenantMigrationCatalog.all().stream()
                .map(entry -> new MigrationCatalogEntry(
                        entry.version(),
                        entry.description(),
                        entry.type(),
                        entry.script()
                ))
                .toList();
    }

    /**
     * Full migration list for the per-tenant endpoint. Unlike
     * {@link #status}, failures propagate: an operator asking for the
     * migration list of a broken database should see the error, not an
     * empty list that looks like "no migrations".
     */
    public List<TenantMigrationResponse> migrations(String databaseName) {

        return Arrays.stream(tenantMigrationRunner.info(databaseName).all())
                .map(TenantMigrationService::toResponse)
                .toList();
    }

    private static TenantMigrationState migrationState(
            MigrationInfo[] all,
            MigrationInfo[] pending
    ) {

        boolean failed = Arrays.stream(all)
                .anyMatch(info -> info.getState() == MigrationState.FAILED);

        if (failed) {
            return TenantMigrationState.FAILED;
        }

        return pending.length == 0
                ? TenantMigrationState.UP_TO_DATE
                : TenantMigrationState.PENDING_MIGRATIONS;
    }

    private static TenantMigrationResponse toResponse(MigrationInfo info) {

        return new TenantMigrationResponse(
                versionOf(info),
                info.getDescription(),
                info.getType() == null ? null : info.getType().name(),
                info.getState() == null ? null : info.getState().name(),
                info.getInstalledRank(),
                installedOnOf(info),
                info.getExecutionTime()
        );
    }

    private static String versionOf(MigrationInfo info) {

        return info == null || info.getVersion() == null
                ? null
                : info.getVersion().toString();
    }

    private static LocalDateTime installedOnOf(MigrationInfo info) {

        if (info == null || info.getInstalledOn() == null) {
            return null;
        }

        Date installedOn = info.getInstalledOn();

        return LocalDateTime.ofInstant(
                installedOn.toInstant(),
                ZoneId.systemDefault()
        );
    }
}
