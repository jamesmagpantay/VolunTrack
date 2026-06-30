package view;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import exception.DataAccessException;
import exception.ValidationException;

/**
 * Runs a DAO call off the Event Dispatch Thread via {@link SwingWorker} and
 * delivers the result back on the EDT, showing any error in a {@link JOptionPane}.
 */
final class Async {

    private Async() {
    }

    static <T> void run(Component owner, Callable<T> task, Consumer<T> onSuccess) {
        run(owner, task, onSuccess, null);
    }

    /** As {@link #run(Component, Callable, Consumer)}, plus an EDT callback after any failure. */
    static <T> void run(Component owner, Callable<T> task, Consumer<T> onSuccess,
            Runnable onFailure) {
        final Window window = owner == null ? null : SwingUtilities.getWindowAncestor(owner);
        setBusy(window, true);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                setBusy(window, false);
                // Window may have been closed while the task ran; avoid touching disposed components.
                if (owner != null && !owner.isDisplayable()) {
                    return;
                }
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    fail(owner, ex, onFailure);
                } catch (ExecutionException ex) {
                    fail(owner, ex.getCause() == null ? ex : ex.getCause(), onFailure);
                } catch (RuntimeException ex) {
                    fail(owner, ex, onFailure);
                }
            }
        }.execute();
    }

    private static void fail(Component owner, Throwable error, Runnable onFailure) {
        showError(owner, error);
        if (onFailure != null) {
            onFailure.run();
        }
    }

    private static void setBusy(Window window, boolean busy) {
        if (window != null) {
            window.setCursor(Cursor.getPredefinedCursor(
                    busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        }
    }

    static void showError(Component owner, Throwable error) {
        if (error instanceof ValidationException) {
            JOptionPane.showMessageDialog(owner, error.getMessage(),
                    "Invalid Input", JOptionPane.WARNING_MESSAGE);
        } else if (error instanceof DataAccessException) {
            JOptionPane.showMessageDialog(owner, error.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        } else {
            String msg = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            JOptionPane.showMessageDialog(owner, "Unexpected error: " + msg,
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
