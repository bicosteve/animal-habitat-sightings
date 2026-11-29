package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The application must start without a .env file: the credentials form is
 * unreachable if the datasource placeholders cannot be resolved.
 */
@SpringBootTest(properties = {
        "oracle.datasource.url=",
        "oracle.datasource.username=",
        "oracle.datasource.password="})
class ApplicationStartsWithoutEnvironmentTest {

    @Test
    void missingCredentialsAreStoredAsEmptyStrings() {
        DatabaseConfig.initialise(null, null, null);

        assertThat(DatabaseConfig.url()).isEmpty();
        assertThat(DatabaseConfig.username()).isEmpty();
        assertThat(DatabaseConfig.password()).isEmpty();
    }

    @Test
    void anEmptyUrlIsReportedAsAnErrorInsteadOfBeingThrown() {
        String error = new DatabaseService().testConnection("", "", "");

        assertThat(error).isNotNull();
        assertThat(error).contains("No database URL has been configured.");
    }
}
