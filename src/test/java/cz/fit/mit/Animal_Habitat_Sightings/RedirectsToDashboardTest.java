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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
* The dashboard is the hub of the application, so every save, every edit
* and every delete ends on it instead of on a list page.
*/
@SpringBootTest
@AutoConfigureMockMvc
class RedirectsToDashboardTest {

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
    }

    /**
    * A drawn point, so the form passes its validation and the request
    * reaches the service instead of coming back as a form.
    */
    private static MockHttpServletRequestBuilder withPoint(MockHttpServletRequestBuilder request) {
        return request
        .param("sdo_gtype", "2001")
        .param("sdo_srid", "0")
        .param("sdo_elem_info", "1,1")
        .param("sdo_ordinates", "16.0,49.0");
    }

    @Test
    void savingAnAnimalReturnsToTheDashboard() throws Exception {
        mockMvc.perform(post("/animals")
                .param("animalName", "Red Fox")
                .param("description", "A fox"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void editingAnAnimalReturnsToTheDashboard() throws Exception {
        mockMvc.perform(post("/animals/1")
                .param("animalName", "Red Fox")
                .param("description", "A fox"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void deletingAnAnimalReturnsToTheDashboard() throws Exception {
        mockMvc.perform(post("/animals/1/delete"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void savingAHabitatReturnsToTheDashboard() throws Exception {
        mockMvc.perform(withPoint(post("/habitats")
                .param("habitatName", "Forest")
                .param("animalId", "1")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void savingABiomeReturnsToTheDashboard() throws Exception {
        mockMvc.perform(withPoint(post("/biomes")
                .param("biomeName", "Woodland")
                .param("description", "Trees")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void savingACheckpointReturnsToTheDashboard() throws Exception {
        mockMvc.perform(withPoint(post("/checkpoints")
                .param("checkpointName", "North Gate")
                .param("checkpointType", "entrance")
                .param("description", "A gate")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void editingACheckpointReturnsToTheDashboard() throws Exception {
        mockMvc.perform(withPoint(post("/checkpoints/1")
                .param("checkpointName", "North Gate")
                .param("checkpointType", "entrance")
                .param("description", "A gate")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void deletingACheckpointReturnsToTheDashboard() throws Exception {
        mockMvc.perform(post("/checkpoints/1/delete"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void savingATrailReturnsToTheDashboard() throws Exception {
        mockMvc.perform(withPoint(post("/trails")
                .param("trailName", "Deer Path")
                .param("description", "A path")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void editingATrailReturnsToTheDashboard() throws Exception {
        mockMvc.perform(withPoint(post("/trails/1")
                .param("trailName", "Deer Path")
                .param("description", "A path")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void deletingATrailReturnsToTheDashboard() throws Exception {
        mockMvc.perform(post("/trails/1/delete"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void savingASightingReturnsToTheDashboard() throws Exception {
        mockMvc.perform(withPoint(post("/sightings")
                .param("animalId", "1")
                .param("sightedAt", "2026-01-02T12:00")
                .param("notes", "Near the river")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void deletingASightingReturnsToTheDashboard() throws Exception {
        mockMvc.perform(post("/sightings/1/delete"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }

    @Test
    void theOldHabitatMapRouteLeadsToTheDashboard() throws Exception {
        mockMvc.perform(get("/habitats/map"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    }
}
