package cz.fit.mit.Animal_Habitat_Sightings.config;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The database connection details the application uses at runtime.
 *
 * <p>The values come from two places, in this order:
 * <ol>
 *   <li>{@code .env} (via {@code application.yaml}) — the startup default.</li>
 *   <li>The connection form on the {@code /database} page — a runtime
 *       override, applied the moment the user saves it.</li>
 * </ol>
 *
 * <p>They are held statically because the whole application obtains its
 * connections through the static
 * {@code AnimalHabitatSightingsApplication.getConnection()}, and every
 * service method reads them again on each call. That is what makes a
 * runtime override take effect immediately: the next query already uses the
 * new credentials, with no restart and no rebuild.
 *
 * <p>This is deliberate and matches the requirement that the application
 * works against one shared database: the credentials are global to the
 * running instance, so whoever saves last decides where the application
 * points.
 */
public final class DatabaseConfig {

    /**
     * How long to wait for the TCP connection to the database, in
     * milliseconds. Without it the Oracle client waits minutes for a
     * connection that is never going to arrive, and the user would stare
     * at a blank page instead of the connection form.
     */
    public static final int CONNECT_TIMEOUT_MS = 5000;

    /** What the application knows about the connection to the database. */
    public enum State {
        /** Not tried yet: the application does not know whether it can reach the database. */
        UNKNOWN,
        /** A connection was opened successfully. */
        UP,
        /** The last attempt to reach the database failed. */
        DOWN
    }

    /**
      * Matches a JDBC URL that carries the credentials inside the URL
      * itself, for example {@code jdbc:oracle:thin:scott/tiger@host:1521/svc}
      * or {@code jdbc:mysql://user:pass@host:3306/db}.
      *
      * <p>Group 1 is the part before the credentials, group 2 the
      * credentials, group 3 the host and everything after it.
      */
    private static final Pattern URL_WITH_CREDENTIALS = Pattern.compile(
        "^((?:jdbc:[A-Za-z0-9_]+:[A-Za-z0-9_]+:)"
                + "|(?:[A-Za-z][A-Za-z0-9+.-]*:)*//)([^@]*)@(.*)$");

    private static volatile String url;
    private static volatile String username;
    private static volatile String password;
    private static volatile State state = State.UNKNOWN;
    private static volatile String lastError;

    private DatabaseConfig() {
    }

    /** The JDBC URL currently in use. */
    public static String url() {
        return url;
    }

    /** The Oracle user currently in use. */
    public static String username() {
        return username;
    }

    /**
     * The Oracle password currently in use. Never log this value and never
     * put it into a model attribute that a template renders.
     */
    public static String password() {
        return password;
    }

    /**
      * The URL without the credentials that may be embedded in it.
      *
      * <p>The URL is written back into the form, so a password that was
      * typed into it would end up in the HTML. The credentials are removed
      * for display only: the application keeps connecting with the URL
      * exactly as it was given.
      */
    public static String withoutEmbeddedCredentials(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }

        Matcher matcher = URL_WITH_CREDENTIALS.matcher(url);
        if (!matcher.matches() || matcher.group(2).isEmpty()) {
            // There are no credentials in the URL, so there is nothing to remove.
            return url;
        }

        return matcher.group(1) + "@" + matcher.group(3);
    }

    /** What the application currently knows about the connection. */
    public static State state() {
        return state;
    }

    /**
     * The message of the last failed connection attempt, or {@code null} if
     * the last attempt succeeded. It is shown on the connection form.
     */
    public static String lastError() {
        return lastError;
    }

    /**
     * Sets the startup values, taken from {@code .env}. The state stays
     * {@link State#UNKNOWN}: nothing has been tried yet, so the first
     * request verifies the connection.
     */
    public static void initialise(String url, String username, String password) {
        DatabaseConfig.url = url == null ? "" : url;
        DatabaseConfig.username = username == null ? "" : username;
        DatabaseConfig.password = password == null ? "" : password;
        DatabaseConfig.state = State.UNKNOWN;
        DatabaseConfig.lastError = null;
    }

    /**
     * Replaces the credentials after the user saved them on the connection
     * form. The caller has already opened a connection with them, so the
     * state becomes {@link State#UP}.
     */
    public static void update(String url, String username, String password) {
        DatabaseConfig.url = url;
        DatabaseConfig.username = username;
        DatabaseConfig.password = password;
        DatabaseConfig.state = State.UP;
        DatabaseConfig.lastError = null;
    }

    /** Records that the database could not be reached, and why. */
    public static void markDown(String error) {
        DatabaseConfig.state = State.DOWN;
        DatabaseConfig.lastError = error;
    }

    /** Records that the database answered. */
    public static void markUp() {
        DatabaseConfig.state = State.UP;
        DatabaseConfig.lastError = null;
    }
}
