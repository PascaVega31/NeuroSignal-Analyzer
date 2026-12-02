package neurosignal.preprocessing;

import neurosignal.model.*;
import neurosignal.numerical.NumericalMethodsTest;
import neurosignal.testing.T;
import neurosignal.util.Stats;

import java.util.List;

public class PreprocessingTest {
    static double gain(double[] y, double[] x) { int a = 500, b = y.length - 500; double[] yy = java.util.Arrays.copyOfRange(y, a, b), xx = java.util.Arrays.copyOfRange(x, a, b); return Stats.rms(yy) / Stats.rms(xx); }
    public static void testBandpassPassesAndRejects() {
        double fs = 100; int n = 6000;
        double[] pass = NumericalMethodsTest.tone(n, fs, 10, 1), low = NumericalMethodsTest.tone(n, fs, 0.05, 1), high = NumericalMethodsTest.tone(n, fs, 45, 1);
        T.near(1, gain(FilterProcessor.bandpass(pass, fs, 0.3, 35), pass), 0.05, "ganancia en 10 Hz");
        T.less(gain(FilterProcessor.bandpass(low, fs, 0.3, 35), low), 0.05, "rechazo de 0.05 Hz"); T.less(gain(FilterProcessor.bandpass(high, fs, 0.3, 35), high), 0.25, "atenuación de 45 Hz");
    }
    public static void testZeroPhase() {
        double fs = 100; double[] x = NumericalMethodsTest.tone(4000, fs, 8, 1), y = FilterProcessor.bandpass(x, fs, 0.3, 35);
        T.greater(Stats.correlation(java.util.Arrays.copyOfRange(x, 500, 3500), java.util.Arrays.copyOfRange(y, 500, 3500)), 0.999, "fase cero: salida alineada con la entrada");
    }
    public static void testNotch() {
        double fs = 250; double[] x = NumericalMethodsTest.tone(8000, fs, 50, 1); double[] y = FilterProcessor.filtfilt(x, FilterProcessor.notch(50, fs, 30));
        T.less(gain(y, x), 0.1, "el notch elimina la interferencia");
    }
    public static void testDetrending() {
        double[] x = new double[1000]; for (int i = 0; i < x.length; i++) x[i] = 5 + 0.01 * i + Math.sin(0.2 * i);
        double[] y = Detrending.removeLinear(x); T.near(0, Stats.mean(y), 0.05, "media nula"); T.less(Math.abs(Stats.correlation(y, java.util.stream.IntStream.range(0, 1000).mapToDouble(i -> i).toArray())), 0.05, "sin tendencia");
        T.near(0, Stats.mean(Detrending.removeMean(x)), 1e-9, "removeMean");
    }
    public static void testSegmenterAndNormalizer() {
        EEGChannel c = new EEGChannel("EEG Fpz-Cz", 100, "uV", new double[100 * 95]); List<EEGSegment> s = EpochSegmenter.segment("r", c, 30);
        T.eq(3, s.size(), "3 épocas completas"); T.eq(3000, s.get(0).data().length, "3000 muestras"); T.near(30, s.get(1).startSec(), 1e-12, "inicio de la época 1");
        double[] z = Normalizer.zscore(NumericalMethodsTest.tones(500, 100, new double[]{3}, new double[]{4}, 0.1, 1)); T.near(0, Stats.mean(z), 1e-9, "media z"); T.near(1, Stats.std(z), 1e-9, "desv z");
    }
    public static void testPreprocessorKeepsOriginal() {
        double[] raw = NumericalMethodsTest.tone(3000, 100, 10, 50); EEGChannel c = new EEGChannel("EEG Fpz-Cz", 100, "uV", raw); double before = raw[10];
        EEGChannel out = new SignalPreprocessor(true, 0.3, 35, 0).process(c); T.eq(before, raw[10], "el original no cambia"); T.isTrue(out != c && out.label().endsWith("[filt]"), "canal nuevo");
    }
}
