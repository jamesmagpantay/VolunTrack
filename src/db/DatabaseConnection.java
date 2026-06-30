package db;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

import exception.DataAccessException;

/**
 * Singleton JDBC connection factory. Defaults target MySQL on localhost / database
 * {@code event_volunteer_db}; a db.properties file in the working directory overrides them.
 * Requires MySQL Connector/J on the classpath (see BACKEND_README.md).
 */
public final class DatabaseConnection {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";

    private static String URL =
            "jdbc:mysql://localhost:3306/event_volunteer_db"
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static String USER = "root";
    private static String PASSWORD = "password";

    static {
        File cfg = new File("db.properties");
        if (cfg.exists()) {
            try (FileInputStream in = new FileInputStream(cfg)) {
                Properties p = new Properties();
                p.load(in);
                URL = p.getProperty("db.url", URL);
                USER = p.getProperty("db.user", USER);
                PASSWORD = p.getProperty("db.password", PASSWORD);
            } catch (IOException ignored) {
                // Fall back to the defaults if the file can't be read.
            }
        }
    }

    private static final DatabaseConnection INSTANCE = new DatabaseConnection();

    private DatabaseConnection() {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException(
                    "MySQL JDBC Driver (" + DRIVER + ") not found on classpath. "
                            + "Add MySQL Connector/J to the classpath.", ex);
        }
    }

    public static DatabaseConnection getInstance() {
        return INSTANCE;
    }

    /** Opens a new connection; callers must close it (use try-with-resources). */
    public Connection getConnection() throws DataAccessException {
        try {
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException ex) {
            throw new DataAccessException(
                    "Unable to connect to the database (" + URL + "). "
                            + "Check that MySQL is running and credentials are correct.", ex);
        }
    }
}
