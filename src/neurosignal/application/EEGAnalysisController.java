package neurosignal.application;

import neurosignal.analysis.BandPowerAnalyzer;
import neurosignal.classification.*;
import neurosignal.model.*;
import neurosignal.numerical.comparison.*;
import neurosignal.numerical.common.ConvergenceCriteria;
import neurosignal.numerical.emd.EMD;
import neurosignal.numerical.integration.*;
import neurosignal.numerical.multitaper.*;
import neurosignal.numerical.ssa.SSA;
import neurosignal.performance.*;
import neurosignal.reader.EDFReader;
import neurosignal.synthetic.SyntheticSleepGenerator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Fachada que coordina el flujo de procesamiento; la UI y la CLI solo hablan con esta clase. */
public class EEGAnalysisController {
    private final List<EEGRecord> records = new ArrayList<>();
    private final List<RecordAnalysis> analyses = new ArrayList<>();
    private AnalysisConfiguration config = new AnalysisConfiguration();
    private final PerformanceMonitor monitor = new PerformanceMonitor();
    private final ProcessingPipeline pipeline = new ProcessingPipeline(monitor);
    private final ExperimentManager experiments = new ExperimentManager(Path.of("results", "experiments"));
    private List<ClassificationEvaluator.Outcome> lastClassification;
    private PerformanceReport lastPerformance;
    private final List<ComparisonResult> lastComparisons = new ArrayList<>();

    public AnalysisConfiguration getConfig() { return config; }
    public void setConfig(AnalysisConfiguration c) { config = c; }
    public List<EEGRecord> getRecords() { return records; }
    public List<RecordAnalysis> getAnalyses() { return analyses; }
    public PerformanceMonitor getMonitor() { return monitor; }
    public ExperimentManager getExperiments() { return experiments; }
    public ProcessingPipeline getPipeline() { return pipeline; }
    public List<ClassificationEvaluator.Outcome> getClassification() { return lastClassification; }
    public PerformanceReport getPerformance() { return lastPerformance; }
    public List<ComparisonResult> getComparisons() { return lastComparisons; }

    public EEGRecord loadEdf(Path psg, Path hypnogram) throws IOException {
        EEGRecord r = EDFReader.read(psg, hypnogram, config.channels);
        records.add(r); analyses.add(null); return r;
    }
    public EEGRecord addRecord(EEGRecord r) { records.add(r); analyses.add(null); return r; }
    public List<EEGRecord> generateSynthetic(int subjects, int epochs, long seed) {
        List<EEGRecord> out = new ArrayList<>();
        for (int i = 0; i < subjects; i++) out.add(addRecord(SyntheticSleepGenerator.generate(String.format("SYN%03d", records.size() + 1), epochs, seed + i)));
        return out;
    }
    public void clear() { records.clear(); analyses.clear(); lastClassification = null; lastPerformance = null; lastComparisons.clear(); monitor.clear(); }

    public RecordAnalysis analyze(int idx, BiConsumer<Double, String> progress) {
        RecordAnalysis ra = pipeline.analyze(records.get(idx), config, progress);
        analyses.set(idx, ra); return ra;
    }
    public void analyzeAll(BiConsumer<Double, String> progress) {
        for (int i = 0; i < records.size(); i++) {
            final int k = i, n = records.size();
            analyze(i, (f, m) -> progress.accept((k + f) / n, records.get(k).getId() + ": " + m));
        }
    }

    /** Aplica EMD, SSA, Multitaper, periodograma e integración (Simpson y trapecio) a una época de un canal. */
    public EpochMethodResults runMethods(RecordAnalysis ra, int epoch, int channelIdx) {
        EEGSegment seg = ra.segments.get(channelIdx).get(epoch);
        double fs = seg.fs(); double[] x = seg.data();
        EpochMethodResults r = new EpochMethodResults();
        r.epoch = epoch; r.channel = seg.channelLabel(); r.fs = fs; r.data = x;
        ConvergenceCriteria cc = new ConvergenceCriteria(config.emdTolerance, config.emdMaxIterations, config.emdMaxImf);
        EMD emd = new EMD(cc, fs); r.emd = emd.execute(x); r.emdMetrics = emd.getMetrics();
        SSA ssa = new SSA(config.ssaWindow, config.ssaMaxComponents, config.ssaEnergy, fs); r.ssa = ssa.execute(x); r.ssaMetrics = ssa.getMetrics();
        Multitaper mt = new Multitaper(fs, config.mtNW, config.mtK, config.mtNfft, false, true); r.multitaper = mt.execute(x); r.mtMetrics = mt.getMetrics();
        Periodogram per = new Periodogram(fs, true, config.mtNfft); r.periodogram = per.execute(x); r.perMetrics = per.getMetrics();
        r.bandSimpson = new BandPowerAnalyzer(new SimpsonIntegrator()).absolutePowers(r.multitaper.freqs(), r.multitaper.psd());
        r.bandTrapezoid = new BandPowerAnalyzer(new TrapezoidIntegrator()).absolutePowers(r.multitaper.freqs(), r.multitaper.psd());
        r.bandRelative = new BandPowerAnalyzer().relativePowers(r.multitaper.freqs(), r.multitaper.psd());
        r.totalPower = new BandPowerAnalyzer().totalPower(r.multitaper.freqs(), r.multitaper.psd());
        return r;
    }

