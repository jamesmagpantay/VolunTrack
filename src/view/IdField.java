package view;

import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Factory for ID fields following the fixed {@code PREFIX-###} convention (e.g.
 * {@code ASN-001}). The prefix is pre-filled and locked; the user types only digits.
 */
public final class IdField {

    private IdField() {
    }

    /** Creates a field pre-filled with {@code prefix}; only digits may follow it. */
    public static JTextField create(String prefix, int columns) {
        JTextField field = new JTextField(prefix, columns);
        ((AbstractDocument) field.getDocument())
                .setDocumentFilter(new PrefixFilter(prefix));
        field.setCaretPosition(prefix.length());
        return field;
    }

    /** Clears the typed digits while keeping the locked prefix. */
    public static void reset(JTextField field, String prefix) {
        try {
            AbstractDocument doc = (AbstractDocument) field.getDocument();
            if (doc.getLength() > prefix.length()) {
                doc.remove(prefix.length(), doc.getLength() - prefix.length());
            }
        } catch (BadLocationException ignored) {
            // The field can only get shorter; nothing actionable on failure.
        }
        field.setCaretPosition(field.getDocument().getLength());
    }

    private static final class PrefixFilter extends DocumentFilter {
        private final String prefix;

        PrefixFilter(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text,
                AttributeSet attr) throws BadLocationException {
            replace(fb, offset, 0, text, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length,
                String text, AttributeSet attr) throws BadLocationException {
            if (offset < prefix.length()) {
                return;
            }
            String digits = text == null ? "" : text.replaceAll("\\D", "");
            super.replace(fb, offset, length, digits, attr);
        }

        @Override
        public void remove(FilterBypass fb, int offset, int length)
                throws BadLocationException {
            if (offset < prefix.length()) {
                length -= prefix.length() - offset;
                offset = prefix.length();
                if (length <= 0) {
                    return;
                }
            }
            super.remove(fb, offset, length);
        }
    }
}
