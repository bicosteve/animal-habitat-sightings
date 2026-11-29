package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.model.Animal;
import cz.fit.mit.Animal_Habitat_Sightings.model.Biome;
import cz.fit.mit.Animal_Habitat_Sightings.model.Checkpoint;
import cz.fit.mit.Animal_Habitat_Sightings.model.Habitat;
import cz.fit.mit.Animal_Habitat_Sightings.model.WildlifeTrail;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
* The six list pages stay in the navigation, so they have to offer the
* same way into a detail page as the dashboard does.
*
* <p>The animals, the habitats and the biomes link to their detail page
* from the name cell. The checkpoints, the trails and the sightings
* navigate from the whole row, so their link sits in {@code data-href}.
*/
@SpringBootTest
@AutoConfigureMockMvc
class ListPageLinksTest {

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
        // Without this the interceptor sends every page to the form.
        when(databaseService.ensureConnected()).thenReturn(true);
    }

    @Test
    void theAnimalsListLinksToEveryAnimal() throws Exception {
        when(animalService.getAllAnimals()).thenReturn(List.of(
                new Animal(1L, "Red Fox", "A fox")));

        mockMvc.perform(get("/animals"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("href=\"/animals/1\"")))
        .andExpect(content().string(containsString("Red Fox")));
    }

    @Test
    void theHabitatsListLinksToEveryHabitat() throws Exception {
        when(habitatService.getAllHabitats()).thenReturn(List.of(
                new Habitat(2L, "Brno Forest", 1L, null, null)));

        mockMvc.perform(get("/habitats"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("href=\"/habitats/2\"")))
        .andExpect(content().string(containsString("Brno Forest")));
    }

    @Test
    void theBiomesListLinksToEveryBiome() throws Exception {
        when(biomeService.getAllBiomes()).thenReturn(List.of(
                new Biome(3L, "Woodland", "Trees", null)));

        mockMvc.perform(get("/biomes"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("href=\"/biomes/3\"")))
        .andExpect(content().string(containsString("Woodland")));
    }

    @Test
    void theCheckpointsListPointsAtEveryCheckpoint() throws Exception {
        when(checkpointService.getAllCheckpoints()).thenReturn(List.of(
                new Checkpoint(4L, "North Gate", "entrance", "A gate", null, null)));

        mockMvc.perform(get("/checkpoints"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("data-href=\"/checkpoints/4\"")))
        .andExpect(content().string(containsString("North Gate")));
    }

    @Test
    void theTrailsListPointsAtEveryTrail() throws Exception {
        when(wildlifeTrailService.getAllTrails()).thenReturn(List.of(
                new WildlifeTrail(5L, "Deer Path", "A path", null, null)));

        mockMvc.perform(get("/trails"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("data-href=\"/trails/5\"")))
        .andExpect(content().string(containsString("Deer Path")));
    }

    @Test
    void theSightingsListPointsAtEverySighting() throws Exception {
        when(sightingService.getAllSightingsForList()).thenReturn(List.of(
                Map.of("sightingId", 6L, "animalId", 1L, "animalName", "Red Fox",
                "sightedAt", LocalDateTime.of(2026, 1, 2, 12, 0),
                "notes", "Near the river", "hasImage", false)));

        mockMvc.perform(get("/sightings"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("data-href=\"/sightings/6\"")))
        .andExpect(content().string(containsString("Red Fox")));
    }

    @Test
    void aSightingWithoutAGeometryStillShowsTheWholeList() throws Exception {
        // The repository leaves the coordinates out when the geometry is
        // null, so the list page must not ask for them by name.
        when(sightingService.getAllSightingsForList()).thenReturn(List.of(
                Map.of("sightingId", 6L, "animalId", 1L, "animalName", "Red Fox",
                "sightedAt", LocalDateTime.of(2026, 1, 2, 12, 0),
                "notes", "Near the river", "hasImage", false)));

        mockMvc.perform(get("/sightings"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("data-href=\"/sightings/6\"")));
    }
}
