package neurosignal.application;

import neurosignal.artifacts.ArtifactReport;
import neurosignal.model.*;
import neurosignal.reporting.*;
import neurosignal.testing.T;

import java.nio.file.*;
import java.util.*;

public class IntegrationTest {
    static EEGAnalysisController controller(int subjects, int epochs) {
        EEGAnalysisController c = new EEGAnalysisController(); c.getConfig().benchWarmup = 2; c.getConfig().benchRuns = 3; c.getConfig().cvFolds = 3; c.getConfig().demoEpoch = 20;
        c.generateSynthetic(subjects, epochs, 5); c.analyzeAll((p, m) -> { }); return c;
    }
    public static void testPipelineFeaturesAndLabels() {
        EEGAnalysisController c = controller(1, 60); RecordAnalysis ra = c.getAnalyses().get(0);
        T.eq(60, ra.numEpochs(), "épocas"); T.eq(20, ra.features[0].length, "10 características x 2 canales"); T.isTrue(ra.hasLabels(), "etiquetas desde el hipnograma");
        for (double[] f : ra.features) for (double v : f) T.isTrue(!Double.isNaN(v) && !Double.isInfinite(v), "características finitas");
        for (double[][] e : ra.relBandPower) { double s = 0; for (double v : e[0]) s += v; T.less(s, 1.05, "potencias relativas <= 1 (bandas disjuntas dentro de 0.5-30 Hz)"); }
        T.greater(ra.sleepStats.totalSleepMin(), 0, "estadísticos de sueño");
    }
    public static void testOriginalSignalsNeverModified() {
        EEGAnalysisController c = new EEGAnalysisController(); c.generateSynthetic(1, 40, 9); double[] before = c.getRecords().get(0).getChannels().get(0).samples().clone();
        c.analyzeAll((p, m) -> { }); T.isTrue(Arrays.equals(before, c.getRecords().get(0).getChannels().get(0).samples()), "la señal original no cambia"); T.isTrue(c.getAnalyses().get(0).processed.get(0).samples() != before, "derivado distinto");
    }
    public static void testClassificationSeparatesStagesBetterThanChance() {
        EEGAnalysisController c = controller(4, 150); var out = c.runClassification();
        T.isTrue(out.get(0).subjectWise(), "por sujetos"); T.greater(out.get(0).metrics().accuracy, 0.45, "base > azar (0.2) por margen amplio"); T.greater(out.get(1).metrics().accuracy, 0.45, "HMM");
        T.greater(out.get(1).metrics().accuracy, out.get(0).metrics().accuracy - 0.02, "el HMM no es peor que la base");
        T.isTrue(c.getAnalyses().get(0).predictedHMM != null, "predicciones por registro disponibles para la reproducción");
    }
    public static void testSingleSubjectIsFlaggedNotSubjectWise() {
        EEGAnalysisController c = controller(1, 100); T.isTrue(!c.runClassification().get(0).subjectWise(), "con un sujeto debe advertirse que no es por sujetos");
    }
    public static void testExperimentReproducibility() throws Exception {
        EEGAnalysisController c = controller(1, 40); c.getConfig().emdTolerance = 0.123; c.getConfig().mtNW = 3.5; Path dir = Files.createTempDirectory("exp");
        ExperimentManager m = new ExperimentManager(dir); var ex = new ExperimentResult("t").param("a", 1).metric("m", 2.5); Path base = m.save(ex, c.getConfig());
        Path f = m.list().get(0); AnalysisConfiguration cfg = m.loadConfig(f); T.near(0.123, cfg.emdTolerance, 0, "tolerancia recuperada"); T.near(3.5, cfg.mtNW, 0, "NW recuperado"); T.near(2.5, m.load(f).getMetrics().get("m"), 0, "métrica recuperada");
        // mismo parámetro => mismo resultado numérico
        EpochMethodResults r1 = c.runMethods(c.getAnalyses().get(0), 5, 0); c.setConfig(cfg); EpochMethodResults r2 = c.runMethods(c.getAnalyses().get(0), 5, 0);
        T.near(r1.emd.numImfs(), r2.emd.numImfs(), 0, "EMD reproducible"); T.near(r1.multitaper.psd()[100], r2.multitaper.psd()[100], 0, "Multitaper reproducible");
    }
    public static void testFullReportAndCsv() throws Exception {
        EEGAnalysisController c = controller(3, 90); c.runClassification(); c.runComparisons(c.getAnalyses().get(0), 20, 0); c.runBenchmarks(c.getAnalyses().get(0), 20, 0, (p, m) -> { });
        AnalysisSession s = c.buildSession(0, 20, 0); Path dir = Files.createTempDirectory("rep"); Path pdf = new PDFExporter().export(s, dir.resolve("r.pdf"));
        T.greater(Files.size(pdf), 100_000, "PDF con gráficas"); String head = new String(Files.readAllBytes(pdf), java.nio.charset.StandardCharsets.ISO_8859_1);
        T.isTrue(head.startsWith("%PDF"), "PDF válido"); List<Path> csv = CSVExporter.exportAll(s, dir); T.greater(csv.size(), 5, "CSV exportados");
        List<String> lines = Files.readAllLines(dir.resolve(s.analysis.record.getId() + "_features.csv")); T.eq(91, lines.size(), "cabecera + 90 épocas"); T.eq(c.getAnalyses().get(0).featureNames.length + 4, lines.get(0).split(",").length, "columnas");
        T.isTrue(Files.exists(dir.resolve(s.analysis.record.getId() + "_benchmarks.csv")), "benchmarks.csv");
    }
    public static void testComparisonsAreConsistent() {
        EEGAnalysisController c = controller(1, 50); var cmp = c.runComparisons(c.getAnalyses().get(0), 10, 0); T.eq(3, cmp.size(), "tres experimentos");
        T.less(cmp.get(0).value("emd_err"), 1e-12, "EMD reconstruye"); T.less(cmp.get(1).value("rough_mt"), cmp.get(1).value("rough_per"), "multitaper más suave que el periodograma");
        T.less(cmp.get(2).value("analytic_err_simpson"), cmp.get(2).value("analytic_err_trap"), "Simpson más preciso que el trapecio");
    }
}
