package cz.fit.mit.Animal_Habitat_Sightings.controller;

import cz.fit.mit.Animal_Habitat_Sightings.PolygonGeometryMapper;
import cz.fit.mit.Animal_Habitat_Sightings.model.Biome;
import cz.fit.mit.Animal_Habitat_Sightings.model.forms.BiomeForm;
import cz.fit.mit.Animal_Habitat_Sightings.service.BiomeService;
import jakarta.validation.Valid;
import oracle.spatial.geometry.JGeometry;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
@RequestMapping("/biomes")
public class BiomeController {

    private final BiomeService biomeService;

    public BiomeController(BiomeService biomeService) {
        this.biomeService = biomeService;
    }

    @GetMapping
    public String listBiomes(Model model) throws Exception {
        model.addAttribute("biomes", biomeService.getAllBiomes());
        return "biomes";
    }

    /**
     * The detail page of one biome, with the habitats inside it.
     */
    @GetMapping("/{biomeId}")
    public String showBiome(@PathVariable long biomeId,
    Model model,
    RedirectAttributes redirectAttributes) throws Exception {

        Map<String, Object> details = biomeService.getBiomeDetails(biomeId);
        if (details == null) {
            redirectAttributes.addFlashAttribute("warning",
                "That biome no longer exists.");
            return "redirect:/biomes";
        }

        model.addAttribute("biome", details);
        model.addAttribute("habitats", biomeService.getHabitatsInBiome(biomeId));
        return "biome-detail";
    }

    @GetMapping("/new")
    public String showAddForm(Model model) {
        model.addAttribute("biome", new BiomeForm());
        return "biome-form";
    }

    @GetMapping("/{biomeId}/edit")
    public String showEditForm(
            @PathVariable long biomeId,
            Model model,
            RedirectAttributes redirectAttributes) throws Exception {

        Biome existing = biomeService.getBiomeById(biomeId);

        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Biome not found.");
            return "redirect:/biomes";
        }

        BiomeForm form = new BiomeForm();
        form.setBiomeName(existing.getBiomeName());
        form.setDescription(existing.getDescription());

        model.addAttribute("biome", form);
        model.addAttribute("biomeId", biomeId);

        model.addAttribute(
                "initialPolygonJson",
                PolygonGeometryMapper.toLeafletJson(existing.getGeom())
        );

        return "biome-form";
    }

    @PostMapping("/{biomeId}")
    public String updateBiome(@PathVariable long biomeId, @Valid @ModelAttribute("biome") BiomeForm form, BindingResult result,
            Model model, RedirectAttributes redirectAttributes) throws Exception {
        Biome existing = biomeService.getBiomeById(biomeId);

        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Biome not found.");
            return "redirect:/biomes";
        }

        JGeometry geometry = GeometryBinder.parse(
                form.getSdo_gtype(),
                form.getSdo_srid(),
                form.getSdo_elem_info(),
                form.getSdo_ordinates(),
                result);

        model.addAttribute(
                "initialPolygonJson",
                PolygonGeometryMapper.toLeafletJson(
                        geometry != null ? geometry : existing.getGeom()
                )
        );

        Biome updated = new Biome(
                biomeId,
                form.getBiomeName(),
                form.getDescription(),
                geometry
        );

        biomeService.updateBiome(updated);

        redirectAttributes.addFlashAttribute(
                "success", "Biome updated successfully.");

        return "redirect:/biomes/" + biomeId;
    }

    @PostMapping("/{biomeId}/delete")
    public String deleteBiome(@PathVariable long biomeId, RedirectAttributes redirectAttributes) throws Exception {
        Biome existing = biomeService.getBiomeById(biomeId);

        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Biome not found.");
            return "redirect:/biomes";
        }

        biomeService.deleteBiome(biomeId);

        redirectAttributes.addFlashAttribute(
                "success", "Biome deleted successfully.");

        return "redirect:/biomes";
    }


    @PostMapping
    public String addBiome(@Valid @ModelAttribute("biome") BiomeForm form, BindingResult result, Model model) throws Exception {
        JGeometry geometry = GeometryBinder.parse(
                form.getSdo_gtype(),
                form.getSdo_srid(),
                form.getSdo_elem_info(),
                form.getSdo_ordinates(),
                result);

        if (result.hasErrors()) {
            model.addAttribute(
                    "initialPolygonJson",
                    PolygonGeometryMapper.toLeafletJson(geometry)
            );
            return "biome-form";
        }

        Biome biome = new Biome(
                0,
                form.getBiomeName(),
                form.getDescription(),
                geometry);

        biomeService.addBiome(biome);

        return "redirect:/";
    }
}
