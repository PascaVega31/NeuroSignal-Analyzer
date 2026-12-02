package neurosignal.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

final class UiUtil {
    static final Color ACCENT = new Color(0x1F6FB2), DARK = new Color(0x15202B);
    private UiUtil() {}

    static JScrollPane table(String[] cols, List<String[]> rows) {
        DefaultTableModel m = new DefaultTableModel(cols, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        for (String[] r : rows) m.addRow(r);
        JTable t = new JTable(m); t.setRowHeight(22); t.setFillsViewportHeight(true); t.getTableHeader().setReorderingAllowed(false);
        return new JScrollPane(t);
    }
    static JTextArea text() {
        JTextArea a = new JTextArea(); a.setEditable(false); a.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12)); a.setLineWrap(true); a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(6, 8, 6, 8)); return a;
    }
    static JLabel header(String s) { JLabel l = new JLabel(s); l.setFont(l.getFont().deriveFont(Font.BOLD, 18f)); l.setBorder(new EmptyBorder(0, 0, 8, 0)); return l; }
    static JPanel page(String title) {
        JPanel p = new JPanel(new BorderLayout(8, 8)); p.setBorder(new EmptyBorder(14, 16, 14, 16));
        p.add(header(title), BorderLayout.NORTH); return p;
    }
    static JPanel row(Component... cs) { JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); for (Component c : cs) p.add(c); return p; }
    static JButton button(String t, Runnable r) { JButton b = new JButton(t); b.addActionListener(e -> r.run()); return b; }
}
