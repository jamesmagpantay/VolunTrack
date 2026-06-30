import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import view.LoginFrame;
import view.Theme;

/** Application entry point; launches the {@link LoginFrame} on the Swing EDT. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to the default cross-platform look and feel.
        }

        Theme.applyGlobalDefaults();

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
