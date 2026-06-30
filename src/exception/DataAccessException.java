package exception;

/** Wraps low-level data-access failures so the UI layer never imports JDBC types. */
public class DataAccessException extends Exception {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
