package com.breezystall.common.infrastructure.persistence.datasource;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.util.HashMap;

@Configuration
public class DataSourceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource")
    public DataSourceProperties platformDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource platformDataSource(DataSourceProperties platformDataSourceProperties) {
        return platformDataSourceProperties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    @Bean
    @Primary
    public DataSource routingDataSource(
            DataSource platformDataSource,
            TenantDataSourceProvider tenantDataSourceProvider) {

        TenantRoutingDataSource routingDataSource =
                new TenantRoutingDataSource(platformDataSource, tenantDataSourceProvider);

        // Required by AbstractRoutingDataSource.afterPropertiesSet(); not
        // actually consulted since determineTargetDataSource() is overridden.
        routingDataSource.setTargetDataSources(new HashMap<>());
        routingDataSource.setDefaultTargetDataSource(platformDataSource);
        routingDataSource.afterPropertiesSet();

        return routingDataSource;
    }
}