package neurosignal.preprocessing;

import neurosignal.util.Stats;

public final class Normalizer {
    private Normalizer() {}
    public static double[] zscore(double[] x) {
        double m = Stats.mean(x), s = Stats.std(x); if (s < 1e-12) s = 1;
        double[] y = new double[x.length]; for (int i = 0; i < x.length; i++) y[i] = (x[i] - m) / s; return y;
    }
    public static double[] minMax(double[] x) {
        double lo = Stats.min(x), hi = Stats.max(x), r = hi - lo; if (r < 1e-12) r = 1;
        double[] y = new double[x.length]; for (int i = 0; i < x.length; i++) y[i] = (x[i] - lo) / r; return y;
    }
    public static double[] robust(double[] x) {
        double med = Stats.median(x), mad = Stats.mad(x) / 0.6745; if (mad < 1e-12) mad = 1;
        double[] y = new double[x.length]; for (int i = 0; i < x.length; i++) y[i] = (x[i] - med) / mad; return y;
    }
}
