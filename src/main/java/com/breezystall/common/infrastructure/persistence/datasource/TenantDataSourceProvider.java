package com.breezystall.common.infrastructure.persistence.datasource;

import com.breezystall.common.infrastructure.tenant.TenantContext;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class TenantDataSourceProvider {

    private final TenantDataSourceProperties properties;
    private final Map<UUID, HikariDataSource> cache = new ConcurrentHashMap<>();

    public DataSource getDataSource(TenantContext context) {
        return cache.computeIfAbsent(context.getTenantId(), id -> build(context));
    }

    /** Call when a tenant is suspended or its database is removed. */
    public void evict(UUID tenantId) {
        HikariDataSource dataSource = cache.remove(tenantId);
        if (dataSource != null) {
            dataSource.close();
        }
    }

    private HikariDataSource build(TenantContext context) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://%s:%d/%s".formatted(
                properties.getHost(), properties.getPort(), context.getDatabaseName()));
        config.setUsername(properties.getUsername());
        config.setPassword(properties.getPassword());
        config.setMaximumPoolSize(properties.getMaximumPoolSize());
        config.setMinimumIdle(properties.getMinimumIdle());
        config.setIdleTimeout(properties.getIdleTimeoutMs());
        config.setMaxLifetime(properties.getMaxLifetimeMs());
        config.setConnectionTimeout(properties.getConnectionTimeoutMs());
        config.setPoolName("tenant-" + context.getSlug());
        return new HikariDataSource(config);
    }
}