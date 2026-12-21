package com.breezystall.platform.tenant.mapper;

import com.breezystall.platform.tenant.dto.res.TenantCreatedResponse;
import com.breezystall.platform.tenant.dto.res.TenantMigrationStatus;
import com.breezystall.platform.tenant.dto.res.TenantResponse;
import com.breezystall.platform.tenant.entity.Tenant;
import com.breezystall.tenant.provisioning.ProvisionedRootUser;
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