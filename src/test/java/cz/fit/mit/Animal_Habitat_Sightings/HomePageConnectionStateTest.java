package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.model.forms.DatabaseForm;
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

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
* The home page has to decide by itself: the connection form when the
* database cannot be reached, the dashboard when it can.
*/
@SpringBootTest
@AutoConfigureMockMvc
class HomePageConnectionStateTest {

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
        when(animalService.getAllAnimals()).thenReturn(List.of());
        when(habitatService.getAllHabitats()).thenReturn(List.of());
        when(biomeService.getAllBiomes()).thenReturn(List.of());
        when(checkpointService.getAllCheckpoints()).thenReturn(List.of());
        when(wildlifeTrailService.getAllTrails()).thenReturn(List.of());
        when(sightingService.getAllSightingsForList()).thenReturn(List.of());
    }

    @Test
    void anUnreachableDatabaseShowsTheCredentialsFormOnTheHomePage() throws Exception {
        when(databaseService.ensureConnected()).thenReturn(false);
        when(databaseService.currentForm()).thenReturn(new DatabaseForm());

        mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("id=\"databaseForm\"")));
    }

    @Test
    void aWorkingDatabaseShowsTheDashboardInstead() throws Exception {
        when(databaseService.ensureConnected()).thenReturn(true);

        mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString("id=\"databaseForm\""))));
    }
}
