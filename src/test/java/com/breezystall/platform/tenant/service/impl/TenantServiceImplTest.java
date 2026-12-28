package com.breezystall.platform.tenant.service.impl;

import com.breezystall.common.infrastructure.mail.EmailService;
import com.breezystall.common.infrastructure.mail.EmailTemplateRenderer;
import com.breezystall.common.infrastructure.persistence.datasource.TenantDataSourceProvider;
import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationRunner;
import com.breezystall.platform.tenant.dto.req.CreateTenantRequest;
import com.breezystall.platform.tenant.dto.res.TenantMigrationResponse;
import com.breezystall.platform.tenant.dto.res.TenantMigrationStatus;
import com.breezystall.platform.tenant.dto.res.TenantResponse;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.platform.tenant.enums.TenantStatus;
import com.breezystall.platform.tenant.mapper.TenantMapper;
import com.breezystall.platform.tenant.repository.TenantRepository;
import com.breezystall.platform.tenant.service.TenantMigrationService;
import com.breezystall.tenant.provisioning.ProvisionedRootUser;
import com.breezystall.tenant.provisioning.TenantRootUserProvisioner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantMapper tenantMapper;

    @Mock
    private TenantRootUserProvisioner tenantRootUserProvisioner;

    @Mock
    private TenantMigrationRunner tenantMigrationRunner;

    @Mock
    private TenantMigrationService tenantMigrationService;

    @Mock
    private TenantDataSourceProvider tenantDataSourceProvider;

    @Mock
    private EmailService emailService;

    @Mock
    private EmailTemplateRenderer emailTemplateRenderer;

    @InjectMocks
    private TenantServiceImpl tenantService;

    private CreateTenantRequest createRequest;
    private Tenant tenant;

    @BeforeEach
    void setUp() {

        createRequest = new CreateTenantRequest();
        createRequest.setName("Test School");
        createRequest.setContactEmail("admin@test.edu");
        createRequest.setDatabaseName("tenant_test_1");

        tenant = Tenant.builder()
                .name("Test School")
                .slug("test-school")
                .status(TenantStatus.ACTIVE)
                .databaseName("tenant_test_1")
                .build();
    }

    private void stubSave() {

        when(tenantRepository.save(any(Tenant.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createDropsNewDatabaseWhenProvisioningFails() {

        stubSave();
        when(tenantMigrationRunner.databaseExists("tenant_test_1"))
                .thenReturn(false);
        when(tenantRootUserProvisioner.provision(any(Tenant.class)))
                .thenThrow(new RuntimeException("migration failed"));

        assertThatThrownBy(() -> tenantService.create(createRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("migration failed");

        verify(tenantMigrationRunner).dropDatabase("tenant_test_1");
    }

    @Test
    void createKeepsPreExistingDatabaseWhenProvisioningFails() {

        stubSave();
        when(tenantMigrationRunner.databaseExists("tenant_test_1"))
                .thenReturn(true);
        when(tenantRootUserProvisioner.provision(any(Tenant.class)))
                .thenThrow(new RuntimeException("root user failed"));

        assertThatThrownBy(() -> tenantService.create(createRequest))
                .isInstanceOf(RuntimeException.class);

        verify(tenantMigrationRunner, never()).dropDatabase(any());
    }

    @Test
    void createDoesNotDropDatabaseOnSuccess() {

        stubSave();
        when(tenantMigrationRunner.databaseExists("tenant_test_1"))
                .thenReturn(false);
        when(tenantRootUserProvisioner.provision(any(Tenant.class)))
                .thenReturn(
                        new ProvisionedRootUser(
                                UUID.randomUUID(),
                                "root@test.edu",
                                "temp-password"
                        )
                );

        tenantService.create(createRequest);

        verify(tenantMigrationRunner, never()).dropDatabase(any());
    }

    @Test
    void createSendsRootCredentialsEmail() {

        stubSave();
        when(tenantMigrationRunner.databaseExists("tenant_test_1"))
                .thenReturn(false);
        when(tenantRootUserProvisioner.provision(any(Tenant.class)))
                .thenReturn(
                        new ProvisionedRootUser(
                                UUID.randomUUID(),
                                "root@test.edu",
                                "temp-password"
                        )
                );
        when(emailTemplateRenderer.render(eq("tenant-root-credentials"), any()))
                .thenReturn("<html></html>");

        tenantService.create(createRequest);

        verify(emailService).sendHtmlEmail(
                eq("root@test.edu"),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void createStillSucceedsWhenCredentialsEmailFails() {

        stubSave();
        when(tenantMigrationRunner.databaseExists("tenant_test_1"))
                .thenReturn(false);
        when(tenantRootUserProvisioner.provision(any(Tenant.class)))
                .thenReturn(
                        new ProvisionedRootUser(
                                UUID.randomUUID(),
                                "root@test.edu",
                                "temp-password"
                        )
                );
        when(emailTemplateRenderer.render(eq("tenant-root-credentials"), any()))
                .thenThrow(new RuntimeException("smtp down"));

        assertThatCode(() -> tenantService.create(createRequest))
                .doesNotThrowAnyException();

        verify(tenantMigrationRunner, never()).dropDatabase(any());
    }

    @Test
    void suspendEvictsTenantConnectionPool() {

        UUID tenantId = UUID.randomUUID();
        tenant.setId(tenantId);

        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));

        tenantService.suspend(tenantId);

        assertThat(tenant.getStatus()).isEqualTo(TenantStatus.SUSPENDED);
        verify(tenantDataSourceProvider).evict(tenantId);
    }

    @Test
    void unsuspendDoesNotEvictTenantConnectionPool() {

        UUID tenantId = UUID.randomUUID();
        tenant.setStatus(TenantStatus.SUSPENDED);
        tenant.setId(tenantId);

        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));

        tenantService.unsuspend(tenantId);

        assertThat(tenant.getStatus()).isEqualTo(TenantStatus.ACTIVE);
        verify(tenantDataSourceProvider, never()).evict(any());
    }

    @Test
    void migrateRunsTenantMigrations() {

        UUID tenantId = UUID.randomUUID();
        tenant.setId(tenantId);

        TenantResponse response = org.mockito.Mockito.mock(TenantResponse.class);

        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        when(tenantMapper.toResponse(eq(tenant), any()))
                .thenReturn(response);

        assertThat(tenantService.migrate(tenantId)).isSameAs(response);

        verify(tenantMigrationRunner).migrate("tenant_test_1");
    }

    @Test
    void getByIdPassesMigrationStatusToMapper() {

        UUID tenantId = UUID.randomUUID();
        tenant.setId(tenantId);

        TenantMigrationStatus status = TenantMigrationStatus.builder().build();
        TenantResponse response = org.mockito.Mockito.mock(TenantResponse.class);

        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        when(tenantMigrationService.status("tenant_test_1"))
                .thenReturn(status);
        when(tenantMapper.toResponse(tenant, status))
                .thenReturn(response);

        assertThat(tenantService.getById(tenantId)).isSameAs(response);
    }

    @Test
    void getMigrationsDelegatesToMigrationService() {

        UUID tenantId = UUID.randomUUID();
        tenant.setId(tenantId);

        java.util.List<TenantMigrationResponse> migrations = java.util.List.of();

        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        when(tenantMigrationService.migrations("tenant_test_1"))
                .thenReturn(migrations);

        assertThat(tenantService.getMigrations(tenantId)).isSameAs(migrations);
    }

    @Test
    void migrateReturnsNotFoundForUnknownTenant() {

        UUID tenantId = UUID.randomUUID();

        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> tenantService.migrate(tenantId))
                .isInstanceOf(com.breezystall.common.shared.exception.ResourceNotFoundException.class);

        verify(tenantMigrationRunner, never()).migrate(any());
    }
}
