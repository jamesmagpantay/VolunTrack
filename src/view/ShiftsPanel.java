package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import dao.ShiftDAO;
import exception.ValidationException;
import model.Shift;
import util.ValidationUtil;

/** Shifts view: table of shifts with Add / Update / Delete actions. */
class ShiftsPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {"Shift ID", "Event Date", "Start Time", "End Time"};
    private static final String[] COLUMN_TOOLTIPS = {
            "Unique shift ID", "Date of the event", "When the shift starts",
            "When the shift ends"};

    private final ShiftDAO shiftDAO = new ShiftDAO();

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = Theme.createTable(tableModel);
    private final JTextField searchField = new JTextField(18);
    private List<Shift> allShifts = new ArrayList<>();
    private final TablePaginator<Shift> paginator =
            new TablePaginator<>(tableModel, s -> new Object[]{
                    s.getShiftId(),
                    formatDate(s.getDate()),
                    formatTime(s.getStartTime()),
                    formatTime(s.getEndTime())});

    ShiftsPanel() {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(Theme.CONTENT_BG);

        Theme.setHeaderTooltips(table, COLUMN_TOOLTIPS);
        Theme.setColumnWeights(table, 1.0, 1.3, 1.0, 1.0);

        add(buildTop(), BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(paginator.getControls(), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        JButton add = new JButton("Add");
        JButton update = new JButton("Update");
        JButton delete = new JButton("Delete");
        add.setToolTipText("Add a new shift");
        update.setToolTipText("Edit the selected shift");
        delete.setToolTipText("Delete the selected shift(s)");
        Theme.styleSuccess(add);
        Theme.stylePrimary(update);
        Theme.styleDanger(delete);
        add.addActionListener(e -> showForm(null));
        update.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());
        buttons.add(add);
        buttons.add(update);
        buttons.add(delete);
        add(buttons, BorderLayout.SOUTH);
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = Theme.titleLabel("Shifts");

        JPanel searchBar = new JPanel(new WrapLayout(FlowLayout.RIGHT, 6, 4));
        searchBar.setOpaque(false);
        JButton searchBtn = new JButton("Search");
        JButton showAllBtn = new JButton("Show All");
        searchBtn.setToolTipText("Filter shifts matching the text");
        showAllBtn.setToolTipText("Clear the search and list every shift");
        searchField.setToolTipText("Search by shift ID or date");
        Theme.styleSecondary(searchBtn);
        Theme.styleSecondary(showAllBtn);
        searchBtn.addActionListener(e -> applyFilter());
        showAllBtn.addActionListener(e -> { searchField.setText(""); applyFilter(); });
        searchField.addActionListener(e -> applyFilter());
        searchBar.add(new JLabel("Search (ID or date):"));
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(showAllBtn);

        top.add(title, BorderLayout.WEST);
        top.add(searchBar, BorderLayout.CENTER);
        return top;
    }

    @Override
    public void onDisplay() {
        loadAll();
    }

    private void loadAll() {
        Async.run(this, shiftDAO::getAll, this::populate);
    }

    private void populate(List<Shift> shifts) {
        allShifts = shifts;
        applyFilter();
    }

    private void applyFilter() {
        String keyword = searchField.getText().trim().toLowerCase(Locale.ENGLISH);
        if (keyword.isEmpty()) {
            paginator.setData(allShifts);
            return;
        }
        List<Shift> matches = new ArrayList<>();
        for (Shift s : allShifts) {
            String id = s.getShiftId() == null ? "" : s.getShiftId().toLowerCase(Locale.ENGLISH);
            String date = s.getDate() == null ? "" : s.getDate().toLowerCase(Locale.ENGLISH);
            if (id.contains(keyword) || date.contains(keyword)) {
                matches.add(s);
            }
        }
        paginator.setData(matches);
    }

    private static final DateTimeFormatter DATE_OUT =
            DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_OUT =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    /** Renders an ISO event date as e.g. "April 9"; non-ISO values pass through unchanged. */
    private String formatDate(String value) {
        if (value == null) {
            return "";
        }
        try {
            return LocalDate.parse(value.trim()).format(DATE_OUT);
        } catch (Exception ex) {
            return value;
        }
    }

    /** Renders an ISO time as e.g. "07:30 PM"; non-ISO values pass through unchanged. */
    private String formatTime(String value) {
        if (value == null) {
            return "";
        }
        try {
            return LocalTime.parse(value.trim()).format(TIME_OUT);
        } catch (Exception ex) {
            return value;
        }
    }

    private Shift selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select a shift first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return paginator.itemAt(table.convertRowIndexToModel(row));
    }

    private void editSelected() {
        Shift s = selected();
        if (s != null) {
            showForm(s);
        }
    }

    private void deleteSelected() {
        int[] selectedRows = table.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this,
                    "Please select one or more shifts first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        final List<Shift> toDelete = new ArrayList<>();
        for (int row : selectedRows) {
            toDelete.add(paginator.itemAt(table.convertRowIndexToModel(row)));
        }

        String prompt = toDelete.size() == 1
                ? "Delete shift " + toDelete.get(0).getShiftId() + "?"
                : "Delete " + toDelete.size() + " selected shifts?";
        int choice = JOptionPane.showConfirmDialog(this, prompt,
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            for (Shift s : toDelete) {
                shiftDAO.delete(s.getShiftId());
            }
            return null;
        }, ignored -> loadAll());
    }

    private void showForm(Shift existing) {
        boolean editing = existing != null;

        JTextField idField = editing
                ? new JTextField(existing.getShiftId())
                : IdField.create("SHF-", 10);
        idField.setEditable(!editing);
        JTextField dateField = new JTextField(existing == null ? "" : existing.getDate());
        JTextField startField = new JTextField(existing == null ? "" : existing.getStartTime());
        JTextField endField = new JTextField(existing == null ? "" : existing.getEndTime());
        idField.setToolTipText("A unique ID for this shift (cannot be changed later)");
        dateField.setToolTipText("Date in Month Day format, e.g. April 9");
        startField.setToolTipText("Time in 24-hour HH:MM format, e.g. 09:30");
        endField.setToolTipText("Time in 24-hour HH:MM format, e.g. 17:00");

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Shift ID:"));
        form.add(idField);
        form.add(new JLabel("Event Date (Month Day):"));
        form.add(dateField);
        form.add(new JLabel("Start Time (HH:MM):"));
        form.add(startField);
        form.add(new JLabel("End Time (HH:MM):"));
        form.add(endField);

        int result = JOptionPane.showConfirmDialog(this, form,
                editing ? "Update Shift" : "Add Shift",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        final String id;
        final String date;
        final String start;
        final String end;
        try {
            ValidationUtil.validateShiftId(idField.getText());
            id = idField.getText().trim();
            date = ValidationUtil.validateEventDate(dateField.getText());
            start = ValidationUtil.validateShiftTime(startField.getText(), "Start time");
            end = ValidationUtil.validateShiftTime(endField.getText(), "End time");
        } catch (ValidationException ex) {
            Async.showError(this, ex);
            return;
        }

        final Shift s = new Shift(id, date, start, end);

        int confirm = JOptionPane.showConfirmDialog(this,
                (editing ? "Update shift " : "Add shift ") + s.getShiftId() + "?",
                editing ? "Confirm Update" : "Confirm Add",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        Async.run(this, () -> {
            if (editing) {
                shiftDAO.update(s);
            } else {
                shiftDAO.insert(s);
            }
            return null;
        }, ignored -> loadAll());
    }
}
