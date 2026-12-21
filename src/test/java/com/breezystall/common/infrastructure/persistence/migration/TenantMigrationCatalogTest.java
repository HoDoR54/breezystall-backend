package com.breezystall.common.infrastructure.persistence.migration;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TenantMigrationCatalogTest {

    private final TenantMigrationCatalog catalog = new TenantMigrationCatalog();

    @Test
    void allListsClasspathTenantMigrationsInVersionOrder() {

        List<TenantMigrationCatalog.Entry> entries = catalog.all();

        assertThat(entries).isNotEmpty();
        assertThat(entries).extracting(TenantMigrationCatalog.Entry::version)
                .containsExactly("1", "2", "3", "4");
        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.description()).isNotBlank();
            assertThat(entry.type()).isEqualTo("SQL");
            assertThat(entry.script()).startsWith("V").endsWith(".sql");
        });
    }
}
