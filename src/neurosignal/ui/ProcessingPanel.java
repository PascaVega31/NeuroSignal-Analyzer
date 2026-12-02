package neurosignal.ui;

import neurosignal.application.*;
import neurosignal.artifacts.ArtifactReport;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

public class ProcessingPanel extends JPanel {
    private final AppContext ctx; private final List<Runnable> appliers = new ArrayList<>(); private final JPanel form = new JPanel(new GridLayout(0, 4, 8, 6));
    private final JTextArea summary = UiUtil.text(); private final JPanel tableHolder = new JPanel(new BorderLayout());

    public ProcessingPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Procesamiento");
        AnalysisConfiguration c = ctx.ctl.getConfig();
        num("Pasa-altos (Hz)", c.highPassHz, 0, 5, 0.1, v -> c.highPassHz = v); num("Pasa-bajos (Hz)", c.lowPassHz, 5, 49, 1, v -> c.lowPassHz = v);
        num("Notch (Hz, 0=off)", c.notchHz, 0, 60, 10, v -> c.notchHz = v); num("Época (s)", c.epochSec, 10, 60, 10, v -> c.epochSec = v);
        num("EMD tolerancia SD", c.emdTolerance, 0.01, 1, 0.05, v -> c.emdTolerance = v); num("EMD máx. iteraciones", c.emdMaxIterations, 5, 500, 5, v -> c.emdMaxIterations = v.intValue());
        num("EMD máx. IMF", c.emdMaxImf, 2, 20, 1, v -> c.emdMaxImf = v.intValue()); num("SSA ventana L", c.ssaWindow, 10, 300, 10, v -> c.ssaWindow = v.intValue());
        num("SSA máx. componentes", c.ssaMaxComponents, 5, 300, 5, v -> c.ssaMaxComponents = v.intValue()); num("SSA energía señal", c.ssaEnergy, 0.5, 0.9999, 0.01, v -> c.ssaEnergy = v);
        num("Multitaper NW", c.mtNW, 2, 8, 0.5, v -> c.mtNW = v); num("Multitaper K (<=2NW-1)", c.mtK, 1, 15, 1, v -> c.mtK = v.intValue());
        num("Artefacto |x| máx (uV)", c.artMaxAbsUv, 50, 2000, 50, v -> c.artMaxAbsUv = v); num("Artefacto z varianza", c.artVarZ, 1, 10, 0.5, v -> c.artVarZ = v);
        num("Artefacto curtosis", c.artKurt, 1, 50, 1, v -> c.artKurt = v); num("Artefacto z MAD", c.artMadZ, 2, 12, 0.5, v -> c.artMadZ = v);
        JPanel top = new JPanel(new BorderLayout()); top.add(form, BorderLayout.CENTER);
        top.add(UiUtil.row(UiUtil.button("Aplicar y analizar registro actual", this::run), UiUtil.button("Guardar experimento", this::save), UiUtil.button("Valores por defecto", this::defaults)), BorderLayout.SOUTH);
        JSplitPane sp = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(summary), tableHolder); sp.setResizeWeight(0.35);
        p.add(top, BorderLayout.NORTH); p.add(sp, BorderLayout.CENTER); add(p); ctx.addListener(this::refresh);
    }

    private void num(String label, double v, double min, double max, double step, Consumer<Double> setter) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(v, min, max, step)); form.add(new JLabel(label)); form.add(s);
        appliers.add(() -> setter.accept(((Number) s.getValue()).doubleValue()));
    }
    private void apply() { for (Runnable r : appliers) r.run(); AnalysisConfiguration c = ctx.ctl.getConfig(); if (c.mtK > 2 * c.mtNW - 1) c.mtK = (int) (2 * c.mtNW - 1); }
    private void defaults() { ctx.ctl.setConfig(new AnalysisConfiguration()); JOptionPane.showMessageDialog(this, "Configuración restablecida; reabra la sección para ver los valores."); }
    private void run() {
        if (!ctx.hasRecords()) { JOptionPane.showMessageDialog(this, "No hay registros cargados."); return; }
        apply(); final int idx = ctx.current;
        ctx.background("Analizando…", pr -> ctx.ctl.analyze(idx, pr), r -> ctx.fire());
    }
    private void save() {
        if (!ctx.requireAnalysis()) return; apply();
        try { var p = ctx.ctl.saveExperiment("procesamiento", ctx.analysis()); JOptionPane.showMessageDialog(this, "Experimento guardado (parámetros y métricas):\n" + p + ".*"); } catch (Exception e) { ctx.error(e); }
    }
    private void refresh() {
        RecordAnalysis ra = ctx.analysis(); tableHolder.removeAll();
        if (ra == null) { summary.setText("Sin análisis. Ajuste los parámetros y pulse «Aplicar y analizar»."); tableHolder.revalidate(); tableHolder.repaint(); return; }
        summary.setText("Filtros: " + new neurosignal.preprocessing.SignalPreprocessor(ra.config.detrend, ra.config.highPassHz, ra.config.lowPassHz, ra.config.notchHz).describe() + "\n"
                + "Canales: " + ra.channelLabels + "\nArtefactos (" + ra.channelLabels.get(0) + "): " + ra.artifacts.summary()
                + "\n\nNingún segmento se elimina automáticamente; la tabla inferior lista las épocas marcadas para su revisión.");
        List<String[]> rows = new ArrayList<>(); ArtifactReport ar = ra.artifacts;
        for (int e = 0; e < ar.numEpochs(); e++) {
            if (ar.quality(e) == ArtifactReport.Quality.ACCEPTABLE) continue;
            StringBuilder d = new StringBuilder(); for (int k = 0; k < ar.detectorNames().size(); k++) if (ar.flagged(e, k)) d.append(ar.detectorNames().get(k)).append(' ');
            rows.add(new String[]{String.valueOf(e), String.format(Locale.ROOT, "%.1f", e * ra.config.epochSec / 60), ar.quality(e).text(), d.toString().trim(), ra.stages[e].label()});
        }
        tableHolder.add(UiUtil.table(new String[]{"Época", "Minuto", "Calidad", "Detectores", "Etapa (ref.)"}, rows)); tableHolder.revalidate(); tableHolder.repaint();
    }
}
