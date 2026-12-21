package com.breezystall.platform.tenant.dto.req;

import com.breezystall.common.infrastructure.persistence.migration.TenantMigrationRunner;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateTenantRequest {

    @NotBlank(message = "Tenant name is required")
    private String name;

    @NotBlank(message = "Contact email is required")
    @Email(message = "Invalid contact email")
    private String contactEmail;

    private String contactPhone;

    @NotBlank(message = "Database name is required")
    @Size(max = 63, message = "Database name must be at most 63 characters")
    @Pattern(
            regexp = TenantMigrationRunner.SAFE_DATABASE_NAME_PATTERN,
            message = "Database name must start with a letter or underscore and contain only letters, digits, and underscores"
    )
    private String databaseName;
}