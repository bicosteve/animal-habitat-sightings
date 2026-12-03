package cz.fit.mit.Animal_Habitat_Sightings.controller;

import cz.fit.mit.Animal_Habitat_Sightings.model.Sighting;
import cz.fit.mit.Animal_Habitat_Sightings.model.forms.SightingForm;
import cz.fit.mit.Animal_Habitat_Sightings.service.AnimalService;
import cz.fit.mit.Animal_Habitat_Sightings.service.SightingService;
import jakarta.validation.Valid;
import oracle.spatial.geometry.JGeometry;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Map;

@Controller
@RequestMapping("/sightings")
public class SightingController {

    private final SightingService sightingService;
    private final AnimalService animalService;

    public SightingController(SightingService sightingService, AnimalService animalService) {
        this.sightingService = sightingService;
        this.animalService = animalService;
    }

    @GetMapping
    public String listSightings(Model model) throws Exception {
        model.addAttribute("sightings", sightingService.getAllSightingsForList());
        return "sightings";
    }

    @GetMapping("/new")
    public String showAddForm(Model model) throws Exception {
        SightingForm form = new SightingForm();
        form.setSightedAt(LocalDateTime.now());

        model.addAttribute("sighting", form);
        model.addAttribute("animals", animalService.getAllAnimals());
        return "sighting-form";
    }

    @PostMapping
    public String addSighting(@Valid @ModelAttribute("sighting") SightingForm form,
                              BindingResult result,
                              @RequestParam(value = "image", required = false) MultipartFile image,
                              Model model,
                              RedirectAttributes redirectAttributes) throws Exception {

        JGeometry geometry = GeometryBinder.parse(
                form.getSdo_gtype(),
                form.getSdo_srid(),
                form.getSdo_elem_info(),
                form.getSdo_ordinates(),
                result);

        // Reject unsupported image formats (e.g. WebP, HEIC) up front. The
        // Oracle ORDImage codec only decodes a limited set of formats and
        // would otherwise fail with ORA-29400 / IMG-00705 at setProperties().
        if (image != null && !image.isEmpty() && !isSupportedImage(image)) {
            result.reject("image.unsupported",
                    "Only PNG or JPEG images are allowed.");
        }

        if (result.hasErrors()) {
            model.addAttribute("animals", animalService.getAllAnimals());
            return "sighting-form";
        }

        Sighting sighting = new Sighting(
                0,
                form.getAnimalId(),
                form.getSightedAt(),
                form.getNotes(),
                geometry);

        byte[] imageBytes = (image != null && !image.isEmpty())
                ? image.getBytes()
                : null;

        boolean imageFullyProcessed = sightingService.addSighting(sighting, imageBytes);

        if (!imageFullyProcessed) {
            // Either the photo could not be stored at all, or it was stored but
            // its Oracle Multimedia feature descriptors could not be built. In
            // both cases the sighting itself is saved.
            redirectAttributes.addFlashAttribute("warning",
                    "Sighting saved, but the image could not be fully processed.");
        }

        return "redirect:/";
    }

    @GetMapping("/{sightingId}/edit")
    public String showEditForm(
            @PathVariable long sightingId,
            Model model,
            RedirectAttributes redirectAttributes) throws Exception {

        Map<String, Object> details =
                sightingService.getSightingDetails(sightingId);

        if (details == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Sighting not found.");
            return "redirect:/sightings";
        }

        SightingForm form = new SightingForm();
        form.setAnimalId(((Number) details.get("animalId")).longValue());
        form.setSightedAt((LocalDateTime) details.get("sightedAt"));
        form.setNotes((String) details.get("notes"));

        model.addAttribute("sighting", form);
        model.addAttribute("sightingId", sightingId);
        model.addAttribute("animals", animalService.getAllAnimals());
        model.addAttribute("initialLat", details.get("latitude"));
        model.addAttribute("initialLng", details.get("longitude"));

        return "sighting-form";
    }

    @PostMapping("/{sightingId}")
    public String updateSighting(@PathVariable long sightingId, @Valid @ModelAttribute("sighting") SightingForm form,
                                 @RequestParam(value = "image", required = false) MultipartFile image,
                                 BindingResult result, Model model, RedirectAttributes redirectAttributes) throws Exception {
        Map<String, Object> existing = sightingService.getSightingDetails(sightingId);
        if (existing == null) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Sighting not found.");
            return "redirect:/sightings";
        }

        JGeometry geometry = GeometryBinder.parse(
                form.getSdo_gtype(),
                form.getSdo_srid(),
                form.getSdo_elem_info(),
                form.getSdo_ordinates(),
                result);

        if (image != null && !image.isEmpty() && !isSupportedImage(image)) {
            result.reject("image.unsupported",
                    "Only PNG or JPEG images are allowed.");
        }

        if (result.hasErrors()) {
            model.addAttribute("animals", animalService.getAllAnimals());
            model.addAttribute("sightingId", sightingId);
            model.addAttribute("initialLat", existing.get("latitude"));
            model.addAttribute("initialLng", existing.get("longitude"));

            return "sighting-form";
        }
        Sighting updated = new Sighting(
                sightingId,
                form.getAnimalId(),
                form.getSightedAt(),
                form.getNotes(),
                geometry
        );

        sightingService.updateSighting(updated);

        if (image != null && !image.isEmpty()) {
            boolean imageProcessed = sightingService.updateSightingImage(sightingId, image.getBytes());

            if (imageProcessed) {
                redirectAttributes.addFlashAttribute(
                        "success", "Sighting and photo updated successfully.");
            } else {
                redirectAttributes.addFlashAttribute(
                        "warning",
                        "Sighting updated and photo saved, but image-search "
                                + "descriptors could not be regenerated.");
            }

        } else {
            redirectAttributes.addFlashAttribute(
                    "success", "Sighting updated successfully.");
        }

