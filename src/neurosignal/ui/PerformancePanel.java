package neurosignal.ui;

import neurosignal.application.RecordAnalysis;
import neurosignal.performance.*;
import neurosignal.visualization.*;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

public class PerformancePanel extends JPanel {
    private final AppContext ctx; private final JSpinner epoch = new JSpinner(new SpinnerNumberModel(0, 0, 0, 1));
    private final JPanel tableHolder = new JPanel(new BorderLayout()); private final LinePlotViewer scal = new LinePlotViewer(); private final ComparisonViewer times = new ComparisonViewer();
    private final JLabel env = new JLabel(" ");

    public PerformancePanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Rendimiento computacional");
        JPanel top = new JPanel(new BorderLayout()); top.add(UiUtil.row(new JLabel("Época base:"), epoch, UiUtil.button("Ejecutar benchmark (calentamiento + repeticiones + escalabilidad)", this::run)), BorderLayout.NORTH); top.add(env, BorderLayout.SOUTH);
        JPanel charts = new JPanel(new GridLayout(1, 2, 8, 8)); charts.add(times); charts.add(scal);
        JSplitPane sp = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableHolder, charts); sp.setResizeWeight(0.45);
        p.add(top, BorderLayout.NORTH); p.add(sp, BorderLayout.CENTER); add(p);
        ctx.addListener(() -> { RecordAnalysis ra = ctx.analysis(); if (ra != null) ((SpinnerNumberModel) epoch.getModel()).setMaximum(Math.max(0, ra.numEpochs() - 1)); if (ctx.ctl.getPerformance() != null) show(ctx.ctl.getPerformance()); });
    }

    private void run() {
        if (!ctx.requireAnalysis()) return; RecordAnalysis ra = ctx.analysis(); int e = (Integer) epoch.getValue();
        ctx.background("Ejecutando benchmarks…", pr -> ctx.ctl.runBenchmarks(ra, e, 0, pr), this::show);
    }

    private void show(PerformanceReport p) {
        env.setText("Entorno: " + p.getEnvironment());
        List<String[]> rows = new ArrayList<>();
        for (BenchmarkResult r : p.getBenchmarks()) rows.add(new String[]{r.name(), String.format(Locale.ROOT, "%.3f", r.medianMs()), String.format(Locale.ROOT, "%.3f", r.meanMs()), String.format(Locale.ROOT, "%.3f", r.stdMs()), String.format(Locale.ROOT, "%.3f", r.p95Ms()),
                String.format(Locale.ROOT, "%.0f", r.medianAllocBytes() / 1024.0), r.warmup() + "/" + r.runs(), r.qualityLabel().equals("—") ? "" : String.format(Locale.ROOT, "%.3e", r.qualityValue()) + " (" + r.qualityLabel() + ")"});
        for (PerformanceMonitor.Entry e : p.getStages()) rows.add(new String[]{"[pipeline] " + e.stage(), String.format(Locale.ROOT, "%.1f", e.ms()), "", "", "", String.format(Locale.ROOT, "%.0f", e.allocBytes() / 1024.0), "",
                String.format(Locale.ROOT, "%.1f épocas/s · %.3f ms/época", e.throughputEpochsPerSec(), e.latencyMsPerEpoch())});
        tableHolder.removeAll(); tableHolder.add(UiUtil.table(new String[]{"Método", "Mediana ms", "Media ms", "Desv. ms", "P95 ms", "Mem. KB", "Calent./Ejec.", "Calidad / throughput"}, rows)); tableHolder.revalidate(); tableHolder.repaint();
        times.setData("Tiempo mediano (ms, log)", "ms", p.getBenchmarks().stream().map(BenchmarkResult::name).toArray(String[]::new), new String[]{"mediana"}, new double[][]{p.getBenchmarks().stream().mapToDouble(BenchmarkResult::medianMs).toArray()}, true);
        List<LinePlotViewer.Series> ss = new ArrayList<>();
        for (ComplexityAnalyzer.Scaling sc : p.getScalings()) { double[] x = new double[sc.sizes().length]; for (int i = 0; i < x.length; i++) x[i] = sc.sizes()[i]; ss.add(new LinePlotViewer.Series(String.format(Locale.ROOT, "%s (p=%.2f)", sc.name(), sc.exponent()), x, sc.timesMs(), null, true)); }
        scal.setTitle("Escalabilidad (log-log)"); scal.setSeries(ss); scal.setLabels("Muestras N", "Tiempo (ms)"); scal.setLog(true, true);
    }
}
