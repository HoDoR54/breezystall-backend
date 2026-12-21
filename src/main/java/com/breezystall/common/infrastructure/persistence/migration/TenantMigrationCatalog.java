package com.breezystall.common.infrastructure.persistence.migration;

import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.api.MigrationVersion;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Catalog of the tenant schema migrations shipped on the classpath
 * ({@code db/migration/tenant}), independent of any tenant database. Unlike
 * {@link TenantMigrationRunner#info} this never touches a database — it only
 * lists what Flyway <em>would</em> apply, so entries carry no applied state.
 */
@Component
@Slf4j
public class TenantMigrationCatalog {

    private static final String LOCATION = "classpath*:db/migration/tenant/";

    /**
     * Flyway naming: {@code V<version>__<description>.<ext>} for versioned
     * migrations, {@code R__<description>.<ext>} for repeatable ones.
     * Underscores in the version become dots ({@code V1_2} → {@code 1.2});
     * underscores in the description become spaces, matching what Flyway
     * records in {@code flyway_schema_history}.
     */
    private static final Pattern SCRIPT_NAME =
            Pattern.compile("^([VR])([0-9]+(?:_[0-9]+)*)?__(.+)\\.(sql|java)$");

    private volatile List<Entry> entries;

    /**
     * All tenant migrations on the classpath, sorted by version (repeatable
     * migrations, which have no version, sort last by name).
     */
    public List<Entry> all() {

        List<Entry> result = entries;

        if (result == null) {
            synchronized (this) {
                result = entries;
                if (result == null) {
                    result = scan();
                    entries = result;
                }
            }
        }

        return result;
    }

    private List<Entry> scan() {

        List<Entry> scanned = new ArrayList<>();

        try {
            for (Resource resource :
                    new PathMatchingResourcePatternResolver().getResources(LOCATION + "*")) {

                String filename = resource.getFilename();

                if (filename == null) {
                    continue;
                }

                Matcher matcher = SCRIPT_NAME.matcher(filename);

                if (!matcher.matches()) {
                    log.warn("Skipping unrecognized tenant migration file: {}", filename);
                    continue;
                }

                String kind = matcher.group(1);
                String version = matcher.group(2);

                scanned.add(new Entry(
                        "V".equals(kind) ? version.replace('_', '.') : null,
                        matcher.group(3).replace('_', ' '),
                        matcher.group(4).toUpperCase(),
                        filename
                ));
            }
        } catch (IOException ex) {
            throw new TenantMigrationException(
                    "Failed to scan tenant migrations on the classpath",
                    ex
            );
        }

        return scanned.stream()
                .sorted(Comparator
                        .comparing(TenantMigrationCatalog::migrationVersion,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Entry::script))
                .toList();
    }

    private static MigrationVersion migrationVersion(Entry entry) {

        return entry.version() == null
                ? null
                : MigrationVersion.fromVersion(entry.version());
    }

    /**
     * One migration script as defined on the classpath. {@code version} is
     * {@code null} for repeatable ({@code R__}) migrations.
     */
    public record Entry(
            String version,
            String description,
            String type,
            String script
    ) {}
}
