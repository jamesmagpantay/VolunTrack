package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import dao.UserDAO;
import model.User;

/**
 * Login window. Authenticates against {@link UserDAO}; on success opens the
 * {@link MainFrame} and disposes itself, otherwise shows an error.
 */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final UserDAO userDAO = new UserDAO();

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel errorLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JButton loginButton = new JButton("Login");

    public LoginFrame() {
        super("VolunTrack — Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        buildUi();
        pack();
        setMinimumSize(new Dimension(480, Math.max(getHeight(), 320)));
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(loginButton);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JLabel title = new JLabel("VolunTrack", SwingConstants.CENTER);
        title.setFont(Theme.BRAND);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Please sign in to continue", SwingConstants.CENTER);
        subtitle.setForeground(Theme.TEXT_MUTED);

        JPanel header = new JPanel(new BorderLayout());
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        form.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        form.add(passwordField, gbc);

        errorLabel.setForeground(Theme.ERROR);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        usernameField.setToolTipText("Enter your username");
        passwordField.setToolTipText("Enter your password");
        loginButton.setToolTipText("Sign in with the credentials above");
        Theme.stylePrimary(loginButton);
        loginButton.addActionListener(e -> doLogin());
        buttons.add(loginButton);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.add(form, BorderLayout.CENTER);
        center.add(errorLabel, BorderLayout.SOUTH);

        root.add(header, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void doLogin() {
        final String username = usernameField.getText().trim();
        final String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Username and password are required.");
            return;
        }

        errorLabel.setText(" ");
        loginButton.setEnabled(false);
        // Re-enable only after async auth completes, so rapid clicks can't fire parallel calls.
        Async.run(this,
                () -> userDAO.authenticate(username, password),
                this::onLoginSuccess,
                () -> loginButton.setEnabled(true));
    }

    private void onLoginSuccess(User user) {
        loginButton.setEnabled(true);
        MainFrame main = new MainFrame(user);
        main.setVisible(true);
        dispose();
    }
}
