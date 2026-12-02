package cz.fit.mit.Animal_Habitat_Sightings.controller;

import org.springframework.ui.Model;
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
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class HomeController {
    private final AnimalService animalService;
    private final SightingService sightingService;
    private final HabitatService habitatService;
    private final BiomeService biomeService;
    private final CheckpointService checkpointService;
    private final WildlifeTrailService wildlifeTrailService;
    private final DatabaseService databaseService;

    public HomeController(AnimalService animalService,
                          SightingService sightingService,
                          HabitatService habitatService,
                          BiomeService biomeService,
                          CheckpointService checkpointService,
                          WildlifeTrailService wildlifeTrailService,
                          DatabaseService databaseService) {
        this.animalService = animalService;
        this.sightingService = sightingService;
        this.habitatService = habitatService;
        this.biomeService = biomeService;
        this.checkpointService = checkpointService;
        this.wildlifeTrailService = wildlifeTrailService;
        this.databaseService = databaseService;
    }

    @GetMapping("/")
    public String dashboard(Model model) throws Exception {
        if (!databaseService.ensureConnected()) {
            // The database cannot be reached, so the home page shows the
            // connection form instead of the dashboard.
            model.addAttribute("databaseForm", databaseService.currentForm());
            return "index";
        }

        List<Animal> animals = animalService.getAllAnimals();
        List<Habitat> habitats = habitatService.getAllHabitats();
        List<Biome> biomes = biomeService.getAllBiomes();
        List<Checkpoint> checkpoints = checkpointService.getAllCheckpoints();
        List<WildlifeTrail> trails = wildlifeTrailService.getAllTrails();
        List<Map<String, Object>> sightings = sightingService.getAllSightingsForList();

        model.addAttribute("animals", animals);
        model.addAttribute("habitats", habitats);
        model.addAttribute("biomes", biomes);
        model.addAttribute("checkpoints", checkpoints);
        model.addAttribute("trails", trails);
        model.addAttribute("sightings", sightings);

        // The habitat table shows the animal's name, not only its id.
        Map<Long, String> animalNames = new HashMap<>();
        for (Animal animal : animals) {
            animalNames.put(animal.getAnimalId(), animal.getAnimalName());
        }
        model.addAttribute("animalNames", animalNames);

        // The onboarding guide appears only while nothing at all is stored.
        boolean databaseEmpty = animals.isEmpty()
                && habitats.isEmpty()
                && biomes.isEmpty()
                && checkpoints.isEmpty()
                && trails.isEmpty()
                && sightings.isEmpty();
        model.addAttribute("databaseEmpty", databaseEmpty);

        return "index";
    }

    @GetMapping("/help")
    public String help() {
        return "help";
    }
}
