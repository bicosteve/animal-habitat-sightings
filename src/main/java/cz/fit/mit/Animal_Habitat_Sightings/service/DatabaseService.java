package cz.fit.mit.Animal_Habitat_Sightings.service;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.model.forms.DatabaseForm;
import org.springframework.stereotype.Service;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Checks whether the application can reach the database and explains why
 * it cannot.
 *
 * <p>The connection form uses it to validate what the user typed before the
 * credentials are accepted, and the interceptor uses it to find out whether
 * the application is currently connected.
 */
@Service
public class DatabaseService {

    /**
     * Oracle error codes that mean the application cannot talk to the
     * database at all, as opposed to a statement that failed against a
     * perfectly reachable database.
     */
    private static final int[] CONNECTION_ERROR_CODES = {
            1017,  // ORA-01017 invalid username/password; logon denied
            1033,  // ORA-01033 ORACLE initialisation error
            12154, // ORA-12154 TNS could not resolve the connect name
            12170, // ORA-12170 TNS connect timeout
            12500, // ORA-12500 no listener
            12505, // ORA-12505 listener does not know the service
            12514, // ORA-12514 service does not exist
            12541, // ORA-12541 no listener
            12545, // ORA-12545 connect by host name given
            17002, // ORA-17002 I/O error
            28000, // ORA-28000 the account is locked
            28001, // ORA-28001 the password has expired
    };

    /**
     * Tries to open a connection with the given credentials.
     *
     * @return {@code null} when the connection works, otherwise a
     *         human-readable explanation of what went wrong
     */
    public String testConnection(String url, String username, String password) {
        try (Connection connection = open(url, username, password)) {
            if (connection.isValid(5)) {
                return null;
            }
            return "The database accepted the connection but did not answer a query.";
        } catch (SQLException e) {
            return describe(e);
        }
    }

    /**
     * A form pre-filled with the credentials the application currently
     * uses, so only the wrong part has to be corrected.
     *
     * <p>The password is never pre-filled: it is never read back into a
     * page.
     */
    public DatabaseForm currentForm() {
        DatabaseForm form = new DatabaseForm();
        form.setJdbcUrl(DatabaseConfig.withoutEmbeddedCredentials(DatabaseConfig.url()));
        form.setUsername(DatabaseConfig.username());
        return form;
    }

    /**
     * Tries to open a connection with the credentials the application is
     * currently configured with.
     *
     * @return {@code null} when the connection works, otherwise the reason
     */
    public String probeCurrentConnection() {
        return testConnection(DatabaseConfig.url(),
                DatabaseConfig.username(),
                DatabaseConfig.password());
    }

    /**
     * Whether the application can use the database right now.
     *
     * <p>UNKNOWN probes once and remembers the answer. UP is trusted,
     * because every query opens its own connection anyway: if the database
     * goes away, the next query fails and the exception advice flips the
     * state to DOWN. DOWN is not probed again, so the user has to retry
     * from the connection form.
     *
     * <p>This is the only place where the state changes, so the request
     * interceptor and the home page can never disagree about whether the
     * database is usable.
     */
    public boolean ensureConnected() {
        return switch (DatabaseConfig.state()) {
        case UP -> true;
        case DOWN -> false;
        case UNKNOWN -> {
            String error = probeCurrentConnection();
            if (error == null) {
                DatabaseConfig.markUp();
                yield true;
            }
            DatabaseConfig.markDown(error);
            yield false;
        }
        };
    }

    /**
     * Opens a connection with the given credentials, using a short connect
     * timeout so an unreachable host fails quickly instead of hanging.
     */
    private Connection open(String url, String username, String password) throws SQLException {
        if (url == null || url.isBlank()) {
            throw new SQLException("No database URL has been configured.");
        }

        oracle.jdbc.pool.OracleDataSource dataSource = new oracle.jdbc.pool.OracleDataSource();
        dataSource.setURL(url);
        dataSource.setUser(username);
        dataSource.setPassword(password);
        dataSource.setConnectionProperty("oracle.net.CONNECT_TIMEOUT",
                String.valueOf(DatabaseConfig.CONNECT_TIMEOUT_MS));
        return dataSource.getConnection();
    }

    /**
     * Whether the failure was caused by the connection itself rather than
     * by the statement that was being executed. A unique-constraint
     * violation, for example, means the database is perfectly reachable and
     * must not send the user to the connection form.
     */
    public boolean isConnectionFailure(SQLException e) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof UnknownHostException
                    || cause instanceof ConnectException
                    || cause instanceof NoRouteToHostException
                    || cause instanceof SocketTimeoutException
                    || cause instanceof SocketException) {
                return true;
            }

            if (cause instanceof SQLException sqlException
                    && isConnectionErrorCode(sqlException.getErrorCode())) {
                return true;
            }
        }
        return false;
    }

    private boolean isConnectionErrorCode(int code) {
        for (int connectionCode : CONNECTION_ERROR_CODES) {
            if (connectionCode == code) {
                return true;
            }
        }
        return false;
    }

    /**
     * A short, readable version of a database error. Oracle messages carry
     * a long hint after the useful first line, which only crowds out the
     * form.
     */
    public String describe(SQLException e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            message = e.toString();
        }

        int newline = message.indexOf('\n');
        if (newline > 0) {
            message = message.substring(0, newline);
        }
        message = message.trim();

        if (message.length() > 300) {
            message = message.substring(0, 300) + "...";
        }
        return message;
    }
}
