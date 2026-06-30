package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import model.User;

/**
 * Main application window: a sidebar of nav buttons swaps panels in a
 * {@link CardLayout} content area, with a Logout button returning to {@link LoginFrame}.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String DASHBOARD = "Dashboard";
    private static final String VOLUNTEERS = "Volunteers";
    private static final String SHIFTS = "Shifts";
    private static final String ASSIGNMENTS = "Assignments";
    private static final String ROLE_LEADS = "Role Leads";
    private static final String REPORTS = "Reports";

    private static final Map<String, String> NAV_TOOLTIPS = new LinkedHashMap<>();
    static {
        NAV_TOOLTIPS.put(DASHBOARD, "Live summary of volunteers, shifts and capacity");
        NAV_TOOLTIPS.put(VOLUNTEERS, "Browse, search, add, edit and remove volunteers");
        NAV_TOOLTIPS.put(SHIFTS, "Manage event shifts and their times");
        NAV_TOOLTIPS.put(ASSIGNMENTS, "Schedule volunteers onto shifts, roles and locations");
        NAV_TOOLTIPS.put(ROLE_LEADS, "Manage the lead/supervisor for each role");
        NAV_TOOLTIPS.put(REPORTS, "Aggregate summaries and capacity utilisation");
    }

    private final User currentUser;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);

    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private String activeCard;

    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final VolunteersPanel volunteersPanel = new VolunteersPanel();
    private final ShiftsPanel shiftsPanel = new ShiftsPanel();
    private final AssignmentsPanel assignmentsPanel = new AssignmentsPanel();
    private final RoleLeadsPanel roleLeadsPanel = new RoleLeadsPanel();
    private final ReportsPanel reportsPanel = new ReportsPanel();

    public MainFrame(User user) {
        super("VolunTrack");
        this.currentUser = user;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 760); // restore bounds when un-maximised
        setMinimumSize(new Dimension(1024, 640));
        setLocationRelativeTo(null);
        setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);

        buildUi();
        showCard(DASHBOARD);
    }

    private void buildUi() {
        setLayout(new BorderLayout());

        contentPanel.add(dashboardPanel, DASHBOARD);
        contentPanel.add(volunteersPanel, VOLUNTEERS);
        contentPanel.add(shiftsPanel, SHIFTS);
        contentPanel.add(assignmentsPanel, ASSIGNMENTS);
        contentPanel.add(roleLeadsPanel, ROLE_LEADS);
        contentPanel.add(reportsPanel, REPORTS);

        add(buildSidebar(), BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setMinimumSize(new Dimension(230, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 20, 14));

        JLabel brand = new JLabel("VolunTrack");
        brand.setForeground(Theme.SIDEBAR_FG);
        // Shrink the brand font until it fits the sidebar's usable width.
        int available = 250 - 28;
        Font brandFont = Theme.BRAND;
        while (brandFont.getSize() > 12
                && brand.getFontMetrics(brandFont).stringWidth("VolunTrack") > available) {
            brandFont = brandFont.deriveFont(brandFont.getSize2D() - 1f);
        }
        brand.setFont(brandFont);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel who = new JLabel("Signed in: "
                + (currentUser == null ? "user" : currentUser.getUsername()));
        who.setForeground(Theme.SIDEBAR_MUTED);
        who.setAlignmentX(Component.CENTER_ALIGNMENT);

        sidebar.add(brand);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(who);
        sidebar.add(Box.createVerticalStrut(24));

        boolean first = true;
        for (String name : NAV_TOOLTIPS.keySet()) {
            if (!first) {
                sidebar.add(Box.createVerticalStrut(8));
            }
            first = false;
            sidebar.add(navButton(name));
        }

        sidebar.add(Box.createVerticalGlue());

        JButton logout = new JButton("Logout");
        logout.setAlignmentX(Component.CENTER_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        logout.setToolTipText("Sign out and return to the login screen");
        Theme.styleDanger(logout);
        logout.addActionListener(e -> doLogout());
        sidebar.add(logout);

        return sidebar;
    }

    private JButton navButton(String name) {
        final JButton button = new JButton(name);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        button.setFont(Theme.NAV);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 8));
        button.setForeground(Theme.SIDEBAR_FG);
        button.setBackground(Theme.SIDEBAR_BG);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText(NAV_TOOLTIPS.get(name));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!name.equals(activeCard)) {
                    button.setBackground(Theme.NAV_HOVER_BG);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!name.equals(activeCard)) {
                    button.setBackground(Theme.SIDEBAR_BG);
                }
            }
        });
        button.addActionListener(e -> showCard(name));
        navButtons.put(name, button);
        return button;
    }

    private void showCard(String name) {
        cardLayout.show(contentPanel, name);
        activeCard = name;
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(name);
            entry.getValue().setBackground(active ? Theme.NAV_ACTIVE_BG : Theme.SIDEBAR_BG);
            entry.getValue().setFont(entry.getValue().getFont().deriveFont(
                    active ? java.awt.Font.BOLD : java.awt.Font.PLAIN));
        }
        Component shown = currentCard();
        if (shown instanceof RefreshablePanel) {
            ((RefreshablePanel) shown).onDisplay();
        }
    }

    private Component currentCard() {
        for (Component c : contentPanel.getComponents()) {
            if (c.isVisible()) {
                return c;
            }
        }
        return null;
    }

    private void doLogout() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to log out?", "Logout",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            LoginFrame login = new LoginFrame();
            login.setVisible(true);
            dispose();
        }
    }
}