    public List<ComparisonResult> runComparisons(RecordAnalysis ra, int epoch, int channelIdx) {
        double[] x = ra.segments.get(channelIdx).get(epoch).data(); double fs = ra.segments.get(channelIdx).get(epoch).fs();
        ConvergenceCriteria cc = new ConvergenceCriteria(config.emdTolerance, config.emdMaxIterations, config.emdMaxImf);
        List<double[]> eps = new ArrayList<>();
        List<EEGSegment> segs = ra.segments.get(channelIdx);
        int step = Math.max(1, segs.size() / 30);
        for (int e = 0; e < segs.size() && eps.size() < 30; e += step) eps.add(segs.get(e).data());
        lastComparisons.clear();
        lastComparisons.add(MethodComparator.decomposition(x, fs, cc, config.ssaWindow, config.ssaMaxComponents));
        lastComparisons.add(MethodComparator.spectral(eps, fs, config.mtNW, config.mtK));
        lastComparisons.add(MethodComparator.integration(x, fs, config.mtNW, config.mtK));
        return lastComparisons;
    }

    public List<ClassificationEvaluator.Outcome> runClassification() {
        List<double[][]> X = new ArrayList<>(); List<int[]> y = new ArrayList<>(); List<RecordAnalysis> used = new ArrayList<>();
        for (RecordAnalysis ra : analyses) if (ra != null && ra.hasLabels()) { X.add(ra.features); y.add(ra.labels); used.add(ra); }
        if (X.isEmpty()) throw new IllegalStateException("No hay registros analizados con anotaciones de etapas.");
        Map<String, Supplier<EEGClassifier>> f = new LinkedHashMap<>();
        f.put("Base (Bayes gaussiano)", BaselineClassifier::new);
        f.put("HMM + Viterbi", () -> new HiddenMarkovModel(config.hmmLaplace));
        lastClassification = monitor.measure("Clasificación (validación cruzada)", X.stream().mapToInt(a -> a.length).sum(),
                () -> ClassificationEvaluator.evaluate(X, y, f, config.cvFolds, config.seed));
        for (int s = 0; s < used.size(); s++) {
            used.get(s).predictedBaseline = lastClassification.get(0).perSubject()[s];
            used.get(s).predictedHMM = lastClassification.get(1).perSubject()[s];
        }
        return lastClassification;
    }

    public PerformanceReport runBenchmarks(RecordAnalysis ra, int epoch, int channelIdx, BiConsumer<Double, String> progress) {
        EEGSegment seg = ra.segments.get(channelIdx).get(epoch);
        lastPerformance = BenchmarkSuite.run(seg.data(), seg.fs(), config, monitor.aggregated(), ra.numEpochs(), progress);
        return lastPerformance;
    }

    public AnalysisSession buildSession(int recordIdx, int epoch, int channelIdx) {
        RecordAnalysis ra = analyses.get(recordIdx);
        AnalysisSession s = new AnalysisSession();
        s.config = config; s.analysis = ra; s.demoEpoch = epoch; s.demoChannel = ra.channelLabels.get(channelIdx); s.demoFs = ra.processed.get(channelIdx).sampleRate();
        for (RecordAnalysis a : analyses) if (a != null) s.cohort.add(a);
        s.methods = runMethods(ra, epoch, channelIdx);
        s.comparisons = new ArrayList<>(lastComparisons.isEmpty() ? runComparisons(ra, epoch, channelIdx) : lastComparisons);
        s.classification = lastClassification; s.performance = lastPerformance;
        return s;
    }

    /** Guarda un experimento con todos sus parámetros y métricas clave. */
    public Path saveExperiment(String name, RecordAnalysis ra) throws IOException {
        ExperimentResult r = new ExperimentResult(name);
        config.toProperties().forEach((k, v) -> r.param(String.valueOf(k), v));
        r.param("record", ra.record.getId()).metric("epochs", ra.numEpochs());
        if (ra.artifacts != null) r.metric("artifact_fraction", 1 - ra.artifacts.fraction(neurosignal.artifacts.ArtifactReport.Quality.ACCEPTABLE));
        if (lastClassification != null) for (var o : lastClassification) { r.metric("accuracy_" + o.name().split(" ")[0], o.metrics().accuracy); r.metric("macroF1_" + o.name().split(" ")[0], o.metrics().macroF1); }
        return experiments.save(r, config);
    }
}
