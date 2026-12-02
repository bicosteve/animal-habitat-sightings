package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
* The URL is written back into the connection form, so the credentials it
* may carry must never reach the HTML.
*/
class DatabaseUrlCredentialsTest {

    @Test
    void anOracleUrlWithCredentialsLosesThem() {
        assertThat(DatabaseConfig.withoutEmbeddedCredentials(
                "jdbc:oracle:thin:scott/tiger@//host:1521/svc"))
        .isEqualTo("jdbc:oracle:thin:@//host:1521/svc");
    }

    @Test
    void anOracleUrlWithoutCredentialsIsNotChanged() {
        String url = "jdbc:oracle:thin:@//host:1521/svc";

        assertThat(DatabaseConfig.withoutEmbeddedCredentials(url)).isEqualTo(url);
    }

    @Test
    void aUrlWithUserInfoLosesIt() {
        assertThat(DatabaseConfig.withoutEmbeddedCredentials(
                "jdbc:mysql://user:pass@host:3306/db"))
        .isEqualTo("jdbc:mysql://@host:3306/db");
    }

    @Test
    void theHostAndTheServiceNameAreKept() {
        assertThat(DatabaseConfig.withoutEmbeddedCredentials(
                "jdbc:oracle:thin:scott/tiger@db.fit.vutbr.cz:1521/orclpdb"))
        .isEqualTo("jdbc:oracle:thin:@db.fit.vutbr.cz:1521/orclpdb");
    }

    @Test
    void anEmptyOrMissingUrlIsNotChanged() {
        assertThat(DatabaseConfig.withoutEmbeddedCredentials(null)).isNull();
        assertThat(DatabaseConfig.withoutEmbeddedCredentials("")).isEmpty();
    }

    @Test
    void aUrlWithoutAnAtSignIsNotChanged() {
        String url = "jdbc:oracle:thin:@//host:1521/svc";

        assertThat(DatabaseConfig.withoutEmbeddedCredentials(url)).isEqualTo(url);
    }
}
