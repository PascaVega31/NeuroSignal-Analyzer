package neurosignal.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Ventana principal: navegación lateral + área de trabajo central (CardLayout). */
public class MainWindow extends JFrame {
    public static final String[] SECTIONS = {"Dashboard", "Registros", "EEG Viewer", "Procesamiento", "Métodos numéricos", "Comparación", "Clasificación", "Rendimiento", "Informes"};

    public MainWindow() {
        super("NeuroSignal Analyzer — EEG Numerical Processing & Analysis Platform");
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1320, 840); setLocationRelativeTo(null);
        AppContext ctx = new AppContext(); ctx.parent = this;
        setContentPane(createContent(ctx));
    }

    /** Separado de la ventana para poder construirlo (y probarlo) sin entorno gráfico. */
    public static JPanel createContent(AppContext ctx) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        CardLayout cards = new CardLayout(); JPanel center = new JPanel(cards);
        JComponent[] panels = {new DashboardPanel(ctx), new RecordPanel(ctx), new PlaybackPanel(ctx), new ProcessingPanel(ctx), new NumericalMethodsPanel(ctx), new ComparisonPanel(ctx), new ClassificationPanel(ctx), new PerformancePanel(ctx), new ReportPanel(ctx)};
        for (int i = 0; i < panels.length; i++) center.add(panels[i], SECTIONS[i]);

        JList<String> nav = new JList<>(SECTIONS); nav.setSelectedIndex(1); nav.setFixedCellHeight(38); nav.setBackground(UiUtil.DARK); nav.setForeground(Color.WHITE);
        nav.setSelectionBackground(UiUtil.ACCENT); nav.setSelectionForeground(Color.WHITE); nav.setFont(nav.getFont().deriveFont(14f)); nav.setBorder(new EmptyBorder(6, 10, 6, 10));
        nav.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) { cards.show(center, nav.getSelectedValue()); ctx.fire(); } });
        JLabel brand = new JLabel("<html><b style='font-size:15px'>NeuroSignal</b><br>Analyzer · EEG</html>"); brand.setForeground(Color.WHITE); brand.setBorder(new EmptyBorder(14, 14, 14, 10));
        JPanel side = new JPanel(new BorderLayout()); side.setBackground(UiUtil.DARK); side.add(brand, BorderLayout.NORTH); side.add(nav, BorderLayout.CENTER); side.setPreferredSize(new Dimension(190, 0));

        JPanel bottom = new JPanel(new BorderLayout(8, 0)); bottom.setBorder(new EmptyBorder(3, 8, 3, 8)); bottom.add(ctx.status, BorderLayout.CENTER); bottom.add(ctx.progress, BorderLayout.EAST);
        JPanel root = new JPanel(new BorderLayout()); root.add(side, BorderLayout.WEST); root.add(center, BorderLayout.CENTER); root.add(bottom, BorderLayout.SOUTH);
        cards.show(center, SECTIONS[1]);
        return root;
    }
}
