package cz.fit.mit.Animal_Habitat_Sightings.controller;

import org.springframework.ui.Model;
import cz.fit.mit.Animal_Habitat_Sightings.service.AnimalService;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import cz.fit.mit.Animal_Habitat_Sightings.service.HabitatService;
import cz.fit.mit.Animal_Habitat_Sightings.service.SightingService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    private final AnimalService animalService;
    private final SightingService sightingService;
    private final HabitatService habitatService;
    private final DatabaseService databaseService;

    public HomeController(AnimalService animalService,
                          SightingService sightingService,
                          HabitatService habitatService,
                          DatabaseService databaseService) {
        this.animalService = animalService;
        this.sightingService = sightingService;
        this.habitatService = habitatService;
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

        model.addAttribute("animals", animalService.getAllAnimals());
        model.addAttribute("sightings", sightingService.getAllSightingsForList());
        model.addAttribute("habitats", habitatService.getAllHabitats());
        return "index";
    }
}
