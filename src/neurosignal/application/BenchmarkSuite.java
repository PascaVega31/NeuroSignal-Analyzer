package neurosignal.application;

import neurosignal.analysis.BandPowerAnalyzer;
import neurosignal.classification.*;
import neurosignal.model.FrequencyBand;
import neurosignal.numerical.common.ConvergenceCriteria;
import neurosignal.numerical.emd.EMD;
import neurosignal.numerical.integration.*;
import neurosignal.numerical.multitaper.*;
import neurosignal.numerical.ssa.SSA;
import neurosignal.performance.*;
import neurosignal.util.Stats;

import java.util.*;
import java.util.function.BiConsumer;

/** Benchmarking reproducible: misma señal, mismos parámetros, calentamiento descartado, repeticiones, escalabilidad. */
public final class BenchmarkSuite {
    private BenchmarkSuite() {}

    public static PerformanceReport run(double[] epoch, double fs, AnalysisConfiguration cfg, List<PerformanceMonitor.Entry> stages, int nEpochs, BiConsumer<Double, String> progress) {
        PerformanceReport rep = new PerformanceReport(AlgorithmBenchmark.environment());
        rep.setEpochsProcessed(nEpochs); rep.getStages().addAll(stages);
        int w = cfg.benchWarmup, r = cfg.benchRuns;
        ConvergenceCriteria cc = new ConvergenceCriteria(cfg.emdTolerance, cfg.emdMaxIterations, cfg.emdMaxImf);

        progress.accept(0.05, "Benchmark EMD");
        rep.getBenchmarks().add(AlgorithmBenchmark.run("EMD", "error de reconstrucción", w, r, () -> new EMD(cc, fs).execute(epoch).reconstructionError()));
        progress.accept(0.2, "Benchmark SSA");
        rep.getBenchmarks().add(AlgorithmBenchmark.run("SSA", "error (comp. 99% energía)", Math.max(3, w / 3), Math.max(5, r / 2), () -> {
            SSA s = new SSA(cfg.ssaWindow, cfg.ssaMaxComponents, cfg.ssaEnergy, fs); s.execute(epoch); return s.getMetrics().getReconstructionError(); }));
        progress.accept(0.45, "Benchmark Multitaper");
        Periodogram per = new Periodogram(fs, true, cfg.mtNfft);
        MultitaperResult refPer = per.execute(epoch);
        rep.getBenchmarks().add(AlgorithmBenchmark.run("Periodograma", "—", w, r, () -> { per.execute(epoch); return 0.0; }));
        rep.getBenchmarks().add(AlgorithmBenchmark.run("Multitaper", "RMSE vs periodograma (dB)", w, r, () -> {
            MultitaperResult m = new Multitaper(fs, cfg.mtNW, cfg.mtK, cfg.mtNfft, false, true).execute(epoch);
            double[] a = new double[m.psd().length], b = new double[a.length];
            for (int i = 0; i < a.length; i++) { a[i] = 10 * Math.log10(m.psd()[i] + 1e-20); b[i] = 10 * Math.log10(refPer.psd()[i] + 1e-20); }
            return Stats.rmse(a, b); }));
        progress.accept(0.6, "Benchmark Simpson / Trapecio");
        MultitaperResult mt = new Multitaper(fs, cfg.mtNW, cfg.mtK, cfg.mtNfft, false, true).execute(epoch);
        double[] ref = new double[5]; int bi = 0;
        for (FrequencyBand b : FrequencyBand.values()) ref[bi++] = BandPowerAnalyzer.bandPower(mt.freqs(), mt.psd(), b.lo(), b.hi(), new SimpsonIntegrator(), 32);
        SimpsonIntegrator simp = new SimpsonIntegrator(); TrapezoidIntegrator trap = new TrapezoidIntegrator();
        rep.getBenchmarks().add(AlgorithmBenchmark.run("Simpson", "error relativo medio de bandas", w, r * 4, () -> bandErr(mt, simp, ref)));
        rep.getBenchmarks().add(AlgorithmBenchmark.run("Trapecio", "error relativo medio de bandas", w, r * 4, () -> bandErr(mt, trap, ref)));

        progress.accept(0.7, "Benchmark Viterbi");
        Random rnd = new Random(1); int T = 1000; double[] lp = new double[5], lb[] = new double[T][5]; double[][] la = new double[5][5];
        for (int i = 0; i < 5; i++) { lp[i] = Math.log(0.2); for (int j = 0; j < 5; j++) la[i][j] = Math.log(i == j ? 0.8 : 0.05); }
        for (int t = 0; t < T; t++) for (int s = 0; s < 5; s++) lb[t][s] = rnd.nextGaussian();
        rep.getBenchmarks().add(AlgorithmBenchmark.run("Viterbi (1000 épocas)", "log-prob.", w, r * 4, () -> Viterbi.decode(lp, la, lb).logProbability()));

        progress.accept(0.8, "Escalabilidad");
        int[] sizes = {1000, 2000, 4000, 8000};
        Random rr = new Random(3);
        double[] big = new double[sizes[sizes.length - 1]];
        for (int i = 0; i < big.length; i++) big[i] = Math.sin(2 * Math.PI * 1.2 * i / fs) + 0.7 * Math.sin(2 * Math.PI * 10 * i / fs) + 0.3 * rr.nextGaussian();
        rep.getScalings().add(ComplexityAnalyzer.analyze("EMD", sizes, n -> medianTime(() -> new EMD(cc, fs).execute(Arrays.copyOf(big, n)))));
        rep.getScalings().add(ComplexityAnalyzer.analyze("SSA", sizes, n -> medianTime(() -> new SSA(cfg.ssaWindow, cfg.ssaMaxComponents, cfg.ssaEnergy, fs).execute(Arrays.copyOf(big, n)))));
        rep.getScalings().add(ComplexityAnalyzer.analyze("Multitaper", sizes, n -> medianTime(() -> new Multitaper(fs, cfg.mtNW, cfg.mtK, 0, false, true).execute(Arrays.copyOf(big, n)))));
        progress.accept(1.0, "Benchmark completado");
        return rep;
    }

    private static double bandErr(MultitaperResult m, NumericalIntegrator in, double[] ref) {
        double s = 0; int i = 0;
        for (FrequencyBand b : FrequencyBand.values()) { double v = BandPowerAnalyzer.bandPower(m.freqs(), m.psd(), b.lo(), b.hi(), in, 1); s += Math.abs(v - ref[i]) / Math.max(1e-30, ref[i]); i++; }
        return s / 5;
    }

    private static double medianTime(Runnable r) {
        r.run();   // calienta (incluye la generación de tapers/cachés dependientes de N)
        double[] t = new double[5];
        for (int i = 0; i < t.length; i++) t[i] = ExecutionTimer.timeMs(r);
        return Stats.median(t);
    }
}
