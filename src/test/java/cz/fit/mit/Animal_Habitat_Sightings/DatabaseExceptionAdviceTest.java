package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.service.AnimalService;
import cz.fit.mit.Animal_Habitat_Sightings.service.BiomeService;
import cz.fit.mit.Animal_Habitat_Sightings.service.CheckpointService;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import cz.fit.mit.Animal_Habitat_Sightings.service.HabitatService;
import cz.fit.mit.Animal_Habitat_Sightings.service.SightingService;
import cz.fit.mit.Animal_Habitat_Sightings.service.WildlifeTrailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
* A query that fails because the database is gone sends the user to the
* connection form. A query that fails while the database is reachable
* keeps the usual error page, because the database is not the problem.
*/
@SpringBootTest
@AutoConfigureMockMvc
class DatabaseExceptionAdviceTest {

    @MockitoBean
    private DatabaseService databaseService;
    @MockitoBean
    private AnimalService animalService;
    @MockitoBean
    private HabitatService habitatService;
    @MockitoBean
    private BiomeService biomeService;
    @MockitoBean
    private CheckpointService checkpointService;
    @MockitoBean
    private WildlifeTrailService wildlifeTrailService;
    @MockitoBean
    private SightingService sightingService;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void resetState() throws Exception {
        DatabaseConfig.initialise(null, null, null);
        DatabaseConfig.markUp();
        when(databaseService.ensureConnected()).thenReturn(true);
    }

    @Test
    void aLostConnectionSendsTheUserToTheFormAndMarksTheDatabaseAsDown() throws Exception {
        when(databaseService.isConnectionFailure(any())).thenReturn(true);
        when(databaseService.describe(any())).thenReturn("ORA-12541: Cannot connect.");
        when(animalService.getAllAnimals()).thenThrow(oracleError(12541));

        mockMvc.perform(get("/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/database"));

        assertThat(DatabaseConfig.state()).isEqualTo(DatabaseConfig.State.DOWN);
        assertThat(DatabaseConfig.lastError()).isEqualTo("ORA-12541: Cannot connect.");
    }

    @Test
    void aFailedStatementKeepsTheUsualErrorPageAndTheStateUnchanged() throws Exception {
        when(databaseService.isConnectionFailure(any())).thenReturn(false);
        when(animalService.getAllAnimals()).thenThrow(oracleError(1));

        assertThatThrownBy(() -> mockMvc.perform(get("/")))
        .hasRootCauseInstanceOf(SQLException.class);

        // The database answered, so the state must not change.
        assertThat(DatabaseConfig.state()).isEqualTo(DatabaseConfig.State.UP);
        assertThat(DatabaseConfig.lastError()).isNull();
    }

    @Test
    void theConnectionErrorsAreRecognisedAndTheOtherOnesAreNot() {
        DatabaseService real = new DatabaseService();

        assertThat(real.isConnectionFailure(oracleError(12541))).isTrue();
        assertThat(real.isConnectionFailure(oracleError(12170))).isTrue();
        assertThat(real.isConnectionFailure(oracleError(1017))).isTrue();
        assertThat(real.isConnectionFailure(oracleError(28000))).isTrue();

        assertThat(real.isConnectionFailure(oracleError(1))).isFalse();
        assertThat(real.isConnectionFailure(oracleError(2292))).isFalse();
    }

    private static SQLException oracleError(int code) {
        return new SQLException("ORA-" + code, "72000", code, null);
    }
}
