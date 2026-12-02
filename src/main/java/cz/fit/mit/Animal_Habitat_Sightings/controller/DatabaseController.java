package cz.fit.mit.Animal_Habitat_Sightings.controller;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.model.forms.DatabaseForm;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseInitializationService;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * The connection form: the user enters the JDBC URL, the Oracle user and
 * the password, and the application uses them from then on.
 *
 * <p>The form is reached automatically whenever the application cannot reach
 * the database, and it can also be opened on purpose from the navigation bar.
 */
@Controller
@RequestMapping("/database")
public class DatabaseController {

    /** The model attribute the errors of the form are bound to. */
    private static final String FORM = "databaseForm";

    private final DatabaseService databaseService;
    private final DatabaseInitializationService initializationService;

    public DatabaseController(DatabaseService databaseService, DatabaseInitializationService initializationService) {
        this.databaseService = databaseService;
        this.initializationService = initializationService;
    }

    @GetMapping
    public String showForm(Model model) {
        // Show what the application is currently trying to use, so only the
        // wrong part has to be corrected. The password is never shown.
        DatabaseForm form = databaseService.currentForm();

        String lastError = DatabaseConfig.lastError();
        if (lastError != null) {
            // The error belongs to the URL field: a wrong host, port or
            // service name is what has to be corrected.
            BindingResult result = new BeanPropertyBindingResult(form, FORM);
            result.rejectValue("jdbcUrl", "database.connection", lastError);
            model.addAttribute("org.springframework.validation.BindingResult." + FORM, result);
        }

        model.addAttribute(FORM, form);
        return "database";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute(FORM) DatabaseForm form,
                       BindingResult result,
                       Model model) {

        if (result.hasErrors()) {
            // A blank field is reported here, without the driver ever
            // being asked to connect.
            form.setPassword("");
            // The URL is echoed back into the form, so the credentials it
            // may carry are removed before it is shown.
            form.setJdbcUrl(DatabaseConfig.withoutEmbeddedCredentials(form.getJdbcUrl()));
            model.addAttribute(FORM, form);
            return "database";
        }

        String error = databaseService.testConnection(
                form.getJdbcUrl(), form.getUsername(), form.getPassword());

        if (error != null) {
            // The connection failed, so the old credentials stay in place
            // and the error is shown in the URL field.
            result.rejectValue("jdbcUrl", "database.connection", error);
            form.setPassword("");
            // The URL is echoed back into the form, so the credentials it
            // may carry are removed before it is shown.
            form.setJdbcUrl(DatabaseConfig.withoutEmbeddedCredentials(form.getJdbcUrl()));
            model.addAttribute(FORM, form);
            return "database";
        }

        // The connection works, so the application uses these credentials
        // from now on.
        DatabaseConfig.update(form.getJdbcUrl(), form.getUsername(), form.getPassword());
        return "redirect:/";
    }

    @PostMapping("/reinitialize")
    public String reinitialize(Model model) {

        try {
            initializationService.resetDatabase();
            model.addAttribute("successMessage",
                    "Database successfully restored to its initial data.");

        } catch (Exception e) {
            model.addAttribute("errorMessage",
                    "Database reinitialization failed: " + e.getMessage());
        }

        model.addAttribute(FORM, databaseService.currentForm());
        return "database";
    }
}
