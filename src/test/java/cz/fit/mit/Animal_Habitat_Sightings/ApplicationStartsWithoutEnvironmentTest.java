package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

import static org.assertj.core.api.Assertions.assertThat;

/**
* The application must start without a .env file: the credentials form is
* unreachable if the datasource placeholders cannot be resolved.
*
* <p>The .env file is switched off for this test, so the three
* placeholders have to fall back to their empty defaults. That is exactly
* what happens on a machine where no .env file exists.
*/
@SpringBootTest(properties = "springdotenv.enabled=false")
class ApplicationStartsWithoutEnvironmentTest {

    @Autowired
    private Environment environment;

    @Test
    void theDatasourcePlaceholdersResolveToEmptyStringsWithoutAnEnvironmentFile() {
        assertThat(environment.getProperty("oracle.datasource.url")).isEmpty();
        assertThat(environment.getProperty("oracle.datasource.username")).isEmpty();
        assertThat(environment.getProperty("oracle.datasource.password")).isEmpty();
    }

    @Test
    void theApplicationStartsAndTakesTheEmptyValuesIntoUse() {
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
