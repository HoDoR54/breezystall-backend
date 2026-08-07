package com.supplychain.common.infrastructure.persistence.datasource;

import com.supplychain.common.infrastructure.tenant.TenantContext;
import com.supplychain.common.infrastructure.tenant.TenantContextHolder;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;

public class TenantRoutingDataSource extends AbstractRoutingDataSource {

    private final DataSource platformDataSource;
    private final TenantDataSourceProvider tenantDataSourceProvider;

    public TenantRoutingDataSource(DataSource platformDataSource, TenantDataSourceProvider tenantDataSourceProvider) {
        this.platformDataSource = platformDataSource;
        this.tenantDataSourceProvider = tenantDataSourceProvider;
    }

    @Override
    protected Object determineCurrentLookupKey() {
        return TenantContextHolder.getTenantId();
    }

    @Override
    protected DataSource determineTargetDataSource() {
        TenantContext context = TenantContextHolder.getContext();
        if (context == null) {
            return platformDataSource;
        }
        return tenantDataSourceProvider.getDataSource(context);
    }
}