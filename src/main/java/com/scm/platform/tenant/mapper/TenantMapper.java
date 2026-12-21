package com.scm.platform.tenant.mapper;

import com.scm.platform.tenant.dto.res.TenantCreatedResponse;
import com.scm.platform.tenant.dto.res.TenantMigrationStatus;
import com.scm.platform.tenant.dto.res.TenantResponse;
import com.scm.platform.tenant.entity.Tenant;
import com.scm.tenant.provisioning.ProvisionedRootUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TenantMapper {

    @Mapping(target = "migration", source = "status")
    TenantResponse toResponse(Tenant tenant, TenantMigrationStatus status);

    @Mapping(target = "id", source = "tenant.id")
    @Mapping(target = "migration", source = "status")
    @Mapping(target = "rootUser", source = "rootUser")
    TenantCreatedResponse toCreatedResponse(
            Tenant tenant,
            ProvisionedRootUser rootUser,
            TenantMigrationStatus status
    );

    TenantCreatedResponse.RootUserResponse toRootUserResponse(
            ProvisionedRootUser rootUser
    );


    default LocalDateTime map(Instant instant) {
        if (instant == null) {
            return null;
        }

        return LocalDateTime.ofInstant(
                instant,
                ZoneId.systemDefault()
        );
    }
}