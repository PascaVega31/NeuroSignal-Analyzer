package neurosignal.util;

import java.util.Arrays;

/** Estadísticos básicos. */
public final class Stats {
    private Stats() {}
    public static double sum(double[] x) { double s = 0; for (double v : x) s += v; return s; }
    public static double mean(double[] x) { return x.length == 0 ? 0 : sum(x) / x.length; }
    public static double variance(double[] x) {
        if (x.length < 2) return 0;
        double m = mean(x), s = 0;
        for (double v : x) s += (v - m) * (v - m);
        return s / (x.length - 1);
    }
    public static double std(double[] x) { return Math.sqrt(variance(x)); }
    public static double median(double[] x) {
        if (x.length == 0) return Double.NaN;
        double[] c = x.clone(); Arrays.sort(c); int n = c.length;
        return n % 2 == 1 ? c[n / 2] : 0.5 * (c[n / 2 - 1] + c[n / 2]);
    }
    /** Desviación absoluta mediana (sin factor de escala). */
    public static double mad(double[] x) {
        double med = median(x); double[] d = new double[x.length];
        for (int i = 0; i < x.length; i++) d[i] = Math.abs(x[i] - med);
        return median(d);
    }
    public static double percentile(double[] x, double p) {
        double[] c = x.clone(); Arrays.sort(c);
        if (c.length == 0) return Double.NaN;
        double pos = p / 100.0 * (c.length - 1);
        int lo = (int) Math.floor(pos), hi = (int) Math.ceil(pos);
        return c[lo] + (pos - lo) * (c[hi] - c[lo]);
    }
    public static double excessKurtosis(double[] x) {
        int n = x.length; if (n < 4) return 0;
        double m = mean(x), m2 = 0, m4 = 0;
        for (double v : x) { double d = v - m; m2 += d * d; m4 += d * d * d * d; }
        m2 /= n; m4 /= n;
        return m2 < 1e-300 ? 0 : m4 / (m2 * m2) - 3.0;
    }
    public static double min(double[] x) { double m = Double.POSITIVE_INFINITY; for (double v : x) m = Math.min(m, v); return m; }
    public static double max(double[] x) { double m = Double.NEGATIVE_INFINITY; for (double v : x) m = Math.max(m, v); return m; }
    public static double energy(double[] x) { double s = 0; for (double v : x) s += v * v; return s; }
    public static double norm2(double[] x) { return Math.sqrt(energy(x)); }
    public static double rms(double[] x) { return x.length == 0 ? 0 : Math.sqrt(energy(x) / x.length); }
    public static double dot(double[] a, double[] b) { double s = 0; for (int i = 0; i < a.length; i++) s += a[i] * b[i]; return s; }
    public static double correlation(double[] a, double[] b) {
        double ma = mean(a), mb = mean(b), sab = 0, saa = 0, sbb = 0;
        for (int i = 0; i < a.length; i++) { double da = a[i] - ma, db = b[i] - mb; sab += da * db; saa += da * da; sbb += db * db; }
        double d = Math.sqrt(saa * sbb);
        return d < 1e-300 ? 0 : sab / d;
    }
    public static double rmse(double[] a, double[] b) {
        double s = 0; for (int i = 0; i < a.length; i++) s += (a[i] - b[i]) * (a[i] - b[i]);
        return Math.sqrt(s / a.length);
    }
    public static double mae(double[] a, double[] b) {
        double s = 0; for (int i = 0; i < a.length; i++) s += Math.abs(a[i] - b[i]);
        return s / a.length;
    }
    public static double relativeError(double[] ref, double[] approx) {
        double num = 0, den = 0;
        for (int i = 0; i < ref.length; i++) { double d = ref[i] - approx[i]; num += d * d; den += ref[i] * ref[i]; }
        return den < 1e-300 ? Math.sqrt(num) : Math.sqrt(num / den);
    }
    /** Regresión lineal y = a + b x. Devuelve {a, b, r2}. */
    public static double[] linearFit(double[] x, double[] y) {
        int n = x.length; double mx = mean(x), my = mean(y), sxx = 0, sxy = 0, syy = 0;
        for (int i = 0; i < n; i++) { sxx += (x[i]-mx)*(x[i]-mx); sxy += (x[i]-mx)*(y[i]-my); syy += (y[i]-my)*(y[i]-my); }
        double b = sxx == 0 ? 0 : sxy / sxx;
        return new double[]{my - b * mx, b, (sxx == 0 || syy == 0) ? 1 : (sxy * sxy) / (sxx * syy)};
    }
}
