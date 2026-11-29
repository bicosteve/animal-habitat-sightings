package cz.fit.mit.Animal_Habitat_Sightings.controller;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.sql.SQLException;

/**
 * Turns a lost connection into the connection form.
 *
 * <p>When a query fails because the application cannot reach the database,
 * the user is sent to the form instead of a stack trace, and the reason is
 * shown in the URL field. A statement that failed against a perfectly
 * reachable database (a unique constraint, a foreign key, ...) keeps the
 * normal error page.
 */
@ControllerAdvice
public class DatabaseExceptionAdvice {

    private final DatabaseService databaseService;

    public DatabaseExceptionAdvice(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    @ExceptionHandler(SQLException.class)
    public String handleDatabaseException(SQLException e) {
        if (!databaseService.isConnectionFailure(e)) {
            // The database answered, the statement did not work. Keep the
            // usual error page, but make sure the Oracle message still
            // reaches it.
            throw new DatabaseStatementException(e);
        }

        DatabaseConfig.markDown(databaseService.describe(e));
        return "redirect:/database";
    }

    /**
     * A statement that failed while the database was reachable. It keeps the
     * Oracle message so the error page still shows what went wrong.
     */
    public static class DatabaseStatementException extends RuntimeException {

        public DatabaseStatementException(SQLException cause) {
            super(cause.getMessage(), cause);
        }
    }
}
