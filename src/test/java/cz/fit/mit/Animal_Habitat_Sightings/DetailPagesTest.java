package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.model.Animal;
import cz.fit.mit.Animal_Habitat_Sightings.service.AnimalService;
import cz.fit.mit.Animal_Habitat_Sightings.service.BiomeService;
import cz.fit.mit.Animal_Habitat_Sightings.service.CheckpointService;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import cz.fit.mit.Animal_Habitat_Sightings.service.HabitatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
* Every row on the dashboard opens a detail page. These tests cover the
* three pages that did not exist yet: the animal, the habitat and the
* biome.
*/
@SpringBootTest
@AutoConfigureMockMvc
class DetailPagesTest {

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

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void resetState() throws Exception {
        DatabaseConfig.initialise(null, null, null);
        // The interceptor sends every page to the credentials form unless the
        // database is usable.
        when(databaseService.ensureConnected()).thenReturn(true);
    }

    @Test
    void theHabitatPageShowsTheCheckpointsInsideIt() throws Exception {
        when(habitatService.getHabitatDetails(7L)).thenReturn(Map.of(
                "habitatId", 7L, "habitatName", "Brno Forest", "animalName", "Red Fox",
                "area", 1234.5, "perimeter", 456.7));
        when(checkpointService.getCheckpointsInHabitat(7L)).thenReturn(List.of(Map.of(
                "checkpointId", 3L, "checkpointName", "North Gate",
                "checkpointType", "entrance", "description", "The north gate")));
        when(habitatService.getIntersectingBiomes(7L)).thenReturn(List.of());
        when(habitatService.getSightingsInHabitat(7L)).thenReturn(List.of());

        mockMvc.perform(get("/habitats/7"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Brno Forest")))
        .andExpect(content().string(containsString("Checkpoints in this habitat")))
        .andExpect(content().string(containsString("North Gate")));
    }

    @Test
    void aHabitatWithoutCheckpointsSaysSo() throws Exception {
        when(habitatService.getHabitatDetails(7L)).thenReturn(Map.of(
                "habitatId", 7L, "habitatName", "Brno Forest", "animalName", "Red Fox",
                "area", 1.0, "perimeter", 2.0));
        when(checkpointService.getCheckpointsInHabitat(7L)).thenReturn(List.of());
        when(habitatService.getIntersectingBiomes(7L)).thenReturn(List.of());
        when(habitatService.getSightingsInHabitat(7L)).thenReturn(List.of());

        mockMvc.perform(get("/habitats/7"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("No checkpoints inside this habitat.")));
    }

    @Test
    void aHabitatWithoutABiomeOrASightingSaysSoAsWell() throws Exception {
        when(habitatService.getHabitatDetails(7L)).thenReturn(Map.of(
                "habitatId", 7L, "habitatName", "Brno Forest", "animalName", "Red Fox",
                "area", 1.0, "perimeter", 2.0));
        when(checkpointService.getCheckpointsInHabitat(7L)).thenReturn(List.of());
        when(habitatService.getIntersectingBiomes(7L)).thenReturn(List.of());
        when(habitatService.getSightingsInHabitat(7L)).thenReturn(List.of());

        mockMvc.perform(get("/habitats/7"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("No biomes intersect this habitat.")))
        .andExpect(content().string(containsString("No sightings inside this habitat.")));
    }

    @Test
    void aHabitatThatDoesNotExistGoesBackToTheList() throws Exception {
        when(habitatService.getHabitatDetails(999L)).thenReturn(null);

        mockMvc.perform(get("/habitats/999"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/habitats"));
    }

    @Test
    void theAnimalPageShowsTheRecordAndTheReferenceCounts() throws Exception {
        when(animalService.getAnimalById(1L)).thenReturn(new Animal(1L, "Red Fox", "A fox"));
        when(animalService.getDeletionImpact(1L)).thenReturn(Map.of("habitats", 2, "sightings", 5));

        mockMvc.perform(get("/animals/1"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Red Fox")))
        .andExpect(content().string(containsString("Habitats using this animal")))
        .andExpect(content().string(containsString("Sightings of this animal")))
        .andExpect(content().string(containsString("2")))
        .andExpect(content().string(containsString("5")));
    }

    @Test
    void anAnimalThatDoesNotExistGoesBackToTheList() throws Exception {
        when(animalService.getAnimalById(999L)).thenReturn(null);

        mockMvc.perform(get("/animals/999"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/animals"));
    }

    @Test
    void theBiomePageShowsTheHabitatsThatIntersectIt() throws Exception {
        when(biomeService.getBiomeDetails(4L)).thenReturn(Map.of(
                "biomeId", 4L, "biomeName", "Woodland", "description", "Trees",
                "area", 10.0, "perimeter", 20.0));
        when(biomeService.getHabitatsInBiome(4L)).thenReturn(List.of(Map.of(
                "habitatId", 7L, "habitatName", "Brno Forest", "animalName", "Red Fox")));

        mockMvc.perform(get("/biomes/4"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Woodland")))
        .andExpect(content().string(containsString("Habitats intersecting this biome")))
        .andExpect(content().string(containsString("Brno Forest")));
    }

    @Test
    void aBiomeWithoutHabitatsSaysSo() throws Exception {
        when(biomeService.getBiomeDetails(4L)).thenReturn(Map.of(
                "biomeId", 4L, "biomeName", "Woodland", "description", "Trees",
                "area", 10.0, "perimeter", 20.0));
        when(biomeService.getHabitatsInBiome(4L)).thenReturn(List.of());

        mockMvc.perform(get("/biomes/4"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("No habitats intersect this biome.")));
    }

    @Test
    void aBiomeThatDoesNotExistGoesBackToTheList() throws Exception {
        when(biomeService.getBiomeDetails(999L)).thenReturn(null);

        mockMvc.perform(get("/biomes/999"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/biomes"));
    }
}
