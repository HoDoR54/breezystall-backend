package com.breezystall.common.infrastructure.persistence.migration;

import com.breezystall.common.infrastructure.persistence.datasource.TenantDataSourceProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfoService;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.regex.Pattern;

/**
 * Applies {@code db/migration/tenant} to a single tenant database.
 *
 * <p>Spring's Flyway auto-configuration only targets the master location
 * ({@code spring.flyway.locations=classpath:db/migration/master}), so every
 * tenant database needs its own independent migration run. Each database keeps
 * its own {@code flyway_schema_history}, so applied versions are tracked per
 * tenant rather than globally.
 *
 * <p>Connections are opened straight through {@link DriverManager} rather than
 * through the routing {@code DataSource}: routing resolves from the tenant
 * ThreadLocal, which is unset here, so it would silently return the master
 * database.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TenantMigrationRunner {

    private static final String TENANT_MIGRATION_LOCATION = "classpath:db/migration/tenant";

    private static final String DRIVER_CLASS_NAME = "org.postgresql.Driver";

    private static final String MAINTENANCE_DATABASE = "postgres";

    /**
     * Database names are interpolated into DDL, so they are restricted to a
     * plain identifier. Shared with {@code CreateTenantRequest} validation so
     * unsafe names are rejected with a 400 before reaching this runner.
     */
    public static final String SAFE_DATABASE_NAME_PATTERN = "[A-Za-z_][A-Za-z0-9_]*";

    private static final Pattern SAFE_IDENTIFIER =
            Pattern.compile(SAFE_DATABASE_NAME_PATTERN);

    private final TenantDataSourceProperties properties;

    /**
     * Creates the tenant database when it does not exist yet, then brings its
     * schema up to date. A no-op for an already migrated tenant.
     */
    public void migrate(String databaseName) {

        requireSafeIdentifier(databaseName);

        createDatabaseIfAbsent(databaseName);

        flyway(databaseName).migrate();

        log.info("Tenant database migrated: {}", databaseName);
    }

    /**
     * Read-only view of the tenant database's migration state. Unlike
     * {@link #migrate} this never creates the database — callers get a
     * connection failure when it does not exist.
     */
    public MigrationInfoService info(String databaseName) {

        requireSafeIdentifier(databaseName);

        return flyway(databaseName).info();
    }

    private Flyway flyway(String databaseName) {

        return Flyway.configure()
                .dataSource(tenantDataSource(databaseName))
                .locations(TENANT_MIGRATION_LOCATION)
                .baselineOnMigrate(true)
                .load();
    }

    private SimpleDriverDataSource tenantDataSource(String databaseName) {

        // The driver must be set explicitly: SimpleDriverDataSource does not infer it
        // from the JDBC URL. The postgres dependency is runtime scoped, so the
        // class is resolved by name at runtime rather than referenced here.
        SimpleDriverDataSource dataSource = new SimpleDriverDataSource();
        dataSource.setDriverClass(driverClass());
        dataSource.setUrl("jdbc:postgresql://%s:%d/%s".formatted(
                properties.getHost(),
                properties.getPort(),
                databaseName
        ));
        dataSource.setUsername(properties.getUsername());
        dataSource.setPassword(properties.getPassword());
        return dataSource;
    }

    @SuppressWarnings("unchecked")
    private Class<? extends Driver> driverClass() {
        try {
            return (Class<? extends Driver>) ClassUtils.forName(
                    DRIVER_CLASS_NAME,
                    TenantMigrationRunner.class.getClassLoader()
            );
        } catch (ClassNotFoundException ex) {
            throw new TenantMigrationException(
                    "JDBC driver not on the classpath: " + DRIVER_CLASS_NAME,
                    ex
            );
        }
    }

    private void createDatabaseIfAbsent(String databaseName) {

        if (databaseExists(databaseName)) {
            return;
        }

        // CREATE DATABASE cannot run inside a transaction, so this deliberately
        // uses a plain auto-commit connection to the maintenance database.
        try (Connection connection = DriverManager.getConnection(
                maintenanceUrl(),
                properties.getUsername(),
                properties.getPassword());
             Statement statement = connection.createStatement()) {

            statement.execute(
                    "CREATE DATABASE \"%s\"".formatted(databaseName)
            );

            log.info("Tenant database created: {}", databaseName);

        } catch (Exception ex) {
            throw new TenantMigrationException(
                    "Failed to create tenant database: " + databaseName,
                    ex
            );
        }
    }

    /**
     * Whether the tenant database exists on the server. Used by tenant
     * provisioning to decide whether a failed creation may safely drop the
     * database it just made.
     */
    public boolean databaseExists(String databaseName) {

        requireSafeIdentifier(databaseName);

        try (Connection connection = DriverManager.getConnection(
                maintenanceUrl(),
                properties.getUsername(),
                properties.getPassword());
             Statement statement = connection.createStatement()) {

            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT 1 FROM pg_database WHERE datname = '"
                            + databaseName.replace("'", "''") + "'")) {

                return resultSet.next();
            }

        } catch (Exception ex) {
            throw new TenantMigrationException(
                    "Failed to check for tenant database: " + databaseName,
                    ex
            );
        }
    }

    /**
     * Drops a tenant database. Destructive — callers must only invoke this for
     * databases they just created (see {@code TenantServiceImpl.create}
     * rollback compensation), never for a pre-existing one.
     */
    public void dropDatabase(String databaseName) {

        requireSafeIdentifier(databaseName);

        // DROP DATABASE cannot run inside a transaction or while sessions are
        // connected; WITH (FORCE) terminates them (PostgreSQL 13+).
        try (Connection connection = DriverManager.getConnection(
                maintenanceUrl(),
                properties.getUsername(),
                properties.getPassword());
             Statement statement = connection.createStatement()) {

            statement.execute(
                    "DROP DATABASE IF EXISTS \"%s\" WITH (FORCE)".formatted(databaseName)
            );

            log.info("Tenant database dropped: {}", databaseName);

        } catch (Exception ex) {
            throw new TenantMigrationException(
                    "Failed to drop tenant database: " + databaseName,
                    ex
            );
        }
    }

    private String maintenanceUrl() {
        return "jdbc:postgresql://%s:%d/%s".formatted(
                properties.getHost(),
                properties.getPort(),
                MAINTENANCE_DATABASE
        );
    }

    /**
     * The name is interpolated into DDL, so it is restricted to a plain
     * identifier rather than escaped. {@code CreateTenantRequest} validates
     * against the same pattern; this check remains as a backstop for names
     * already stored in the master database.
     */
    private void requireSafeIdentifier(String databaseName) {

        if (databaseName == null || !SAFE_IDENTIFIER.matcher(databaseName).matches()) {
            throw new TenantMigrationException(
                    "Invalid tenant database name: " + databaseName,
                    null
            );
        }
    }
}
