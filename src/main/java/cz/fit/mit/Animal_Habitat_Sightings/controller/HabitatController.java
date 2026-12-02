package cz.fit.mit.Animal_Habitat_Sightings.controller;

import cz.fit.mit.Animal_Habitat_Sightings.PolygonGeometryMapper;
import cz.fit.mit.Animal_Habitat_Sightings.model.Habitat;
import cz.fit.mit.Animal_Habitat_Sightings.model.forms.HabitatForm;
import cz.fit.mit.Animal_Habitat_Sightings.service.AnimalService;
import cz.fit.mit.Animal_Habitat_Sightings.service.CheckpointService;
import cz.fit.mit.Animal_Habitat_Sightings.service.HabitatService;
import jakarta.validation.Valid;
import oracle.spatial.geometry.JGeometry;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
@RequestMapping("/habitats")
public class HabitatController {

    private final HabitatService habitatService;
    private final AnimalService animalService;
    private final CheckpointService checkpointService;

    public HabitatController(HabitatService habitatService,
                             AnimalService animalService,
                             CheckpointService checkpointService) {
        this.habitatService = habitatService;
        this.animalService = animalService;
        this.checkpointService = checkpointService;
    }

    @GetMapping
    public String listHabitats(Model model) throws Exception {
        model.addAttribute("habitats", habitatService.getAllHabitats());
        return "habitats";
    }

    /**
     * The detail page of one habitat: the checkpoints inside its
     * polygon, the biomes that intersect it and the sightings within it.
     */
    @GetMapping("/{habitatId}")
    public String showHabitat(@PathVariable long habitatId,
    Model model,
    RedirectAttributes redirectAttributes) throws Exception {

        Map<String, Object> details = habitatService.getHabitatDetails(habitatId);
        if (details == null) {
            redirectAttributes.addFlashAttribute("warning",
                "That habitat no longer exists.");
            return "redirect:/habitats";
        }

        model.addAttribute("habitat", details);
        model.addAttribute("checkpoints",
        checkpointService.getCheckpointsInHabitat(habitatId));
        model.addAttribute("biomes",
        habitatService.getIntersectingBiomes(habitatId));
        model.addAttribute("sightings",
        habitatService.getSightingsInHabitat(habitatId));
        return "habitat-detail";
    }

    @GetMapping("/new")
    public String showAddForm(Model model) throws Exception {
        model.addAttribute("habitat", new HabitatForm());
        model.addAttribute("animals", animalService.getAllAnimals());
        return "habitat-form";
    }

    @PostMapping
    public String addHabitat(@Valid @ModelAttribute("habitat") HabitatForm form,
                             BindingResult result,
                             Model model) throws Exception {

        JGeometry geometry = GeometryBinder.parse(
                form.getSdo_gtype(),
                form.getSdo_srid(),
                form.getSdo_elem_info(),
                form.getSdo_ordinates(),
                result);

        if (result.hasErrors()) {
            model.addAttribute("animals", animalService.getAllAnimals());
            model.addAttribute(
                    "initialPolygonJson",
                    PolygonGeometryMapper.toLeafletJson(geometry)
            );
            return "habitat-form";
        }

        Habitat habitat = new Habitat(
                0,
                form.getHabitatName(),
                form.getAnimalId(),
                geometry,
                null
        );

        habitatService.addHabitat(habitat);

        return "redirect:/";
    }

    @GetMapping("/map")
    public String showHabitatMap() {
        // The dedicated map page does not exist any more. The dashboard
        // is what this route leads to now.
        return "redirect:/";
    }

    /**
     * The details of one habitat, including the checkpoints inside it.
     *
     * <p>The checkpoints are the ones whose point falls within the
     * habitat polygon (SDO_RELATE with mask=INSIDE).
     */
    @GetMapping("/{habitatId}/details")
    @ResponseBody
    public Map<String, Object> getHabitatDetails(@PathVariable long habitatId)
            throws Exception {
        Map<String, Object> details = habitatService.getHabitatDetails(habitatId);

        if (details == null) {
            return null;
        }

        details.put("checkpoints", checkpointService.getCheckpointsInHabitat(habitatId));
        return details;
    }

    @GetMapping("/{habitatId}/edit")
    public String showEditForm(@PathVariable long habitatId, Model model, RedirectAttributes redirectAttributes) throws Exception {
        Habitat existing = habitatService.getHabitatById(habitatId);

        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Habitat not found.");
            return "redirect:/habitats";
        }

        HabitatForm form = new HabitatForm();
        form.setHabitatName(existing.getHabitatName());
        form.setAnimalId(existing.getAnimalId());

        model.addAttribute("habitat", form);
        model.addAttribute("habitatId", habitatId);
        model.addAttribute("animals", animalService.getAllAnimals());

        model.addAttribute(
                "initialPolygonJson",
                PolygonGeometryMapper.toLeafletJson(existing.getGeom())
        );

        return "habitat-form";
    }

    @PostMapping("/{habitatId}")
    public String updateHabitat(@PathVariable long habitatId, @Valid @ModelAttribute("habitat") HabitatForm form,
                                BindingResult result, Model model, RedirectAttributes redirectAttributes) throws Exception {
        Habitat existing = habitatService.getHabitatById(habitatId);

        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Habitat not found.");
            return "redirect:/habitats";
        }

        JGeometry geometry = GeometryBinder.parse(
                form.getSdo_gtype(),
                form.getSdo_srid(),
                form.getSdo_elem_info(),
                form.getSdo_ordinates(),
                result);

        if (result.hasErrors()) {
            model.addAttribute("animals", animalService.getAllAnimals());
            model.addAttribute("habitatId", habitatId);
            model.addAttribute(
                    "initialPolygonJson",
                    PolygonGeometryMapper.toLeafletJson(geometry != null ? geometry : existing.getGeom())
            );
            return "habitat-form";
        }

        Habitat updated = new Habitat(
                habitatId,
                form.getHabitatName(),
                form.getAnimalId(),
                geometry,
                existing.getCreatedAt()
        );

        habitatService.updateHabitat(updated);

        redirectAttributes.addFlashAttribute(
                "success", "Habitat updated successfully.");

        return "redirect:/habitats/" + habitatId;
    }

    @PostMapping("/{habitatId}/delete")
    public String deleteHabitat(
            @PathVariable long habitatId,
            RedirectAttributes redirectAttributes) throws Exception {

        Habitat existing = habitatService.getHabitatById(habitatId);

        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Habitat not found.");
            return "redirect:/habitats";
        }

        habitatService.deleteHabitat(habitatId);

        redirectAttributes.addFlashAttribute(
                "success", "Habitat deleted successfully.");

        return "redirect:/habitats";
    }

}
