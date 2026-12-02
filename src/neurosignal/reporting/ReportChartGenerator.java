package neurosignal.reporting;

import neurosignal.application.*;
import neurosignal.classification.ClassificationEvaluator;
import neurosignal.model.EEGChannel;
import neurosignal.performance.*;
import neurosignal.visualization.*;

import java.awt.image.BufferedImage;
import java.util.*;

/** Genera las gráficas del informe (alta resolución, x2) con los mismos visores de la aplicación. */
public final class ReportChartGenerator {
    private static final double SCALE = 2.0;
    private ReportChartGenerator() {}

    public static BufferedImage eeg(AnalysisSession s) {
        EEGViewer v = new EEGViewer();
        v.setTitle("Época " + s.demoEpoch + " (" + (int) s.config.epochSec + " s), señal filtrada");
        List<EEGChannel> ch = new ArrayList<>(s.analysis.processed);
        v.setChannels(ch); v.setWindow(s.demoEpoch * s.config.epochSec, s.config.epochSec);
        return v.renderScaled(720, 240, SCALE);
    }
    public static BufferedImage spectra(AnalysisSession s) {
        SpectrumViewer v = new SpectrumViewer();
        v.setTitle("PSD de la época " + s.demoEpoch + " - " + s.demoChannel);
        v.setSpectra(List.of("Periodograma (Hann)", "Multitaper (NW=" + s.config.mtNW + ", K=" + s.config.mtK + ")"),
                List.of(s.methods.periodogram.freqs(), s.methods.multitaper.freqs()), List.of(s.methods.periodogram.psd(), s.methods.multitaper.psd()));
        return v.renderScaled(720, 300, SCALE);
    }
    public static BufferedImage imf(AnalysisSession s) {
        IMFViewer v = new IMFViewer(); v.setTitle("EMD: IMF y residuo (época " + s.demoEpoch + ")"); v.setResult(s.methods.emd, s.methods.fs);
        return v.renderScaled(720, 120 + 38 * (s.methods.emd.numImfs() + 2), SCALE);
    }
    public static BufferedImage ssa(AnalysisSession s) {
        SSAViewer v = new SSAViewer(); v.setTitle("SSA: espectro singular y componentes (L=" + s.config.ssaWindow + ")"); v.setResult(s.methods.ssa, s.methods.fs);
        return v.renderScaled(720, 340, SCALE);
    }
    public static BufferedImage hypnogram(RecordAnalysis ra, double epochSec) {
        HypnogramViewer v = new HypnogramViewer(); v.setTitle("Hipnograma: referencia vs. estimado (HMM) - " + ra.record.getId());
        v.setData(ra.labels, ra.predictedHMM, epochSec);
        return v.renderScaled(720, 200, SCALE);
    }
    public static BufferedImage confusion(ClassificationEvaluator.Outcome o) {
        ConfusionMatrixViewer v = new ConfusionMatrixViewer(); v.setMatrix("Matriz de confusión - " + o.name(), o.confusion());
        return v.renderScaled(420, 380, SCALE);
    }
    public static BufferedImage timeBars(PerformanceReport p) {
        ComparisonViewer v = new ComparisonViewer(); List<BenchmarkResult> b = p.getBenchmarks();
        String[] cats = b.stream().map(BenchmarkResult::name).toArray(String[]::new);
        double[] med = b.stream().mapToDouble(BenchmarkResult::medianMs).toArray();
        v.setData("Tiempo mediano por ejecución (ms, escala log)", "ms", cats, new String[]{"mediana"}, new double[][]{med}, true);
        return v.renderScaled(720, 280, SCALE);
    }
    public static BufferedImage memBars(PerformanceReport p) {
        ComparisonViewer v = new ComparisonViewer(); List<BenchmarkResult> b = p.getBenchmarks();
        String[] cats = b.stream().map(BenchmarkResult::name).toArray(String[]::new);
        double[] mem = b.stream().mapToDouble(x -> x.medianAllocBytes() / 1024.0).toArray();
        v.setData("Memoria asignada por ejecución (KB, escala log)", "KB", cats, new String[]{"mediana"}, new double[][]{mem}, true);
        return v.renderScaled(720, 280, SCALE);
    }
    public static BufferedImage scalability(PerformanceReport p) {
        LinePlotViewer v = new LinePlotViewer(); v.setTitle("Escalabilidad: tiempo vs. número de muestras (log-log)");
        List<LinePlotViewer.Series> ss = new ArrayList<>();
        for (ComplexityAnalyzer.Scaling sc : p.getScalings()) {
            double[] x = new double[sc.sizes().length]; for (int i = 0; i < x.length; i++) x[i] = sc.sizes()[i];
            ss.add(new LinePlotViewer.Series(String.format("%s (p=%.2f)", sc.name(), sc.exponent()), x, sc.timesMs(), null, true));
        }
        v.setSeries(ss); v.setLabels("Muestras N", "Tiempo (ms)"); v.setLog(true, true);
        return v.renderScaled(720, 300, SCALE);
    }
    public static BufferedImage stageTimes(PerformanceReport p) {
        ComparisonViewer v = new ComparisonViewer(); List<PerformanceMonitor.Entry> e = p.getStages();
        String[] cats = e.stream().map(x -> x.stage().length() > 22 ? x.stage().substring(0, 22) : x.stage()).toArray(String[]::new);
        double[] t = e.stream().mapToDouble(PerformanceMonitor.Entry::ms).toArray();
        v.setData("Tiempo por etapa del pipeline (ms)", "ms", cats, new String[]{"tiempo"}, new double[][]{t}, false);
        return v.renderScaled(720, 260, SCALE);
    }
}
