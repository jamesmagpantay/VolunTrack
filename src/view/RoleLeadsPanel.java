package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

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

import dao.RoleDAO;
import dao.RoleLeadDAO;
import exception.ValidationException;
import model.Role;
import model.RoleLead;
import util.ValidationUtil;

/** Role Leads view: searchable table of role supervisors with Add / Update / Delete. */
class RoleLeadsPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS =
            {"Lead ID", "Role", "Full Name", "Email", "Phone"};
    private static final String[] COLUMN_TOOLTIPS = {
            "Unique role lead ID", "The role this lead supervises", "Lead's full name",
            "Email address", "Contact phone number"};

    private final RoleLeadDAO roleLeadDAO = new RoleLeadDAO();
    private final RoleDAO roleDAO = new RoleDAO();

    private final Map<String, String> roleNames = new HashMap<>();

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private static final String ALL_ROLES = "All Roles";

    private final JTable table = Theme.createTable(tableModel);
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> roleFilter = new JComboBox<>();
    private final JLabel summaryLabel = new JLabel();
    private List<RoleLead> loaded = new ArrayList<>();
    private boolean suppressFilter = false;
    private final TablePaginator<RoleLead> paginator =
            new TablePaginator<>(tableModel, l -> new Object[]{
                    l.getLeadId(), roleLabel(l.getRoleId()), l.getFullName(),
                    l.getEmail(), l.getPhone()});

    RoleLeadsPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(Theme.CONTENT_BG);

        Theme.setHeaderTooltips(table, COLUMN_TOOLTIPS);
        Theme.setColumnWeights(table, 0.7, 1.0, 1.6, 1.9, 1.1);

        add(buildTop(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(buildSummary(), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        add(buildButtons(), BorderLayout.SOUTH);
    }

    private JPanel buildSummary() {
        JPanel summary = new JPanel(new BorderLayout());
        summary.setOpaque(false);
        summaryLabel.setFont(Theme.BODY_BOLD);
        summaryLabel.setForeground(Theme.TEXT_PRIMARY);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(summaryLabel);
        summary.add(left, BorderLayout.WEST);
        summary.add(paginator.getControls(), BorderLayout.EAST);
        return summary;
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = Theme.titleLabel("Role Leads");

        JPanel searchBar = new JPanel(new WrapLayout(FlowLayout.RIGHT, 6, 4));
        searchBar.setOpaque(false);
        JButton searchBtn = new JButton("Search");
        JButton showAllBtn = new JButton("Show All");
        searchBtn.setToolTipText("Find role leads matching the text");
        showAllBtn.setToolTipText("Clear the search and filter and list every role lead");
        searchField.setToolTipText("Search by lead ID or name");
        roleFilter.setToolTipText("Show only leads of this role");
        roleFilter.addItem(ALL_ROLES);
        Theme.styleSecondary(searchBtn);
        Theme.styleSecondary(showAllBtn);
        searchBtn.addActionListener(e -> doSearch());
        showAllBtn.addActionListener(e -> {
            searchField.setText("");
            roleFilter.setSelectedIndex(0);
            loadAll();
        });
        searchField.addActionListener(e -> doSearch());
        roleFilter.addActionListener(e -> { if (!suppressFilter) applyView(); });
        searchBar.add(new JLabel("Role:"));
        searchBar.add(roleFilter);
        searchBar.add(new JLabel("Search (ID or name):"));
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(showAllBtn);

        top.add(title, BorderLayout.WEST);
        top.add(searchBar, BorderLayout.CENTER);
        return top;
    }

    private JPanel buildButtons() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton add = new JButton("Add");
        JButton update = new JButton("Update");
        JButton delete = new JButton("Delete");
        add.setToolTipText("Add a new role lead");
        update.setToolTipText("Edit the selected role lead");
        delete.setToolTipText("Delete the selected role lead(s)");
        Theme.styleSuccess(add);
        Theme.stylePrimary(update);
        Theme.styleDanger(delete);
        add.addActionListener(e -> showForm(null));
        update.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());
        buttons.add(add);
        buttons.add(update);
        buttons.add(delete);
        return buttons;
    }

    @Override
    public void onDisplay() {
        loadAll();
    }

    private void loadAll() {
        Async.run(this, roleDAO::getAll, roles -> {
            roleNames.clear();
            for (Role r : roles) {
                roleNames.put(r.getRoleId(), r.getRoleId() + " - " + r.getRoleName());
            }
            rebuildRoleFilter();
            Async.run(this, roleLeadDAO::getAll, this::populate);
        });
    }

    private void rebuildRoleFilter() {
        final String prev = (String) roleFilter.getSelectedItem();
        suppressFilter = true;
        roleFilter.removeAllItems();
        roleFilter.addItem(ALL_ROLES);
        for (String label : new TreeSet<>(roleNames.values())) {
            roleFilter.addItem(label);
        }
        roleFilter.addItem("(unassigned)");
        roleFilter.setSelectedItem(prev == null ? ALL_ROLES : prev);
        suppressFilter = false;
    }

    private void doSearch() {
        final String keyword = searchField.getText().trim().toLowerCase();
        if (keyword.isEmpty()) {
            loadAll();
            return;
        }
        Async.run(this, roleLeadDAO::getAll, all -> {
            java.util.List<RoleLead> matches = new java.util.ArrayList<>();
            for (RoleLead l : all) {
                if ((l.getLeadId() != null && l.getLeadId().toLowerCase().contains(keyword))
                        || (l.getFullName() != null
                                && l.getFullName().toLowerCase().contains(keyword))) {
                    matches.add(l);
                }
            }
            populate(matches);
            if (matches.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "No role leads matched: " + searchField.getText().trim(),
                        "No Results", JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    private void populate(List<RoleLead> leads) {
        loaded = leads;
        applyView();
    }

    private void applyView() {
        final String selected = (String) roleFilter.getSelectedItem();
        final boolean filtering = roleFilter.getSelectedIndex() > 0 && selected != null;
        List<RoleLead> view = new ArrayList<>();
        for (RoleLead l : loaded) {
            if (filtering && !roleLabel(l.getRoleId()).equals(selected)) {
                continue;
            }
            view.add(l);
        }
        paginator.setData(view);
        summaryLabel.setText("Total leads: " + view.size());
    }

    private String roleLabel(String roleId) {
        if (roleId == null || roleId.isEmpty()) {
            return "(unassigned)";
        }
        return roleNames.getOrDefault(roleId, roleId);
    }

    private RoleLead selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select a role lead first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return paginator.itemAt(table.convertRowIndexToModel(row));
    }

    private void editSelected() {
        RoleLead l = selected();
        if (l != null) {
            showForm(l);
        }
    }

    private void deleteSelected() {
        int[] selectedRows = table.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select one or more role leads first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final java.util.List<RoleLead> toDelete = new java.util.ArrayList<>();
        for (int row : selectedRows) {
            toDelete.add(paginator.itemAt(table.convertRowIndexToModel(row)));
        }

        String prompt = toDelete.size() == 1
                ? "Delete role lead " + toDelete.get(0).getLeadId()
                        + " - " + toDelete.get(0).getFullName() + "?"
                : "Delete " + toDelete.size() + " selected role leads?";
        int choice = JOptionPane.showConfirmDialog(this, prompt,
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            for (RoleLead l : toDelete) {
                roleLeadDAO.delete(l.getLeadId());
            }
            return null;
        }, ignored -> loadAll());
    }

    private void showForm(RoleLead existing) {
        final boolean editing = existing != null;

        Async.run(this, roleDAO::getAll, roles -> {
            JTextField idField = editing
                    ? new JTextField(existing.getLeadId())
                    : IdField.create("LED-", 10);
            idField.setEditable(!editing);
            JTextField nameField =
                    new JTextField(existing == null ? "" : existing.getFullName());
            JTextField emailField =
                    new JTextField(existing == null ? "" : existing.getEmail());
            JTextField phoneField =
                    new JTextField(existing == null ? "" : existing.getPhone());

            idField.setToolTipText("A unique ID for this role lead (cannot be changed later)");
            nameField.setToolTipText("The lead's full name");
            emailField.setToolTipText("The lead's email address (optional)");
            phoneField.setToolTipText("The lead's contact phone number (optional)");

            JComboBox<Role> roleBox = new JComboBox<>();
            roleBox.setToolTipText("The role this lead supervises");
            roleBox.addItem(null);
            for (Role r : roles) {
                roleBox.addItem(r);
                if (editing && r.getRoleId().equals(existing.getRoleId())) {
                    roleBox.setSelectedItem(r);
                }
            }
            roleBox.setRenderer(new javax.swing.DefaultListCellRenderer() {
                private static final long serialVersionUID = 1L;
                @Override
                public java.awt.Component getListCellRendererComponent(
                        javax.swing.JList<?> list, Object value, int index,
                        boolean isSelected, boolean cellHasFocus) {
                    Object text = value == null ? "(unassigned)" : value;
                    return super.getListCellRendererComponent(
                            list, text, index, isSelected, cellHasFocus);
                }
            });

            JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
            form.add(new JLabel("Lead ID:"));
            form.add(idField);
            form.add(new JLabel("Role:"));
            form.add(roleBox);
            form.add(new JLabel("Full Name:"));
            form.add(nameField);
            form.add(new JLabel("Email:"));
            form.add(emailField);
            form.add(new JLabel("Phone:"));
            form.add(phoneField);

            int result = JOptionPane.showConfirmDialog(this, form,
                    editing ? "Update Role Lead" : "Add Role Lead",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return;
            }

            try {
                ValidationUtil.validateLeadId(idField.getText());
                ValidationUtil.validateFullName(nameField.getText());
                if (!emailField.getText().trim().isEmpty()) {
                    ValidationUtil.validateEmail(emailField.getText());
                }
                if (!phoneField.getText().trim().isEmpty()) {
                    ValidationUtil.validatePhone(phoneField.getText());
                }
            } catch (ValidationException ex) {
                Async.showError(this, ex);
                return;
            }

            Role chosen = (Role) roleBox.getSelectedItem();
            final RoleLead lead = new RoleLead(
                    idField.getText().trim(),
                    chosen == null ? null : chosen.getRoleId(),
                    nameField.getText().trim(),
                    emailField.getText().trim(),
                    phoneField.getText().trim());

            int confirm = JOptionPane.showConfirmDialog(this,
                    (editing ? "Update role lead " : "Add role lead ")
                            + lead.getLeadId() + " - " + lead.getFullName() + "?",
                    editing ? "Confirm Update" : "Confirm Add",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }

            Async.run(this, () -> {
                if (editing) {
                    roleLeadDAO.update(lead);
                } else {
                    roleLeadDAO.insert(lead);
                }
                return null;
            }, ignored -> loadAll());
        });
    }
}
