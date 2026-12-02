package neurosignal.ui;

import neurosignal.analysis.SleepPatternAnalyzer.SleepStats;
import neurosignal.application.RecordAnalysis;
import neurosignal.artifacts.ArtifactReport;
import neurosignal.visualization.*;

import javax.swing.*;
import java.awt.*;
import java.util.Locale;

public class DashboardPanel extends JPanel {
    private final AppContext ctx; private final JTextArea info = UiUtil.text(); private final HypnogramViewer hyp = new HypnogramViewer(); private final ComparisonViewer stages = new ComparisonViewer();

    public DashboardPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Dashboard");
        JPanel charts = new JPanel(new GridLayout(2, 1, 8, 8)); charts.add(hyp); charts.add(stages);
        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(info), charts); sp.setResizeWeight(0.38);
        p.add(sp, BorderLayout.CENTER); add(p); ctx.addListener(this::refresh); refresh();
    }

    private void refresh() {
        RecordAnalysis ra = ctx.analysis();
        if (ra == null) {
            info.setText("NeuroSignal Analyzer\nEEG Numerical Processing & Analysis Platform\n\nNo hay análisis disponible.\n\n1. Vaya a «Registros» para abrir un EDF/EDF+ de Sleep-EDF o generar datos sintéticos.\n2. Pulse «Analizar» (o use «Procesamiento»).\n3. Explore «Métodos numéricos», «Comparación», «Clasificación», «Rendimiento» e «Informes».");
            hyp.setData(null, null, 30); stages.setData("", "", new String[0], new String[0], new double[0][0], false); return;
        }
        SleepStats st = ra.sleepStats; StringBuilder sb = new StringBuilder();
        sb.append("Registro: ").append(ra.record.getId()).append("\nOrigen: ").append(ra.record.getSource()).append("\n");
        sb.append(String.format(Locale.ROOT, "Duración: %.1f min | Épocas: %d | Canales: %s%n", ra.record.durationSec() / 60, ra.numEpochs(), ra.channelLabels));
        sb.append("\nCalidad de señal: ").append(ra.artifacts.summary()).append("\n");
        if (ra.hasLabels()) sb.append(String.format(Locale.ROOT, "%nEficiencia de sueño: %.1f %% | Tiempo total de sueño: %.1f min | Latencia de sueño: %s min | WASO: %.1f min | Transiciones: %d%n",
                st.efficiencyPct(), st.totalSleepMin(), Double.isNaN(st.sleepLatencyMin()) ? "n/d" : String.format(Locale.ROOT, "%.1f", st.sleepLatencyMin()), st.wasoMin(), st.transitions()));
        sb.append("\nValidación:\n"); for (String v : ra.validation) sb.append(" - ").append(v).append("\n");
        if (ctx.ctl.getClassification() != null) { sb.append("\nClasificación (validación cruzada):\n"); for (var o : ctx.ctl.getClassification()) sb.append(String.format(Locale.ROOT, " - %s: accuracy %.1f %%, F1 macro %.3f%n", o.name(), 100 * o.metrics().accuracy, o.metrics().macroF1)); }
        info.setText(sb.toString()); info.setCaretPosition(0);
        hyp.setData(ra.hasLabels() ? ra.labels : null, ra.predictedHMM, ra.config.epochSec);
        if (ra.hasLabels()) {
            var pct = st.stagePct(); String[] cats = new String[5]; double[] v = new double[5]; int i = 0;
            for (var e : pct.entrySet()) { cats[i] = e.getKey().label(); v[i++] = e.getValue(); }
            stages.setData("Distribución de etapas (% de épocas)", "%", cats, new String[]{"referencia"}, new double[][]{v}, false);
        } else stages.setData("", "", new String[0], new String[0], new double[0][0], false);
    }
}
