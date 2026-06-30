package view;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import dao.AssignmentDAO;
import dao.LocationDAO;
import dao.ShiftDAO;
import dao.VolunteerDAO;
import model.Location;
import model.Volunteer;

/** Reports view: aggregate summaries rendered into a scrollable {@link JTextArea}. */
class ReportsPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private final VolunteerDAO volunteerDAO = new VolunteerDAO();
    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final LocationDAO locationDAO = new LocationDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();

    private final JTextArea reportArea = new JTextArea();

    ReportsPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(Theme.CONTENT_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = Theme.titleLabel("Reports");

        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        JButton copy = new JButton("Copy");
        JButton export = new JButton("Export…");
        JButton refresh = new JButton("Refresh");
        copy.setToolTipText("Copy the report text to the clipboard");
        export.setToolTipText("Save the report to a .txt file");
        refresh.setToolTipText("Regenerate the report from the latest data");
        Theme.styleSecondary(copy);
        Theme.styleSecondary(export);
        Theme.stylePrimary(refresh);
        copy.addActionListener(e -> copyToClipboard());
        export.addActionListener(e -> exportToFile());
        refresh.addActionListener(e -> onDisplay());
        actions.add(copy);
        actions.add(export);
        actions.add(refresh);

        header.add(title, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        reportArea.setEditable(false);
        reportArea.setFont(Theme.MONO);
        add(new JScrollPane(reportArea), BorderLayout.CENTER);
    }

    private void copyToClipboard() {
        java.awt.datatransfer.StringSelection selection =
                new java.awt.datatransfer.StringSelection(reportArea.getText());
        java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(selection, selection);
        JOptionPane.showMessageDialog(this, "Report copied to clipboard.",
                "Copied", JOptionPane.INFORMATION_MESSAGE);
    }

    private void exportToFile() {
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setSelectedFile(new java.io.File("voluntrack-report.txt"));
        if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.io.File file = chooser.getSelectedFile();
        try (java.io.Writer w = new java.io.OutputStreamWriter(
                new java.io.FileOutputStream(file), java.nio.charset.StandardCharsets.UTF_8)) {
            w.write(reportArea.getText());
            JOptionPane.showMessageDialog(this, "Report saved to:\n" + file.getAbsolutePath(),
                    "Exported", JOptionPane.INFORMATION_MESSAGE);
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save the report: " + ex.getMessage(),
                    "Export Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void onDisplay() {
        reportArea.setText("Generating report...");
        Async.run(this, this::buildReport, reportArea::setText);
    }

    private String buildReport() throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("            VOLUNTRACK — REPORT\n");
        sb.append("========================================\n\n");

        List<Volunteer> volunteers = volunteerDAO.getAll();
        int repeaters = 0;
        int newcomers = 0;
        int active = 0;
        int inactive = 0;
        for (Volunteer v : volunteers) {
            if ("Repeater".equalsIgnoreCase(v.getCategory())) {
                repeaters++;
            } else {
                newcomers++;
            }
            if ("Active".equalsIgnoreCase(v.getStatus())) {
                active++;
            } else if ("Inactive".equalsIgnoreCase(v.getStatus())) {
                inactive++;
            }
        }

        sb.append("VOLUNTEERS\n");
        sb.append("----------\n");
        sb.append(String.format("  Total volunteers : %d%n", volunteers.size()));
        sb.append(String.format("  Repeating        : %d%n", repeaters));
        sb.append(String.format("  New Joiners      : %d%n", newcomers));
        sb.append(String.format("  Active           : %d%n", active));
        sb.append(String.format("  Inactive         : %d%n", inactive));
        sb.append("\n");

        sb.append("SHIFTS\n");
        sb.append("------\n");
        sb.append(String.format("  Total shifts     : %d%n%n", shiftDAO.getAll().size()));

        sb.append("VENUE CAPACITY / UTILIZATION\n");
        sb.append("----------------------------\n");
        List<Location> locations = locationDAO.getAll();
        int totalCapacity = 0;
        int totalAssigned = 0;
        for (Location loc : locations) {
            int assigned = assignmentDAO.countByLocation(loc.getLocationId());
            int capacity = loc.getMaxCapacity();
            totalCapacity += capacity;
            totalAssigned += assigned;
            double pct = capacity == 0 ? 0.0 : (assigned * 100.0 / capacity);
            sb.append(String.format("  %-12s %-22s %3d / %-3d (%5.1f%%)%n",
                    loc.getLocationId(), loc.getVenueName(), assigned, capacity, pct));
        }
        sb.append("\n");
        double overall = totalCapacity == 0 ? 0.0 : (totalAssigned * 100.0 / totalCapacity);
        sb.append(String.format("  OVERALL          : %d / %d slots filled (%.1f%%)%n",
                totalAssigned, totalCapacity, overall));

        return sb.toString();
    }
}
