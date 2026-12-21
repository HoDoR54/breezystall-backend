package com.breezystall.common.infrastructure.persistence.datasource;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@Getter
@Setter
@ConfigurationProperties(prefix = "tenant.datasource")
public class TenantDataSourceProperties {

    private String host;
    private int port;
    private String username;
    private String password;

    private int maximumPoolSize = 10;
    private int minimumIdle = 2;
    private long idleTimeoutMs = 300_000;   // 5 min
    private long maxLifetimeMs = 1_800_000; // 30 min
    private long connectionTimeoutMs = 30_000;
}