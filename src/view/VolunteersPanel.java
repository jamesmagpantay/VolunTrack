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

import dao.VolunteerDAO;
import exception.ValidationException;
import model.Volunteer;
import util.ValidationUtil;

/** Volunteers view: searchable table of volunteers with Add / Update / Delete. */
class VolunteersPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS =
            {"ID", "Full Name", "Email", "Phone", "Status", "Category"};
    private static final String[] COLUMN_TOOLTIPS = {
            "Unique volunteer ID", "Volunteer's full name", "Email address",
            "Contact phone number", "Active or Inactive",
            "Repeater (returning) or New Joiner"};
    private static final String[] STATUSES = {"Active", "Inactive"};
    private static final String[] CATEGORIES = {"Repeater", "New Joiner"};

    private final VolunteerDAO volunteerDAO = new VolunteerDAO();

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = Theme.createTable(tableModel);
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> statusFilter =
            new JComboBox<>(new String[]{"All Statuses", "Active", "Inactive"});
    private final JComboBox<String> categoryFilter =
            new JComboBox<>(new String[]{"All Categories", "Repeater", "New Joiner"});
    private final JLabel summaryLabel = new JLabel();
    private List<Volunteer> loaded = new ArrayList<>();
    private final TablePaginator<Volunteer> paginator =
            new TablePaginator<>(tableModel, v -> new Object[]{
                    v.getId(), v.getFullName(), v.getEmail(),
                    v.getPhone(), v.getStatus(), v.getCategory()});

    VolunteersPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(Theme.CONTENT_BG);

        Theme.setHeaderTooltips(table, COLUMN_TOOLTIPS);
        Theme.setColumnWeights(table, 0.6, 1.7, 1.9, 1.1, 0.8, 0.9);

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
        JLabel title = Theme.titleLabel("Volunteers");

        JPanel searchBar = new JPanel(new WrapLayout(FlowLayout.RIGHT, 6, 4));
        searchBar.setOpaque(false);
        JButton searchBtn = new JButton("Search");
        JButton showAllBtn = new JButton("Show All");
        searchBtn.setToolTipText("Find volunteers matching the text");
        showAllBtn.setToolTipText("Clear the search and filters and list every volunteer");
        searchField.setToolTipText("Search by volunteer ID or name");
        statusFilter.setToolTipText("Show only volunteers with this status");
        categoryFilter.setToolTipText("Show only volunteers in this category");
        Theme.styleSecondary(searchBtn);
        Theme.styleSecondary(showAllBtn);
        searchBtn.addActionListener(e -> doSearch());
        showAllBtn.addActionListener(e -> {
            searchField.setText("");
            statusFilter.setSelectedIndex(0);
            categoryFilter.setSelectedIndex(0);
            loadAll();
        });
        searchField.addActionListener(e -> doSearch());
        statusFilter.addActionListener(e -> applyView());
        categoryFilter.addActionListener(e -> applyView());
        searchBar.add(new JLabel("Status:"));
        searchBar.add(statusFilter);
        searchBar.add(new JLabel("Category:"));
        searchBar.add(categoryFilter);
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
        add.setToolTipText("Add a new volunteer");
        update.setToolTipText("Edit the selected volunteer");
        delete.setToolTipText("Delete the selected volunteer(s)");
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
        Async.run(this, volunteerDAO::getAll, this::populate);
    }

    private void doSearch() {
        final String keyword = searchField.getText().trim();
        Async.run(this, () -> volunteerDAO.search(keyword), result -> {
            populate(result);
            if (result.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "No volunteers matched: " + keyword,
                        "No Results", JOptionPane.INFORMATION_MESSAGE);
            }
        });
    }

    private void populate(List<Volunteer> volunteers) {
        loaded = volunteers;
        applyView();
    }

    private void applyView() {
        final String status = (String) statusFilter.getSelectedItem();
        final String category = (String) categoryFilter.getSelectedItem();
        final boolean filterStatus = statusFilter.getSelectedIndex() > 0;
        final boolean filterCategory = categoryFilter.getSelectedIndex() > 0;

        List<Volunteer> view = new ArrayList<>();
        int active = 0;
        int inactive = 0;
        for (Volunteer v : loaded) {
            if (filterStatus && !status.equalsIgnoreCase(v.getStatus())) {
                continue;
            }
            if (filterCategory && !category.equalsIgnoreCase(v.getCategory())) {
                continue;
            }
            view.add(v);
            if ("Active".equalsIgnoreCase(v.getStatus())) {
                active++;
            } else if ("Inactive".equalsIgnoreCase(v.getStatus())) {
                inactive++;
            }
        }
        paginator.setData(view);
        updateSummary(view.size(), active, inactive);
    }

    private void updateSummary(int total, int active, int inactive) {
        summaryLabel.setText(String.format(
                "Total: %d     Active: %d     Inactive: %d",
                total, active, inactive));
    }

    private Volunteer selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select a volunteer first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return paginator.itemAt(table.convertRowIndexToModel(row));
    }

    private void editSelected() {
        Volunteer v = selected();
        if (v != null) {
            showForm(v);
        }
    }

    private void deleteSelected() {
        int[] selectedRows = table.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select one or more volunteers first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final List<Volunteer> toDelete = new ArrayList<>();
        for (int row : selectedRows) {
            toDelete.add(paginator.itemAt(table.convertRowIndexToModel(row)));
        }

        String prompt = toDelete.size() == 1
                ? "Delete volunteer " + toDelete.get(0).getId()
                        + " - " + toDelete.get(0).getFullName() + "?"
                : "Delete " + toDelete.size() + " selected volunteers?";
        int choice = JOptionPane.showConfirmDialog(this, prompt,
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            for (Volunteer v : toDelete) {
                volunteerDAO.delete(v.getId());
            }
            return null;
        }, ignored -> loadAll());
    }

    private void showForm(Volunteer existing) {
        boolean editing = existing != null;

        JTextField idField = new JTextField(existing == null ? "" : existing.getId());
        idField.setEditable(!editing);
        JTextField nameField = new JTextField(existing == null ? "" : existing.getFullName());
        JTextField emailField = new JTextField(existing == null ? "" : existing.getEmail());
        JTextField phoneField = new JTextField(existing == null ? "" : existing.getPhone());
        JComboBox<String> statusBox = new JComboBox<>(STATUSES);
        JComboBox<String> categoryBox = new JComboBox<>(CATEGORIES);
        idField.setToolTipText("A unique ID for this volunteer (cannot be changed later)");
        nameField.setToolTipText("The volunteer's full name");
        emailField.setToolTipText("The volunteer's email address");
        phoneField.setToolTipText("The volunteer's contact phone number");
        statusBox.setToolTipText("Whether the volunteer is currently active");
        categoryBox.setToolTipText("Repeater (returning) or New Joiner");
        if (editing) {
            statusBox.setSelectedItem(existing.getStatus());
            categoryBox.setSelectedItem(existing.getCategory());
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Volunteer ID:"));
        form.add(idField);
        form.add(new JLabel("Full Name:"));
        form.add(nameField);
        form.add(new JLabel("Email:"));
        form.add(emailField);
        form.add(new JLabel("Phone:"));
        form.add(phoneField);
        form.add(new JLabel("Status:"));
        form.add(statusBox);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);

        int result = JOptionPane.showConfirmDialog(this, form,
                editing ? "Update Volunteer" : "Add Volunteer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            ValidationUtil.validateVolunteerId(idField.getText());
            ValidationUtil.validateFullName(nameField.getText());
            ValidationUtil.validateEmail(emailField.getText());
            ValidationUtil.validatePhone(phoneField.getText());
        } catch (ValidationException ex) {
            Async.showError(this, ex);
            return;
        }

        final Volunteer v = new Volunteer(
                idField.getText().trim(),
                nameField.getText().trim(),
                emailField.getText().trim(),
                phoneField.getText().trim(),
                (String) statusBox.getSelectedItem(),
                (String) categoryBox.getSelectedItem());

        int confirm = JOptionPane.showConfirmDialog(this,
                (editing ? "Update volunteer " : "Add volunteer ")
                        + v.getId() + " - " + v.getFullName() + "?",
                editing ? "Confirm Update" : "Confirm Add",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        Async.run(this, () -> {
            if (editing) {
                volunteerDAO.update(v);
            } else {
                volunteerDAO.insert(v);
            }
            return null;
        }, ignored -> loadAll());
    }
}
