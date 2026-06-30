package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import dao.AssignmentDAO;
import dao.LocationDAO;
import dao.MeetingDAO;
import dao.RoleDAO;
import dao.RoleLeadDAO;
import dao.ShiftDAO;
import dao.VolunteerDAO;
import model.Location;
import model.Volunteer;

/**
 * Dashboard view: live summary cards plus breakdown panels (volunteer status,
 * category, per-location capacity, and at-a-glance stats), computed from the DAOs.
 */
class DashboardPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private final VolunteerDAO volunteerDAO = new VolunteerDAO();
    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final LocationDAO locationDAO = new LocationDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final RoleDAO roleDAO = new RoleDAO();
    private final RoleLeadDAO roleLeadDAO = new RoleLeadDAO();
    private final MeetingDAO meetingDAO = new MeetingDAO();

    private final JLabel volunteersValue = bigValue("—");
    private final JLabel shiftsValue = bigValue("—");
    private final JLabel capacityValue = bigValue("—");
    private final JLabel assignmentsValue = bigValue("—");

    private static final Color ACCENT = new Color(142, 68, 173);

    private final JPanel statusContent = listColumn();
    private final JPanel categoryContent = listColumn();
    private final JPanel capacityContent = listColumn();
    private final JPanel quickContent = listColumn();

    DashboardPanel() {
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        setBackground(Theme.CONTENT_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.titleLabel("Dashboard"), BorderLayout.WEST);
        JButton refresh = new JButton("Refresh");
        refresh.setToolTipText("Reload the latest figures from the database");
        Theme.styleSecondary(refresh);
        refresh.addActionListener(e -> onDisplay());
        header.add(refresh, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.setOpaque(false);
        cards.add(card("Total Volunteers", volunteersValue, Theme.PRIMARY));
        cards.add(card("Total Shifts", shiftsValue, Theme.SUCCESS));
        cards.add(card("Capacity Filled", capacityValue, Theme.WARNING));
        cards.add(card("Assignments", assignmentsValue, ACCENT));

        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);
        grid.add(sectionCard("Volunteers by Status", statusContent));
        grid.add(sectionCard("Volunteers by Category", categoryContent));
        grid.add(sectionCard("Location Capacity", capacityContent));
        grid.add(sectionCard("At a Glance", quickContent));

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(cards, BorderLayout.NORTH);
        body.add(grid, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    private JLabel bigValue(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(Color.WHITE);
        label.setFont(Theme.CARD_VALUE);
        return label;
    }

    private JPanel card(String caption, JLabel value, Color color) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(color);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JLabel cap = new JLabel(caption, SwingConstants.CENTER);
        cap.setForeground(Color.WHITE);
        cap.setFont(Theme.CARD_CAPTION);

        panel.add(value, BorderLayout.CENTER);
        panel.add(cap, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(0, 140));
        return panel;
    }

    private static JPanel listColumn() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    private JPanel sectionCard(String title, JPanel content) {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel heading = new JLabel(title);
        heading.setFont(Theme.BODY_BOLD.deriveFont(17f));
        heading.setForeground(Theme.TEXT_PRIMARY);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        card.add(heading, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onDisplay() {
        Async.run(this, this::computeStats, this::applyStats);
    }

    private Stats computeStats() throws Exception {
        Stats s = new Stats();

        List<Volunteer> volunteers = volunteerDAO.getAll();
        s.totalVolunteers = volunteers.size();
        for (Volunteer v : volunteers) {
            s.byStatus.merge(orUnspecified(v.getStatus()), 1, Integer::sum);
            s.byCategory.merge(orUnspecified(v.getCategory()), 1, Integer::sum);
        }

        s.totalShifts = shiftDAO.getAll().size();
        s.assignments = assignmentDAO.getAll().size();

        for (Location loc : locationDAO.getAll()) {
            int filled = assignmentDAO.countByLocation(loc.getLocationId());
            s.totalCapacity += loc.getMaxCapacity();
            s.filled += filled;
            s.locations.add(new LocationFill(loc.getVenueName(), filled, loc.getMaxCapacity()));
        }
        s.locations.sort(Comparator.comparingDouble(LocationFill::ratio).reversed());

        s.roles = roleDAO.getAll().size();
        s.leads = roleLeadDAO.getAll().size();
        s.meetings = meetingDAO.getAll().size();
        return s;
    }

    private void applyStats(Stats s) {
        volunteersValue.setText(String.valueOf(s.totalVolunteers));
        shiftsValue.setText(String.valueOf(s.totalShifts));
        capacityValue.setText(s.filled + " / " + s.totalCapacity);
        assignmentsValue.setText(String.valueOf(s.assignments));

        rebuildBreakdown(statusContent, s.byStatus, s.totalVolunteers, Theme.SUCCESS);
        rebuildBreakdown(categoryContent, s.byCategory, s.totalVolunteers, Theme.PRIMARY);
        rebuildCapacity(s.locations);
        rebuildQuickStats(s);
    }

    private void rebuildBreakdown(JPanel content, Map<String, Integer> data,
            int total, Color color) {
        content.removeAll();
        if (data.isEmpty()) {
            content.add(emptyNote("No volunteers recorded yet."));
        } else {
            List<Map.Entry<String, Integer>> entries = new ArrayList<>(data.entrySet());
            entries.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
            for (Map.Entry<String, Integer> e : entries) {
                int count = e.getValue();
                int pct = total == 0 ? 0 : Math.round(count * 100f / total);
                content.add(breakdownRow(e.getKey(), count + "  (" + pct + "%)",
                        total == 0 ? 0 : (double) count / total, color));
                content.add(Box.createVerticalStrut(10));
            }
        }
        content.revalidate();
        content.repaint();
    }

    private void rebuildCapacity(List<LocationFill> locations) {
        capacityContent.removeAll();
        if (locations.isEmpty()) {
            capacityContent.add(emptyNote("No locations defined yet."));
        } else {
            for (LocationFill lf : locations) {
                int pct = Math.round((float) lf.ratio() * 100);
                Color color = lf.ratio() >= 1.0 ? Theme.DANGER
                        : lf.ratio() >= 0.7 ? Theme.WARNING : Theme.SUCCESS;
                capacityContent.add(breakdownRow(lf.venue,
                        lf.filled + " / " + lf.cap + "  (" + pct + "%)", lf.ratio(), color));
                capacityContent.add(Box.createVerticalStrut(10));
            }
        }
        capacityContent.revalidate();
        capacityContent.repaint();
    }

    private void rebuildQuickStats(Stats s) {
        quickContent.removeAll();
        float overall = s.totalCapacity == 0 ? 0 : s.filled * 100f / s.totalCapacity;
        float avgPerVol = s.totalVolunteers == 0 ? 0 : (float) s.assignments / s.totalVolunteers;
        LocationFill busiest = s.locations.isEmpty() ? null : s.locations.get(0);

        quickContent.add(statRow("Locations", String.valueOf(s.locations.size())));
        quickContent.add(statRow("Roles", String.valueOf(s.roles)));
        quickContent.add(statRow("Role Leads", String.valueOf(s.leads)));
        quickContent.add(statRow("Meetings", String.valueOf(s.meetings)));
        quickContent.add(statRow("Overall capacity used",
                s.filled + " / " + s.totalCapacity + String.format("  (%.0f%%)", overall)));
        quickContent.add(statRow("Avg assignments / volunteer", String.format("%.1f", avgPerVol)));
        quickContent.add(statRow("Busiest location", busiest == null ? "—"
                : busiest.venue + String.format("  (%.0f%%)", busiest.ratio() * 100)));

        quickContent.revalidate();
        quickContent.repaint();
    }

    private JComponent breakdownRow(String label, String value, double ratio, Color color) {
        JPanel row = new JPanel(new BorderLayout(0, 6));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel name = new JLabel(label);
        name.setForeground(Theme.TEXT_PRIMARY);
        JLabel val = new JLabel(value);
        val.setForeground(Theme.TEXT_MUTED);
        top.add(name, BorderLayout.WEST);
        top.add(val, BorderLayout.EAST);

        row.add(top, BorderLayout.NORTH);
        row.add(new Bar(ratio, color), BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private JComponent statRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));

        JLabel name = new JLabel(label);
        name.setForeground(Theme.TEXT_MUTED);
        JLabel val = new JLabel(value);
        val.setFont(Theme.BODY_BOLD);
        val.setForeground(Theme.TEXT_PRIMARY);

        row.add(name, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private JComponent emptyNote(String text) {
        JLabel note = new JLabel(text);
        note.setForeground(Theme.TEXT_MUTED);
        note.setAlignmentX(LEFT_ALIGNMENT);
        return note;
    }

    private static String orUnspecified(String value) {
        return value == null || value.trim().isEmpty() ? "Unspecified" : value.trim();
    }

    /** A thin rounded progress bar painting a coloured fill over a grey track. */
    private static final class Bar extends JComponent {
        private static final long serialVersionUID = 1L;
        private final double ratio;
        private final Color color;

        Bar(double ratio, Color color) {
            this.ratio = Math.max(0, Math.min(1, ratio));
            this.color = color;
            setPreferredSize(new Dimension(10, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int arc = h;
            g2.setColor(Theme.TABLE_GRID);
            g2.fillRoundRect(0, 0, w, h, arc, arc);
            int fill = (int) Math.round(w * ratio);
            if (fill > 0) {
                g2.setColor(color);
                g2.fillRoundRect(0, 0, Math.max(fill, arc), h, arc, arc);
            }
            g2.dispose();
        }
    }

    private static final class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final int arc;
        private final Color fill;

        RoundedPanel(int arc, Color fill) {
            this.arc = arc;
            this.fill = fill;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class LocationFill {
        final String venue;
        final int filled;
        final int cap;

        LocationFill(String venue, int filled, int cap) {
            this.venue = venue;
            this.filled = filled;
            this.cap = cap;
        }

        double ratio() {
            return cap == 0 ? 0 : (double) filled / cap;
        }
    }

    private static final class Stats {
        int totalVolunteers;
        int totalShifts;
        int totalCapacity;
        int filled;
        int assignments;
        int roles;
        int leads;
        int meetings;
        final Map<String, Integer> byStatus = new LinkedHashMap<>();
        final Map<String, Integer> byCategory = new LinkedHashMap<>();
        final List<LocationFill> locations = new ArrayList<>();
    }
}