        return "redirect:/sightings/" + sightingId;
    }


    /**
     * Accepts only PNG and JPEG uploads, checking both the content type and the
     * file-name extension. Other formats (WebP, HEIC, GIF, ...) are rejected
     * because the Oracle ORDImage codec cannot decode them.
     */
    private boolean isSupportedImage(MultipartFile image) {
        String contentType = image.getContentType();
        boolean mimeOk = "image/png".equalsIgnoreCase(contentType)
                || "image/jpeg".equalsIgnoreCase(contentType);

        String filename = image.getOriginalFilename();
        String lower = filename != null ? filename.toLowerCase() : "";
        boolean extensionOk = lower.endsWith(".png")
                || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg");

        return mimeOk && extensionOk;
    }

    /**
     * Shows the detail page for a single sighting: its image and details, with
     * controls to rotate the image (view-only) and delete the sighting.
     */
    @GetMapping("/{sightingId}")
    public String viewSighting(@PathVariable long sightingId,
                               Model model,
                               RedirectAttributes redirectAttributes) throws Exception {

        Map<String, Object> sighting = sightingService.getSightingDetails(sightingId);

        if (sighting == null) {
            redirectAttributes.addFlashAttribute("warning",
                    "That sighting no longer exists.");
            return "redirect:/sightings";
        }

        // Biome is derived from the sighting's point, not stored: find the
        // biome polygon(s) that contain it (zero, one, or several).
        model.addAttribute("biomes", sightingService.getSightingBiomes(sightingId));

        model.addAttribute("sighting", sighting);
        return "sighting-detail";
    }

    /**
     * Deletes the sighting and its image (if any) in a single transaction, then
     * returns to the list with a success flash.
     */
    @PostMapping("/{sightingId}/delete")
    public String deleteSighting(@PathVariable long sightingId,
                                 RedirectAttributes redirectAttributes) throws Exception {

        sightingService.deleteSighting(sightingId);
        redirectAttributes.addFlashAttribute("success",
                "Sighting deleted, along with its photo.");
        return "redirect:/";
    }

    /**
     * Streams the stored image for a sighting. Returns 404 when the sighting has
     * no image.
     */
    @GetMapping("/{sightingId}/image")
    @ResponseBody
    public ResponseEntity<byte[]> getSightingImage(@PathVariable long sightingId)
            throws Exception {

        Map<String, Object> image = sightingService.getSightingImage(sightingId);

        if (image == null || image.get("imageData") == null) {
            return ResponseEntity.notFound().build();
        }

        byte[] data = (byte[]) image.get("imageData");
        String mimeType = (String) image.get("mimeType");

        MediaType mediaType = mimeType != null
                ? MediaType.parseMediaType(mimeType)
                : MediaType.APPLICATION_OCTET_STREAM;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(data);
    }

    @PostMapping("/{sightingId}/rotate")
    public String rotateSightingImage(@PathVariable long sightingId, @RequestParam int degrees, RedirectAttributes redirectAttributes) throws Exception {
        if (degrees != 90 && degrees != 180 && degrees != 270) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Invalid rotation angle.");
            return "redirect:/sightings/" + sightingId;
        }

        boolean descriptorsUpdated =
                sightingService.rotateSightingImage(sightingId, degrees);

        if (descriptorsUpdated) {
            redirectAttributes.addFlashAttribute(
                    "success", "Image rotated and saved successfully.");
        } else {
            redirectAttributes.addFlashAttribute(
                    "warning",
                    "Image was rotated and saved, but image-search descriptors "
                            + "could not be regenerated.");
        }

        return "redirect:/sightings/" + sightingId;
    }

    @PostMapping("/{sightingId}/crop")
    public String cropSightingImage(@PathVariable long sightingId,
                                    @RequestParam double x,
                                    @RequestParam double y,
                                    @RequestParam double width,
                                    @RequestParam double height,
                                    RedirectAttributes redirectAttributes) throws Exception {
        boolean inRange = x >= 0.0 && x <= 1.0
                && y >= 0.0 && y <= 1.0
                && width > 0.0 && width <= 1.0
                && height > 0.0 && height <= 1.0;

        if (!inRange || x + width > 1.0 || y + height > 1.0) {
            redirectAttributes.addFlashAttribute(
                    "warning", "Invalid crop selection.");
            return "redirect:/sightings/" + sightingId;
        }

        boolean descriptorsUpdated;

        try {
            descriptorsUpdated =
                    sightingService.cropSightingImage(sightingId, x, y, width, height);
        } catch (IllegalArgumentException | SQLException ex) {
            redirectAttributes.addFlashAttribute(
                    "warning", "The crop could not be applied: " + ex.getMessage());
            return "redirect:/sightings/" + sightingId;
        }

        if (descriptorsUpdated) {
            redirectAttributes.addFlashAttribute(
                    "success", "Image cropped and saved successfully.");
        } else {
            redirectAttributes.addFlashAttribute(
                    "warning",
                    "Image was cropped and saved, but image-search descriptors "
                            + "could not be regenerated.");
        }

        return "redirect:/sightings/" + sightingId;
    }

    @PostMapping("/{sightingId}/image/delete")
    public String deleteSightingImage(@PathVariable long sightingId, RedirectAttributes redirectAttributes) throws Exception {
        boolean removed = sightingService.removeSightingImage(sightingId);

        if (removed) {
            redirectAttributes.addFlashAttribute(
                    "success", "Photo removed successfully.");
        } else {
            redirectAttributes.addFlashAttribute(
                    "warning", "No photo is attached to this sighting.");
        }

        return "redirect:/sightings/" + sightingId;
    }
}
