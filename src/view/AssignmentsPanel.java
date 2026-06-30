package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import dao.AssignmentDAO;
import dao.LocationDAO;
import dao.RoleDAO;
import dao.RoleLeadDAO;
import dao.ShiftDAO;
import dao.VolunteerDAO;
import exception.ValidationException;
import model.Location;
import model.Role;
import model.RoleLead;
import model.Shift;
import model.Volunteer;
import model.VolunteerAssignment;
import util.ValidationUtil;

/**
 * Assignments view: selectors for Volunteer / Shift / Role / Location, a table of
 * assignments, and a Schedule action. The Lead is derived from the selected Role.
 */
class AssignmentsPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS =
            {"Assignment ID", "Volunteer", "Shift", "Role", "Lead", "Location"};
    private static final String[] COLUMN_TOOLTIPS = {
            "Unique assignment ID", "The scheduled volunteer", "The assigned shift",
            "The role being performed", "The lead supervising the role",
            "The venue for this assignment"};

    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final VolunteerDAO volunteerDAO = new VolunteerDAO();
    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final RoleDAO roleDAO = new RoleDAO();
    private final RoleLeadDAO roleLeadDAO = new RoleLeadDAO();
    private final LocationDAO locationDAO = new LocationDAO();

    private static final String ALL_ROLES = "All Roles";
    private static final String ALL_LOCATIONS = "All Locations";

    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> roleFilter = new JComboBox<>();
    private final JComboBox<String> locationFilter = new JComboBox<>();
    private List<VolunteerAssignment> loaded = new ArrayList<>();
    private boolean suppressFilter = false;
    private final JTextField assignmentIdField = IdField.create("ASN-", 10);
    private final JComboBox<Volunteer> volunteerBox = new JComboBox<>();
    private final JComboBox<Shift> shiftBox = new JComboBox<>();
    private final JComboBox<Role> roleBox = new JComboBox<>();
    private final JComboBox<Location> locationBox = new JComboBox<>();
    private final JLabel leadValue = new JLabel("-");
    private List<RoleLead> leads = new ArrayList<>();

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = Theme.createTable(tableModel);
    private final TablePaginator<VolunteerAssignment> paginator =
            new TablePaginator<>(tableModel, a -> new Object[]{
                    a.getAssignmentId(),
                    label(a.getVolunteer() == null ? null : a.getVolunteer().toString()),
                    a.getShiftId(),
                    label(a.getRole() == null ? null : a.getRole().getRoleName()),
                    label(a.getLead() == null ? null : a.getLead().getFullName()),
                    label(a.getLocation() == null ? null : a.getLocation().getVenueName())});

    AssignmentsPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(Theme.CONTENT_BG);

        Theme.setHeaderTooltips(table, COLUMN_TOOLTIPS);
        Theme.setColumnWeights(table, 1.0, 1.6, 1.2, 1.0, 1.3, 1.2);

        add(buildTop(), BorderLayout.NORTH);

        add(buildForm(), BorderLayout.WEST);

        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(paginator.getControls(), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton delete = new JButton("Delete Selected");
        JButton refresh = new JButton("Refresh");
        delete.setToolTipText("Delete the selected assignment(s)");
        refresh.setToolTipText("Reload selectors and the assignments table");
        Theme.styleDanger(delete);
        Theme.styleSecondary(refresh);
        delete.addActionListener(e -> deleteSelected());
        refresh.addActionListener(e -> onDisplay());
        buttons.add(delete);
        buttons.add(refresh);
        add(buttons, BorderLayout.SOUTH);

        roleBox.addActionListener(e -> syncLeadToRole());
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = Theme.titleLabel("Assignments");

        JPanel searchBar = new JPanel(new WrapLayout(FlowLayout.RIGHT, 6, 4));
        searchBar.setOpaque(false);
        JButton searchBtn = new JButton("Search");
        JButton showAllBtn = new JButton("Show All");
        searchBtn.setToolTipText("Find assignments matching the text");
        showAllBtn.setToolTipText("Clear the search and filters and list every assignment");
        searchField.setToolTipText("Search by assignment ID or volunteer name");
        roleFilter.setToolTipText("Show only assignments for this role");
        locationFilter.setToolTipText("Show only assignments at this location");
        roleFilter.addItem(ALL_ROLES);
        locationFilter.addItem(ALL_LOCATIONS);
        Theme.styleSecondary(searchBtn);
        Theme.styleSecondary(showAllBtn);
        searchBtn.addActionListener(e -> doSearch());
        showAllBtn.addActionListener(e -> {
            searchField.setText("");
            roleFilter.setSelectedIndex(0);
            locationFilter.setSelectedIndex(0);
            reloadTable();
        });
        searchField.addActionListener(e -> doSearch());
        roleFilter.addActionListener(e -> { if (!suppressFilter) applyView(); });
        locationFilter.addActionListener(e -> { if (!suppressFilter) applyView(); });
        searchBar.add(new JLabel("Role:"));
        searchBar.add(roleFilter);
        searchBar.add(new JLabel("Location:"));
        searchBar.add(locationFilter);
        searchBar.add(new JLabel("Search (ID or name):"));
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(showAllBtn);

        top.add(title, BorderLayout.WEST);
        top.add(searchBar, BorderLayout.CENTER);
        return top;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.setOpaque(false);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Schedule a Volunteer"),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));

        assignmentIdField.setToolTipText("A unique ID for this assignment");
        volunteerBox.setToolTipText("The volunteer to schedule");
        shiftBox.setToolTipText("The shift to assign the volunteer to");
        roleBox.setToolTipText("The role the volunteer will perform (sets the Lead automatically)");
        locationBox.setToolTipText("The venue where the volunteer will serve");
        leadValue.setToolTipText("The lead supervising the selected role (filled in automatically)");
        leadValue.setForeground(Theme.TEXT_MUTED);

        form.add(new JLabel("Assignment ID:"));
        form.add(assignmentIdField);
        form.add(new JLabel("Volunteer:"));
        form.add(volunteerBox);
        form.add(new JLabel("Shift:"));
        form.add(shiftBox);
        form.add(new JLabel("Role:"));
        form.add(roleBox);
        form.add(new JLabel("Lead (auto):"));
        form.add(leadValue);
        form.add(new JLabel("Location:"));
        form.add(locationBox);

        JButton schedule = new JButton("Schedule");
        JButton clear = new JButton("Clear");
        schedule.setToolTipText("Create the assignment from the selections above");
        clear.setToolTipText("Reset all fields in this form");
        Theme.styleSuccess(schedule);
        Theme.styleSecondary(clear);
        schedule.addActionListener(e -> doSchedule());
        clear.addActionListener(e -> clearForm());
        form.add(new JLabel(" "));
        form.add(schedule);
        form.add(clear);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(form, BorderLayout.NORTH);
        wrapper.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        wrapper.setPreferredSize(new java.awt.Dimension(260, 0));
        return wrapper;
    }

    private void clearForm() {
        IdField.reset(assignmentIdField, "ASN-");
        if (volunteerBox.getItemCount() > 0) {
            volunteerBox.setSelectedIndex(0);
        }
        if (shiftBox.getItemCount() > 0) {
            shiftBox.setSelectedIndex(0);
        }
        if (roleBox.getItemCount() > 0) {
            roleBox.setSelectedIndex(0);
        }
        if (locationBox.getItemCount() > 0) {
            locationBox.setSelectedIndex(0);
        }
        syncLeadToRole();
    }

    @Override
    public void onDisplay() {
        reloadCombos();
        reloadTable();
    }

    private void reloadCombos() {
        Async.run(this, () -> {
            ComboData data = new ComboData();
            data.volunteers = volunteerDAO.getAll();
            data.shifts = shiftDAO.getAll();
            data.roles = roleDAO.getAll();
            data.leads = roleLeadDAO.getAll();
            data.locations = locationDAO.getAll();
            return data;
        }, data -> {
            fill(volunteerBox, data.volunteers);
            fill(shiftBox, data.shifts);
            fill(roleBox, data.roles);
            fill(locationBox, data.locations);
            rebuildFilters(data.roles, data.locations);
            leads = data.leads;
            syncLeadToRole();
        });
    }

    private void rebuildFilters(List<Role> roles, List<Location> locations) {
        suppressFilter = true;
        String prevRole = (String) roleFilter.getSelectedItem();
        String prevLocation = (String) locationFilter.getSelectedItem();
        roleFilter.removeAllItems();
        roleFilter.addItem(ALL_ROLES);
        for (Role r : roles) {
            roleFilter.addItem(r.getRoleName());
        }
        locationFilter.removeAllItems();
        locationFilter.addItem(ALL_LOCATIONS);
        for (Location l : locations) {
            locationFilter.addItem(l.getVenueName());
        }
        roleFilter.setSelectedItem(prevRole == null ? ALL_ROLES : prevRole);
        locationFilter.setSelectedItem(prevLocation == null ? ALL_LOCATIONS : prevLocation);
        suppressFilter = false;
    }

    private <T> void fill(JComboBox<T> box, List<T> items) {
        box.removeAllItems();
        for (T item : items) {
            box.addItem(item);
        }
    }

    private RoleLead currentLead() {
        Role role = (Role) roleBox.getSelectedItem();
        if (role == null) {
            return null;
        }
        for (RoleLead lead : leads) {
            if (role.getRoleId().equals(lead.getRoleId())) {
                return lead;
            }
        }
        return null;
    }

    private void syncLeadToRole() {
        RoleLead lead = currentLead();
        leadValue.setText(lead == null ? "-" : lead.getFullName() + " (" + lead.getLeadId() + ")");
    }

    private void reloadTable() {
        Async.run(this, assignmentDAO::getAll, this::populate);
    }

    private void populate(List<VolunteerAssignment> assignments) {
        loaded = assignments;
        applyView();
    }

    private void applyView() {
        final String role = (String) roleFilter.getSelectedItem();
        final String location = (String) locationFilter.getSelectedItem();
        final boolean filterRole = roleFilter.getSelectedIndex() > 0 && role != null;
        final boolean filterLocation =
                locationFilter.getSelectedIndex() > 0 && location != null;

        List<VolunteerAssignment> view = new ArrayList<>();
        for (VolunteerAssignment a : loaded) {
            String roleName = a.getRole() == null ? null : a.getRole().getRoleName();
            String venue = a.getLocation() == null ? null : a.getLocation().getVenueName();
            if (filterRole && !role.equals(roleName)) {
                continue;
            }
            if (filterLocation && !location.equals(venue)) {
                continue;
            }
            view.add(a);
        }
        paginator.setData(view);
    }

    private void doSearch() {
        final String keyword = searchField.getText().trim();
        Async.run(this, () -> assignmentDAO.search(keyword), result -> {
            populate(result);
            if (result.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "No assignments matched: " + keyword,
                        "No Results", JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    private String label(String value) {
        return value == null ? "-" : value;
    }

    private void doSchedule() {
        final String id = assignmentIdField.getText().trim();
        final Volunteer volunteer = (Volunteer) volunteerBox.getSelectedItem();
        final Shift shift = (Shift) shiftBox.getSelectedItem();
        final Role role = (Role) roleBox.getSelectedItem();
        final RoleLead lead = currentLead();
        final Location location = (Location) locationBox.getSelectedItem();

        try {
            ValidationUtil.validateAssignmentId(id);
            if (volunteer == null || shift == null || role == null || location == null) {
                throw new ValidationException(
                        "Volunteer, Shift, Role and Location must all be selected.");
            }
        } catch (ValidationException ex) {
            Async.showError(this, ex);
            return;
        }

        final VolunteerAssignment assignment = new VolunteerAssignment(
                id, volunteer, shift, role, lead, location);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Schedule volunteer " + volunteer.getFullName()
                        + " (assignment " + id + ")?",
                "Confirm Schedule",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        Async.run(this, () -> {
            assignmentDAO.schedule(assignment);
            return null;
        }, ignored -> {
            IdField.reset(assignmentIdField, "ASN-");
            JOptionPane.showMessageDialog(this,
                    "Volunteer scheduled successfully.",
                    "Scheduled", JOptionPane.INFORMATION_MESSAGE);
            reloadTable();
        });
    }

    private void deleteSelected() {
        int[] selectedRows = table.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select one or more assignments first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final List<VolunteerAssignment> toDelete = new ArrayList<>();
        for (int row : selectedRows) {
            toDelete.add(paginator.itemAt(table.convertRowIndexToModel(row)));
        }

        String prompt = toDelete.size() == 1
                ? "Delete assignment " + toDelete.get(0).getAssignmentId() + "?"
                : "Delete " + toDelete.size() + " selected assignments?";
        int choice = JOptionPane.showConfirmDialog(this, prompt,
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            for (VolunteerAssignment a : toDelete) {
                assignmentDAO.delete(a.getAssignmentId());
            }
            return null;
        }, ignored -> reloadTable());
    }

    private static final class ComboData {
        List<Volunteer> volunteers;
        List<Shift> shifts;
        List<Role> roles;
        List<RoleLead> leads;
        List<Location> locations;
    }
}
