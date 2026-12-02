package neurosignal.application;

import neurosignal.analysis.*;
import neurosignal.artifacts.*;
import neurosignal.model.*;
import neurosignal.numerical.multitaper.MultitaperResult;
import neurosignal.performance.PerformanceMonitor;
import neurosignal.preprocessing.*;
import neurosignal.reader.RecordValidator;

import java.util.*;
import java.util.function.BiConsumer;

/** Flujo: validar -> preprocesar -> segmentar -> artefactos -> Multitaper -> Simpson -> características -> etiquetas. */
public class ProcessingPipeline {
    private final PerformanceMonitor monitor;
    private volatile boolean cancelled;
    public ProcessingPipeline(PerformanceMonitor monitor) { this.monitor = monitor; }
    public void cancel() { cancelled = true; }

    public RecordAnalysis analyze(EEGRecord rec, AnalysisConfiguration cfg, BiConsumer<Double, String> progress) {
        cancelled = false;
        RecordAnalysis ra = new RecordAnalysis();
        ra.record = rec; ra.config = cfg;
        ra.validation = RecordValidator.validate(rec, cfg.epochSec);
        progress.accept(0.02, "Validando registro");

        List<EEGChannel> raw = new ArrayList<>();
        for (String c : cfg.channels) rec.findChannel(c).ifPresent(raw::add);
        if (raw.isEmpty()) for (EEGChannel c : rec.getChannels()) { if (raw.size() < 2) raw.add(c); }
        if (raw.isEmpty()) throw new IllegalStateException("El registro no tiene canales EEG utilizables");

        SignalPreprocessor pre = new SignalPreprocessor(cfg.detrend, cfg.highPassHz, cfg.lowPassHz, cfg.notchHz);
        progress.accept(0.05, "Filtrando (" + pre.describe() + ")");
        monitor.measure("Preprocesamiento", rec.numEpochs(cfg.epochSec), () -> {
            for (EEGChannel c : raw) { ra.channelLabels.add(c.label()); ra.processed.add(pre.process(c)); }
            return null;
        });
        if (cancelled) return ra;

        for (EEGChannel c : ra.processed) ra.segments.add(EpochSegmenter.segment(rec.getId(), c, cfg.epochSec));
        int nE = ra.segments.get(0).size();
        for (var s : ra.segments) nE = Math.min(nE, s.size());

        progress.accept(0.15, "Detectando artefactos");
        final int nEpochs = nE;
        ra.artifacts = monitor.measure("Detección de artefactos", nEpochs, () -> ArtifactReport.analyze(
                ra.segments.get(0).subList(0, nEpochs),
                ArtifactDetectorFactory.defaults(cfg.artMaxAbsUv, cfg.artVarZ, cfg.artKurt, cfg.artMadZ, cfg.artMadFraction)));

        SpectralAnalysis sa = new SpectralAnalysis(cfg.mtNW, cfg.mtK, cfg.mtNfft);
        FeatureExtractor fx = new FeatureExtractor();
        BandPowerAnalyzer bp = new BandPowerAnalyzer();
        int nc = ra.processed.size(), nbp = FrequencyBand.values().length, nf = fx.featuresPerChannel();
        ra.features = new double[nEpochs][nc * nf];
        ra.relBandPower = new double[nEpochs][nc][nbp];
        ra.featureNames = FeatureExtractor.names(ra.channelLabels);

        monitor.measure("Multitaper + Simpson + características", nEpochs, () -> {
            for (int e = 0; e < nEpochs && !cancelled; e++) {
                for (int c = 0; c < nc; c++) {
                    EEGSegment seg = ra.segments.get(c).get(e);
                    MultitaperResult mt = sa.analyze(seg);
                    double[] f = fx.extract(seg, mt);
                    System.arraycopy(f, 0, ra.features[e], c * nf, nf);
                    Map<FrequencyBand, Double> rel = bp.relativePowers(mt.freqs(), mt.psd());
                    for (FrequencyBand b : FrequencyBand.values()) ra.relBandPower[e][c][b.ordinal()] = rel.get(b);
                }
                if (e % 20 == 0) progress.accept(0.2 + 0.75 * e / nEpochs, "Épocas " + e + "/" + nEpochs);
            }
            return null;
        });

        SleepStage[] st = rec.stagePerEpoch(cfg.epochSec);
        ra.stages = Arrays.copyOf(st, nEpochs);
        for (int i = st.length; i < nEpochs; i++) ra.stages[i] = SleepStage.UNKNOWN;
        ra.labels = new int[nEpochs];
        for (int i = 0; i < nEpochs; i++) ra.labels[i] = ra.stages[i].index();
        ra.sleepStats = SleepPatternAnalyzer.analyze(ra.stages, cfg.epochSec);
        progress.accept(1.0, "Análisis completado");
        return ra;
    }
}
