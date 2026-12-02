package neurosignal.ui;

import neurosignal.application.RecordAnalysis;
import neurosignal.numerical.comparison.ComparisonResult;
import neurosignal.visualization.ComparisonViewer;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class ComparisonPanel extends JPanel {
    private final AppContext ctx; private final JSpinner epoch = new JSpinner(new SpinnerNumberModel(0, 0, 0, 1)); private final JTabbedPane tabs = new JTabbedPane();

    public ComparisonPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Comparación de métodos");
        p.add(UiUtil.row(new JLabel("Época base:"), epoch, UiUtil.button("Ejecutar los 3 experimentos (EMD vs SSA · Periodograma vs Multitaper · Simpson vs Trapecio)", this::run)), BorderLayout.NORTH);
        p.add(tabs, BorderLayout.CENTER); add(p);
        ctx.addListener(() -> { RecordAnalysis ra = ctx.analysis(); if (ra != null) ((SpinnerNumberModel) epoch.getModel()).setMaximum(Math.max(0, ra.numEpochs() - 1)); });
    }

    private void run() {
        if (!ctx.requireAnalysis()) return; RecordAnalysis ra = ctx.analysis(); int e = (Integer) epoch.getValue();
        ctx.background("Comparando métodos sobre los mismos datos…", pr -> ctx.ctl.runComparisons(ra, e, 0), this::show);
    }

    private void show(List<ComparisonResult> res) {
        tabs.removeAll();
        for (int i = 0; i < res.size(); i++) {
            ComparisonResult c = res.get(i);
            JPanel pn = new JPanel(new BorderLayout(6, 6));
            JTextArea notes = UiUtil.text(); notes.setRows(3); notes.setText(String.join("\n", c.getNotes()));
            JSplitPane sp = new JSplitPane(JSplitPane.VERTICAL_SPLIT, UiUtil.table(c.getColumns().toArray(new String[0]), c.getRows()), chart(i, c)); sp.setResizeWeight(0.5);
            pn.add(sp, BorderLayout.CENTER); pn.add(new JScrollPane(notes), BorderLayout.SOUTH);
            tabs.addTab(c.getTitle(), pn);
        }
    }

    private Component chart(int i, ComparisonResult c) {
        ComparisonViewer v = new ComparisonViewer();
        if (i == 0) v.setData("EMD vs. SSA: tiempo (ms) y memoria (KB)", "valor", new String[]{"Tiempo (ms)", "Memoria (KB)"}, new String[]{"EMD", "SSA"}, new double[][]{{c.value("emd_time_ms"), c.value("emd_mem_kb")}, {c.value("ssa_time_ms"), c.value("ssa_mem_kb")}}, true);
        else if (i == 1) v.setData("Rugosidad y variabilidad (menor = más estable)", "valor", new String[]{"Rugosidad", "CV"}, new String[]{"Period. rect.", "Period. Hann", "Multitaper"}, new double[][]{{c.value("rough_per"), c.value("cv_per")}, {c.value("rough_hann"), c.value("cv_hann")}, {c.value("rough_mt"), c.value("cv_mt")}}, false);
        else v.setData("Error de integración (escala log)", "error", new String[]{"vs. analítico", "bandas (rel.)"}, new String[]{"Simpson", "Trapecio"}, new double[][]{{c.value("analytic_err_simpson"), c.value("band_relerr_simpson")}, {c.value("analytic_err_trap"), c.value("band_relerr_trap")}}, true);
        return v;
    }
}
