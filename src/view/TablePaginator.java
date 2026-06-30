package view;

import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;

/**
 * Reusable paging helper that renders one fixed-size page of a result list into a
 * {@link DefaultTableModel}. Resolve clicked rows back to data via {@link #itemAt(int)}.
 *
 * @param <T> the row data type (e.g. {@code Volunteer}, {@code Shift})
 */
final class TablePaginator<T> {

    interface RowMapper<T> {
        Object[] toRow(T item);
    }

    /** Selectable page sizes; {@code Integer.MAX_VALUE} means "show all". */
    private static final Integer[] PAGE_SIZES = {10, 25, 50, 100, Integer.MAX_VALUE};
    private static final int DEFAULT_PAGE_SIZE = 25;

    private final DefaultTableModel model;
    private final RowMapper<T> mapper;
    private final List<T> all = new ArrayList<>();

    private final JComboBox<Integer> sizeBox = new JComboBox<>(PAGE_SIZES);
    private final JButton prevBtn = new JButton("◀ Prev");
    private final JButton nextBtn = new JButton("Next ▶");
    private final JLabel rangeLabel = new JLabel();
    private final JPanel controls = new JPanel(new WrapLayout(FlowLayout.RIGHT, 6, 0));

    private int pageSize = DEFAULT_PAGE_SIZE;
    private int currentPage = 0; // zero-based

    TablePaginator(DefaultTableModel model, RowMapper<T> mapper) {
        this.model = model;
        this.mapper = mapper;

        sizeBox.setEditable(true);
        sizeBox.setSelectedItem(DEFAULT_PAGE_SIZE);
        sizeBox.setToolTipText("How many rows to show per page (type a number or pick a preset)");
        sizeBox.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                return super.getListCellRendererComponent(
                        list, display(value), index, isSelected, cellHasFocus);
            }
        });
        // Mirror the renderer so the "All" sentinel shows as "All" in the editor field.
        sizeBox.setEditor(new javax.swing.plaf.basic.BasicComboBoxEditor() {
            @Override
            public void setItem(Object value) {
                super.setItem(display(value));
            }
        });
        sizeBox.addActionListener(e -> {
            int parsed = parseSize(sizeBox.getSelectedItem());
            if (parsed < 1) {
                return;
            }
            pageSize = parsed;
            currentPage = 0;
            render();
        });
        prevBtn.setToolTipText("Previous page");
        nextBtn.setToolTipText("Next page");
        prevBtn.addActionListener(e -> {
            if (currentPage > 0) {
                currentPage--;
                render();
            }
        });
        nextBtn.addActionListener(e -> {
            if (currentPage < lastPage()) {
                currentPage++;
                render();
            }
        });

        controls.add(new JLabel("Rows per page:"));
        controls.add(sizeBox);
        controls.add(prevBtn);
        controls.add(rangeLabel);
        controls.add(nextBtn);
    }

    JPanel getControls() {
        return controls;
    }

    /** Replaces the full data set, jumps back to the first page, and renders. */
    void setData(List<T> items) {
        all.clear();
        all.addAll(items);
        currentPage = 0;
        render();
    }

    /** The data object shown at the given row of the current page. */
    T itemAt(int visibleModelRow) {
        return all.get(currentPage * pageSize + visibleModelRow);
    }

    private static Object display(Object value) {
        return Integer.valueOf(Integer.MAX_VALUE).equals(value) ? "All" : value;
    }

    /** Parses a page-size preset or typed value; returns -1 when invalid. */
    private static int parseSize(Object raw) {
        if (raw instanceof Integer) {
            return (Integer) raw;
        }
        String text = String.valueOf(raw).trim();
        if (text.equalsIgnoreCase("all")) {
            return Integer.MAX_VALUE;
        }
        try {
            int value = Integer.parseInt(text.replace(",", ""));
            return value > 0 ? value : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private int lastPage() {
        if (all.isEmpty()) {
            return 0;
        }
        return (all.size() - 1) / pageSize;
    }

    private void render() {
        if (currentPage > lastPage()) {
            currentPage = lastPage();
        }
        int from = currentPage * pageSize;
        int to = Math.min(from + pageSize, all.size());

        model.setRowCount(0);
        for (int i = from; i < to; i++) {
            model.addRow(mapper.toRow(all.get(i)));
        }

        if (all.isEmpty()) {
            rangeLabel.setText("  No records  ");
        } else {
            rangeLabel.setText(String.format("  %d–%d of %d (page %d/%d)  ",
                    from + 1, to, all.size(), currentPage + 1, lastPage() + 1));
        }
        prevBtn.setEnabled(currentPage > 0);
        nextBtn.setEnabled(currentPage < lastPage());
    }
}
