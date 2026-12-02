package cz.fit.mit.Animal_Habitat_Sightings.config;

import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Sends the user to the connection form while the application cannot reach
 * the database.
 *
 * <p>The decision itself belongs to
 * {@link cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService#ensureConnected()},
 * so this interceptor and the home page can never disagree about whether
 * the database is usable. Probing only happens in the
 * {@link DatabaseConfig.State#UNKNOWN} state, so a working application pays
 * for no extra connection at all.
 */
@Component
public class DatabaseConnectionInterceptor implements HandlerInterceptor {

    private final DatabaseService databaseService;

    public DatabaseConnectionInterceptor(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {

        if (databaseService.ensureConnected()) {
            return true;
        }
        return redirectToForm(request, response);
    }

    private boolean redirectToForm(HttpServletRequest request, HttpServletResponse response)
            throws java.io.IOException {
        response.sendRedirect(request.getContextPath() + "/database");
        return false;
    }
}
