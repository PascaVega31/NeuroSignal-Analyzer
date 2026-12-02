package neurosignal.preprocessing;

import neurosignal.util.Stats;

/** Eliminación de media y tendencia lineal (mínimos cuadrados). */
public final class Detrending {
    private Detrending() {}
    public static double[] removeMean(double[] x) {
        double m = Stats.mean(x); double[] y = new double[x.length];
        for (int i = 0; i < x.length; i++) y[i] = x[i] - m;
        return y;
    }
    public static double[] removeLinear(double[] x) {
        int n = x.length; double[] t = new double[n];
        for (int i = 0; i < n; i++) t[i] = i;
        double[] f = Stats.linearFit(t, x); double[] y = new double[n];
        for (int i = 0; i < n; i++) y[i] = x[i] - f[0] - f[1] * i;
        return y;
    }
}
