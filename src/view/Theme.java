package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;

/** Central colour palette, fonts, and styling helpers for the UI. */
public final class Theme {

    private Theme() {
    }

    static final Color SIDEBAR_BG = new Color(33, 47, 61);
    static final Color SIDEBAR_FG = Color.WHITE;
    static final Color SIDEBAR_MUTED = new Color(189, 195, 199);
    static final Color NAV_ACTIVE_BG = new Color(41, 128, 185);
    static final Color NAV_HOVER_BG = new Color(44, 62, 80);

    static final Color PRIMARY = new Color(41, 128, 185);
    static final Color SUCCESS = new Color(39, 174, 96);
    static final Color WARNING = new Color(211, 84, 0);
    static final Color DANGER = new Color(192, 57, 43);
    static final Color SECONDARY_BG = new Color(224, 228, 233);

    static final Color CONTENT_BG = new Color(245, 247, 250);
    static final Color TEXT_PRIMARY = new Color(33, 37, 41);
    static final Color TEXT_MUTED = new Color(108, 117, 125);
    static final Color ERROR = new Color(192, 57, 43);

    static final Color TABLE_GRID = new Color(222, 226, 230);
    static final Color TABLE_ROW_ALT = new Color(245, 247, 250);
    static final Color TABLE_HEADER_BG = new Color(236, 240, 243);
    static final Color TABLE_SELECTION_BG = new Color(210, 228, 242);

    private static Font base() {
        Font f = UIManager.getFont("Label.font");
        return f != null ? f : new Font("SansSerif", Font.PLAIN, 12);
    }

    static final float BASE_SIZE = 15f;

    static final Font BRAND = base().deriveFont(Font.BOLD, 26f * 1.6f);
    static final Font TITLE = base().deriveFont(Font.BOLD, 24f);
    static final Font CARD_VALUE = base().deriveFont(Font.BOLD, 40f);
    static final Font CARD_CAPTION = base().deriveFont(Font.PLAIN, 17f);
    static final Font BODY_BOLD = base().deriveFont(Font.BOLD, BASE_SIZE);
    static final Font NAV = base().deriveFont(Font.PLAIN, BASE_SIZE * 1.5f);
    static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 15);

    /** Installs the scaled base font as the Swing default. Call once at startup. */
    public static void applyGlobalDefaults() {
        FontUIResource ui = new FontUIResource(base().deriveFont(BASE_SIZE));
        String[] keys = {
            "Label.font", "Button.font", "ToggleButton.font", "RadioButton.font",
            "CheckBox.font", "TextField.font", "PasswordField.font", "FormattedTextField.font",
            "TextArea.font", "ComboBox.font", "List.font", "Table.font", "TableHeader.font",
            "TabbedPane.font", "Menu.font", "MenuItem.font", "Spinner.font", "TitledBorder.font",
            "ToolTip.font", "OptionPane.font", "OptionPane.messageFont", "OptionPane.buttonFont"
        };
        for (String key : keys) {
            UIManager.put(key, ui);
        }
    }

    static void stylePrimary(JButton b) {
        styleButton(b, PRIMARY);
    }

    static void styleSuccess(JButton b) {
        styleButton(b, SUCCESS);
    }

    static void styleDanger(JButton b) {
        styleButton(b, DANGER);
    }

    static void styleSecondary(JButton b) {
        b.setBackground(SECONDARY_BG);
        b.setForeground(TEXT_PRIMARY);
        finishButton(b, SECONDARY_BG);
    }

    private static void styleButton(JButton b, Color bg) {
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        finishButton(b, bg);
    }

    private static void finishButton(JButton b, Color bg) {
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        final Color hover = bg.darker();
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (b.isEnabled()) {
                    b.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.setBackground(bg);
            }
        });
    }

    static JTable createTable(TableModel model) {
        JTable table = new JTable(model) {
            private static final long serialVersionUID = 1L;

            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : TABLE_ROW_ALT);
                    c.setForeground(TEXT_PRIMARY);
                }
                return c;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(TEXT_MUTED);
                    g2.setFont(getFont().deriveFont(Font.ITALIC));
                    String msg = "No records to display";
                    FontMetrics fm = g2.getFontMetrics();
                    int x = Math.max((getWidth() - fm.stringWidth(msg)) / 2, 12);
                    int y = getHeight() / 2;
                    g2.drawString(msg, x, y);
                    g2.dispose();
                }
            }
        };
        styleTable(table);
        return table;
    }

    private static void styleTable(JTable table) {
        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setShowGrid(true);
        table.setGridColor(TABLE_GRID);
        table.setSelectionBackground(TABLE_SELECTION_BG);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        styleHeader(table.getTableHeader());
    }

    /** Assigns relative width weights to leading columns (ratios under AUTO_RESIZE_ALL_COLUMNS). */
    static void setColumnWeights(JTable table, double... weights) {
        javax.swing.table.TableColumnModel columns = table.getColumnModel();
        int count = Math.min(weights.length, columns.getColumnCount());
        for (int i = 0; i < count; i++) {
            columns.getColumn(i).setPreferredWidth((int) Math.round(weights[i] * 100));
        }
    }

    private static void styleHeader(JTableHeader header) {
        header.setReorderingAllowed(false);
        header.setBackground(TABLE_HEADER_BG);
        header.setForeground(TEXT_PRIMARY);
        header.setFont(header.getFont().deriveFont(Font.BOLD));
    }

    /** Gives each column header its own hover tooltip, indexed by model column. */
    static void setHeaderTooltips(JTable table, String[] tooltips) {
        JTableHeader header = new JTableHeader(table.getColumnModel()) {
            private static final long serialVersionUID = 1L;
            @Override
            public String getToolTipText(MouseEvent e) {
                int viewCol = columnAtPoint(e.getPoint());
                if (viewCol < 0) {
                    return null;
                }
                int modelCol = table.convertColumnIndexToModel(viewCol);
                return modelCol >= 0 && modelCol < tooltips.length ? tooltips[modelCol] : null;
            }
        };
        styleHeader(header);
        table.setTableHeader(header);
    }

    static JLabel titleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }
}
