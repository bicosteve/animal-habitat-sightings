package cz.fit.mit.Animal_Habitat_Sightings;


import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import oracle.jdbc.pool.OracleDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;

@SpringBootApplication
public class AnimalHabitatSightingsApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnimalHabitatSightingsApplication.class, args);

        try (Connection conn = getConnection()) {
            if (conn.isValid(5)) {
                System.out.println("Oracle database connection successful!");
            }
        } catch (SQLException e) {
            System.err.println("Oracle connection failed: " + e.getMessage());
        }
    }

    /**
     * Opens a connection to the database with the credentials the
     * application is currently configured with.
     *
     * <p>The credentials live in {@link DatabaseConfig}, which the
     * connection form can replace while the application runs. Because they
     * are read on every call, a change takes effect on the very next query.
     */
    public static Connection getConnection() throws SQLException {
        if (DatabaseConfig.url() == null || DatabaseConfig.url().isBlank()) {
            throw new SQLException("No database URL has been configured.");
        }

        OracleDataSource oracleDataSource = new OracleDataSource();

        oracleDataSource.setURL(DatabaseConfig.url());
        oracleDataSource.setUser(DatabaseConfig.username());
        oracleDataSource.setPassword(DatabaseConfig.password());

        // Without this the Oracle client waits minutes for a connection that
        // is never going to arrive, and the user would stare at a blank
        // page instead of the connection form.
        oracleDataSource.setConnectionProperty("oracle.net.CONNECT_TIMEOUT",
                String.valueOf(DatabaseConfig.CONNECT_TIMEOUT_MS));

        return oracleDataSource.getConnection();
    }

    /**
     * Copies the Oracle credentials from Spring configuration into
     * {@link DatabaseConfig}. The property placeholders in application.yaml
     * (${DB_URL}, ${DB_USERNAME}, ${DB_PASSWORD}) are resolved from the
     * .env file by the spring-dotenv library.
     *
     * <p>These values are only the startup default. The connection form can
     * replace them while the application runs.
     */
    @Component
    static class DatabaseProperties {
        DatabaseProperties(
                @Value("${oracle.datasource.url}") String url,
                @Value("${oracle.datasource.username}") String username,
                @Value("${oracle.datasource.password}") String password) {
            DatabaseConfig.initialise(url, username, password);
        }
    }
}
