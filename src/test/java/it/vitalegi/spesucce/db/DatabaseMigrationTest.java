package it.vitalegi.spesucce.db;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class DatabaseMigrationTest {

    @Inject
    Flyway flyway;

    @Test
    void given_migrationsOnClasspath_when_applicationStarts_then_allMigrationsAreApplied() {
        // given
        MigrationInfo[] all = flyway.info().all();

        // when
        MigrationInfo[] pending = flyway.info().pending();

        // then
        assertThat(all).isNotEmpty();
        assertThat(pending).isEmpty();
        MigrationInfo latest = all[all.length - 1];
        assertThat(flyway.info().current().getVersion()).isEqualTo(latest.getVersion());
    }
}
