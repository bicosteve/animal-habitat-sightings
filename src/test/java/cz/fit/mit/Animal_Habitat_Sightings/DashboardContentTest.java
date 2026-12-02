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
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
* The dashboard is the hub: it lists every stored entity, every row opens
* its detail page, and an empty database explains what to do next.
*/
@SpringBootTest
@AutoConfigureMockMvc
class DashboardContentTest {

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
        when(databaseService.ensureConnected()).thenReturn(true);
        when(animalService.getAllAnimals()).thenReturn(List.of());
        when(habitatService.getAllHabitats()).thenReturn(List.of());
        when(biomeService.getAllBiomes()).thenReturn(List.of());
        when(checkpointService.getAllCheckpoints()).thenReturn(List.of());
        when(wildlifeTrailService.getAllTrails()).thenReturn(List.of());
        when(sightingService.getAllSightingsForList()).thenReturn(List.of());
    }

    @Test
    void anEmptyDatabaseExplainsWhatIsMissingAndHowToAddIt() throws Exception {
        mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("No details have been set yet")))
        .andExpect(content().string(containsString("/animals/new")))
        .andExpect(content().string(containsString("/habitats/new")))
        .andExpect(content().string(containsString("/biomes/new")))
        .andExpect(content().string(containsString("/checkpoints/new")))
        .andExpect(content().string(containsString("/trails/new")))
        .andExpect(content().string(containsString("/sightings/new")));
    }

    @Test
    void everyStoredEntityAppearsInItsOwnTable() throws Exception {
        when(animalService.getAllAnimals()).thenReturn(List.of(new Animal(1L, "Red Fox", "A fox")));
        when(habitatService.getAllHabitats()).thenReturn(List.of(new Habitat(2L, "Forest", 1L, null, null)));
        when(biomeService.getAllBiomes()).thenReturn(List.of(new Biome(3L, "Woodland", "Trees", null)));
        when(checkpointService.getAllCheckpoints()).thenReturn(List.of(
                new Checkpoint(4L, "North Gate", "entrance", "A gate", null, null)));
        when(wildlifeTrailService.getAllTrails()).thenReturn(List.of(
                new WildlifeTrail(5L, "Deer Path", "A path", null, null)));

        mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Red Fox")))
        .andExpect(content().string(containsString("Forest")))
        .andExpect(content().string(containsString("Woodland")))
        .andExpect(content().string(containsString("North Gate")))
        .andExpect(content().string(containsString("Deer Path")));
    }

    @Test
    void everyRowLinksToTheDetailPageOfItsEntity() throws Exception {
        when(animalService.getAllAnimals()).thenReturn(List.of(new Animal(1L, "Red Fox", "A fox")));
        when(habitatService.getAllHabitats()).thenReturn(List.of(new Habitat(2L, "Forest", 1L, null, null)));
        when(biomeService.getAllBiomes()).thenReturn(List.of(new Biome(3L, "Woodland", "Trees", null)));
        when(checkpointService.getAllCheckpoints()).thenReturn(List.of(
                new Checkpoint(4L, "North Gate", "entrance", "A gate", null, null)));
        when(wildlifeTrailService.getAllTrails()).thenReturn(List.of(
                new WildlifeTrail(5L, "Deer Path", "A path", null, null)));
        when(sightingService.getAllSightingsForList()).thenReturn(List.of(
                Map.of("sightingId", 6L, "animalId", 1L, "animalName", "Red Fox", "hasImage", false)));

        mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("<a href=\"/animals/1\"")))
        .andExpect(content().string(containsString("<a href=\"/habitats/2\"")))
        .andExpect(content().string(containsString("<a href=\"/biomes/3\"")))
        .andExpect(content().string(containsString("<a href=\"/checkpoints/4\"")))
        .andExpect(content().string(containsString("<a href=\"/trails/5\"")))
        .andExpect(content().string(containsString("<a href=\"/sightings/6\"")));
    }

    @Test
    void theDashboardShowsTheFlashMessagesTheControllersSet() throws Exception {
        mockMvc.perform(get("/")
                .flashAttr("success", "Animal deleted, along with its sightings and habitats.")
                .flashAttr("warning", "That animal no longer exists."))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Animal deleted, along with its sightings and habitats.")))
        .andExpect(content().string(containsString("That animal no longer exists.")));
    }

    @Test
    void theHabitatTableNamesTheOwningAnimalAndFallsBackToADash() throws Exception {
        when(animalService.getAllAnimals()).thenReturn(List.of(new Animal(1L, "Red Fox", "A fox")));
        when(habitatService.getAllHabitats()).thenReturn(List.of(
                new Habitat(2L, "Forest", 1L, null, null),
                new Habitat(3L, "Lake", 99L, null, null)));

        MvcResult result = mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andReturn();
        String html = result.getResponse().getContentAsString();

        // The known animal is named in the habitat table.
        assertThat(html).contains("<span>Red Fox</span>");
        // The unknown one falls back to the dash. No other table has a row,
        // so the dash appears exactly once.
        assertThat(countOf(html, "<span class=\"text-muted\">&mdash;</span>")).isEqualTo(1);
    }

    @Test
    void aSightingWithoutADateOrNotesStillRendersItsRow() throws Exception {
        when(sightingService.getAllSightingsForList()).thenReturn(List.of(
                // The first row has no sightedAt and no notes at all.
                Map.of("sightingId", 6L, "animalId", 1L, "animalName", "Red Fox", "hasImage", false),
                // The second one has both.
                Map.of("sightingId", 7L, "animalId", 1L, "animalName", "Red Fox", "hasImage", false,
                "sightedAt", LocalDateTime.of(2026, 1, 2, 12, 0), "notes", "Near the river")));

        MvcResult result = mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andReturn();
        String html = result.getResponse().getContentAsString();

        assertThat(html).contains("/sightings/6");
        assertThat(html).contains("/sightings/7");
        assertThat(html).contains("2026-01-02 12:00");
        assertThat(html).contains("Near the river");
    }

    private static int countOf(String text, String needle) {
        return text.split(Pattern.quote(needle), -1).length - 1;
    }
}
