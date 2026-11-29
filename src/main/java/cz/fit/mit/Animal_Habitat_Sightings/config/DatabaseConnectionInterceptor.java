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
 * <p>The application knows three things about the connection: it has not
 * tried yet ({@link DatabaseConfig.State#UNKNOWN}), it works
 * ({@link DatabaseConfig.State#UP}) or it does not
 * ({@link DatabaseConfig.State#DOWN}).
 *
 * <ul>
 *   <li>{@code UNKNOWN} — the first request probes the database once. If it
 *       works the request continues normally; if it does not, the user is
 *       sent to the connection form.</li>
 *   <li>{@code UP} — the request continues, without any extra connection.</li>
 *   <li>{@code DOWN} — the request is sent to the connection form straight
 *       away, without probing again.</li>
 * </ul>
 *
 * <p>Probing only happens in the {@code UNKNOWN} state, so a working
 * application pays for no extra connection at all.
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

        switch (DatabaseConfig.state()) {
            case UP -> {
                return true;
            }
            case DOWN -> {
                return redirectToForm(request, response);
            }
            default -> {
                // Nothing has been tried yet: find out once.
                String error = databaseService.probeCurrentConnection();
                if (error == null) {
                    DatabaseConfig.markUp();
                    return true;
                }
                DatabaseConfig.markDown(error);
                return redirectToForm(request, response);
            }
        }
    }

    private boolean redirectToForm(HttpServletRequest request, HttpServletResponse response)
            throws java.io.IOException {
        response.sendRedirect(request.getContextPath() + "/database");
        return false;
    }
}
