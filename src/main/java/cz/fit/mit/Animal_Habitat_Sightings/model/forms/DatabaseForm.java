package cz.fit.mit.Animal_Habitat_Sightings.model.forms;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * The database connection details typed on the connection form.
 *
 * <p>All three fields are required: the application cannot do anything
 * without a URL, a user and a password.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseForm {

    @NotBlank(message = "The database URL is required.")
    private String jdbcUrl;

    @NotBlank(message = "The database user is required.")
    private String username;

    @NotBlank(message = "The database password is required.")
    @ToString.Exclude
    private String password;
}
