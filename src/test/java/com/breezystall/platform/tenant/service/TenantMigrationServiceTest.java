package com.breezystall.platform.tenant.service;

import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationCatalog;
import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationException;
import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.breezystall.platform.tenant.dto.res.TenantMigrationResponse;
import com.breezystall.platform.tenant.dto.res.TenantMigrationStatus;
import com.breezystall.platform.tenant.enums.TenantMigrationState;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationInfoService;
import org.flywaydb.core.api.MigrationState;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.extensibility.MigrationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantMigrationServiceTest {

    private static final String DATABASE = "tenant_test_1";

    @Mock
    private TenantMigrationRunner tenantMigrationRunner;

    @Mock
    private MigrationInfoService migrationInfoService;

    @Mock
    private TenantMigrationCatalog tenantMigrationCatalog;

    @InjectMocks
    private TenantMigrationService tenantMigrationService;

    private MigrationInfo migration(
            String version,
            MigrationState state
    ) {

        MigrationInfo info = org.mockito.Mockito.mock(MigrationInfo.class);
        MigrationType type = org.mockito.Mockito.mock(MigrationType.class);
        org.mockito.Mockito.lenient().when(type.name()).thenReturn("SQL");
        org.mockito.Mockito.lenient()
                .when(info.getVersion()).thenReturn(MigrationVersion.fromVersion(version));
        org.mockito.Mockito.lenient()
                .when(info.getDescription()).thenReturn("migration " + version);
        org.mockito.Mockito.lenient().when(info.getType()).thenReturn(type);
        org.mockito.Mockito.lenient().when(info.getState()).thenReturn(state);
        org.mockito.Mockito.lenient()
                .when(info.getInstalledRank()).thenReturn(Integer.valueOf(version));
        org.mockito.Mockito.lenient()
                .when(info.getInstalledOn()).thenReturn(new Date(0));
        org.mockito.Mockito.lenient().when(info.getExecutionTime()).thenReturn(12);
        return info;
    }

    private void stubInfo(
            MigrationInfo[] all,
            MigrationInfo[] pending,
            MigrationInfo current
    ) {

        when(tenantMigrationRunner.info(DATABASE))
                .thenReturn(migrationInfoService);
        when(migrationInfoService.all()).thenReturn(all);
        when(migrationInfoService.pending()).thenReturn(pending);
        when(migrationInfoService.current()).thenReturn(current);
    }

    @Test
    void statusReportsUpToDateTenant() {

        MigrationInfo v1 = migration("1", MigrationState.SUCCESS);
        MigrationInfo v2 = migration("2", MigrationState.SUCCESS);

        stubInfo(new MigrationInfo[]{v1, v2}, new MigrationInfo[]{}, v2);

        TenantMigrationStatus status =
                tenantMigrationService.status(DATABASE);

        assertThat(status.getState()).isEqualTo(TenantMigrationState.UP_TO_DATE);
        assertThat(status.getLastMigrationId()).isEqualTo("2");
        assertThat(status.getLastMigration()).isEqualTo("migration 2");
        assertThat(status.getLastMigratedAt()).isNotNull();
        assertThat(status.getBehindBy()).isZero();
        assertThat(status.getAppliedCount()).isEqualTo(2);
        assertThat(status.getTotalCount()).isEqualTo(2);
    }

    @Test
    void statusReportsPendingMigrations() {

        MigrationInfo v1 = migration("1", MigrationState.SUCCESS);
        MigrationInfo v2 = migration("2", MigrationState.PENDING);

        stubInfo(new MigrationInfo[]{v1, v2}, new MigrationInfo[]{v2}, v1);

        TenantMigrationStatus status =
                tenantMigrationService.status(DATABASE);

        assertThat(status.getState())
                .isEqualTo(TenantMigrationState.PENDING_MIGRATIONS);
        assertThat(status.getBehindBy()).isEqualTo(1);
        assertThat(status.getAppliedCount()).isEqualTo(1);
        assertThat(status.getTotalCount()).isEqualTo(2);
    }

    @Test
    void statusReportsFailedMigration() {

        MigrationInfo v1 = migration("1", MigrationState.SUCCESS);
        MigrationInfo v2 = migration("2", MigrationState.FAILED);

        stubInfo(new MigrationInfo[]{v1, v2}, new MigrationInfo[]{}, v1);

        TenantMigrationStatus status =
                tenantMigrationService.status(DATABASE);

        assertThat(status.getState()).isEqualTo(TenantMigrationState.FAILED);
    }

    @Test
    void statusIsUnavailableWhenDatabaseIsUnreachable() {

        when(tenantMigrationRunner.info(DATABASE))
                .thenThrow(new TenantMigrationException("no database", null));

        TenantMigrationStatus status =
                tenantMigrationService.status(DATABASE);

        assertThat(status.getState()).isEqualTo(TenantMigrationState.UNAVAILABLE);
        assertThat(status.getLastMigrationId()).isNull();
        assertThat(status.getBehindBy()).isZero();
    }

    @Test
    void migrationsMapsFlywayInfoToResponse() {

        MigrationInfo v1 = migration("1", MigrationState.SUCCESS);
        MigrationInfo v2 = migration("2", MigrationState.PENDING);

        when(tenantMigrationRunner.info(DATABASE))
                .thenReturn(migrationInfoService);
        when(migrationInfoService.all())
                .thenReturn(new MigrationInfo[]{v1, v2});

        List<TenantMigrationResponse> migrations =
                tenantMigrationService.migrations(DATABASE);

        assertThat(migrations).hasSize(2);

        TenantMigrationResponse first = migrations.get(0);
        assertThat(first.version()).isEqualTo("1");
        assertThat(first.description()).isEqualTo("migration 1");
        assertThat(first.type()).isEqualTo("SQL");
        assertThat(first.state()).isEqualTo("SUCCESS");
        assertThat(first.installedRank()).isEqualTo(1);
        assertThat(first.installedOn()).isNotNull();
        assertThat(first.executionTime()).isEqualTo(12);

        assertThat(migrations.get(1).state()).isEqualTo("PENDING");
    }

    @Test
    void migrationsPropagatesFailure() {

        when(tenantMigrationRunner.info(DATABASE))
                .thenThrow(new TenantMigrationException("no database", null));

        assertThatThrownBy(() -> tenantMigrationService.migrations(DATABASE))
                .isInstanceOf(TenantMigrationException.class);
    }
}
