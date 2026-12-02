package neurosignal.numerical;

import neurosignal.analysis.BandPowerAnalyzer;
import neurosignal.numerical.comparison.SpectralComparator;
import neurosignal.numerical.integration.SimpsonIntegrator;
import neurosignal.numerical.multitaper.*;
import neurosignal.testing.T;
import neurosignal.util.*;

import java.util.Random;

public class SpectralTest {
    public static void testDpssOrthonormalAndConcentrated() {
        int n = 1024; double nw = 4; double[][] v = DPSSGenerator.generate(n, nw, 7);
        for (int i = 0; i < 7; i++) for (int j = 0; j < 7; j++) T.near(i == j ? 1 : 0, Stats.dot(v[i], v[j]), 1e-9, "ortonormalidad (" + i + "," + j + ")");
        double[] c = DPSSGenerator.concentrations(n, nw, 7);
        for (int k = 0; k < 5; k++) T.greater(c[k], 0.999, "concentración espectral del taper " + k);
        for (int k = 1; k < 7; k++) T.isTrue(c[k] <= c[k - 1] + 1e-9, "concentraciones decrecientes");
    }
    public static void testDpssSymmetry() {
        int n = 512; double[][] v = DPSSGenerator.generate(n, 3, 4);
        for (int k = 0; k < 4; k++) for (int t = 0; t < n / 2; t++) T.near(k % 2 == 0 ? v[k][t] : -v[k][t], v[k][n - 1 - t], 1e-8, "simetría del taper " + k);
    }
    public static void testPeriodogramWhiteNoisePower() {
        Random r = new Random(1); int n = 4096; double fs = 100; double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = 2 * r.nextGaussian();
        MultitaperResult p = new Periodogram(fs, false, 0).execute(x); double df = p.freqs()[1], integral = 0;
        for (int i = 1; i < p.psd().length; i++) integral += 0.5 * (p.psd()[i] + p.psd()[i - 1]) * df;
        T.near(Stats.variance(x), integral, 0.12, "Parseval: integral de PSD = varianza");
        double m = 0; for (int i = 5; i < p.psd().length - 5; i++) m += p.psd()[i]; m /= p.psd().length - 10; T.near(2 * 4 / fs, m, 0.08 * 2 * 4 / fs, "nivel de PSD blanca = 2 sigma^2/fs");
    }
    public static void testMultitaperUnitsAndTonePower() {
        double fs = 100; int n = 3000; double[] x = NumericalMethodsTest.tone(n, fs, 10.0, 3.0); MultitaperResult r = new Multitaper(fs, 4, 5).execute(x);
        int best = 0; for (int i = 0; i < r.psd().length; i++) if (r.psd()[i] > r.psd()[best]) best = i; T.near(10, r.freqs()[best], 0.05, "frecuencia del pico");
        double p = BandPowerAnalyzer.bandPower(r.freqs(), r.psd(), 9, 11, new SimpsonIntegrator(), 4);
        T.near(4.5, p, 0.05 * 4.5, "potencia del tono A^2/2 por integración de Simpson sobre la PSD");
    }
    public static void testMultitaperWhiteNoiseLevelAndVariance() {
        double fs = 100; int n = 3000; Random r = new Random(5); double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = r.nextGaussian();
        MultitaperResult mt = new Multitaper(fs, 4, 7).execute(x), pg = new Periodogram(fs, false, 0).execute(x);
        double m = 0; int c = 0; for (int i = 0; i < mt.psd().length; i++) if (mt.freqs()[i] > 1 && mt.freqs()[i] < 49) { m += mt.psd()[i]; c++; } m /= c; T.near(0.02, m, 0.0015, "nivel PSD multitaper");
        T.less(roughness(logs(mt, 1, 49)), roughness(logs(pg, 1, 49)) * 0.6, "el multitaper reduce la rugosidad (varianza) frente al periodograma");
    }
    static double[] logs(MultitaperResult r, double lo, double hi) { java.util.List<Double> l = new java.util.ArrayList<>(); for (int i = 0; i < r.freqs().length; i++) if (r.freqs()[i] >= lo && r.freqs()[i] <= hi) l.add(Math.log10(r.psd()[i])); return l.stream().mapToDouble(Double::doubleValue).toArray(); }
    static double roughness(double[] l) { double[] d = new double[l.length - 1]; for (int i = 0; i < d.length; i++) d[i] = l[i + 1] - l[i]; return Stats.std(d); }
    public static void testMultitaperLeakageBelowRectangularPeriodogram() {
        double[] leak = SpectralComparator.leakage(100, 3000, 4, 5);
        T.less(leak[2], leak[0] - 5, "fuga del multitaper menor que la del periodograma rectangular");
    }
    public static void testBandPowerSplineResamplingExactOnSmoothPSD() {
        int n = 2049; double[] f = new double[n], p = new double[n]; for (int i = 0; i < n; i++) { f[i] = i * 50.0 / (n - 1); p[i] = Math.exp(-f[i] / 10); }
        double exact = 10 * (Math.exp(-4.0 / 10) - Math.exp(-8.0 / 10));
        T.near(exact, BandPowerAnalyzer.bandPower(f, p, 4, 8, new SimpsonIntegrator(), 4), 1e-9, "potencia de banda");
        T.near(exact, BandPowerAnalyzer.bandPower(f, p, 4.003, 8.0, new SimpsonIntegrator(), 4), 0.01 * exact, "límite no coincidente con la rejilla");
    }
    public static void testFftMatchesDft() {
        int n = 64; Random r = new Random(3); double[] re = new double[n], im = new double[n], x = new double[n]; for (int i = 0; i < n; i++) { x[i] = r.nextGaussian(); re[i] = x[i]; }
        FFT.fft(re, im);
        for (int k = 0; k < n; k++) { double sr = 0, si = 0; for (int t = 0; t < n; t++) { sr += x[t] * Math.cos(2 * Math.PI * k * t / n); si -= x[t] * Math.sin(2 * Math.PI * k * t / n); } T.near(sr, re[k], 1e-9, "Re[" + k + "]"); T.near(si, im[k], 1e-9, "Im[" + k + "]"); }
    }
}
