package neurosignal.numerical.emd;

import java.util.ArrayList;
import java.util.List;

/** Construye envolventes superior/inferior interpolando extremos con splines cúbicos (extensión por espejo en los bordes). */
public final class EnvelopeInterpolator {
    private EnvelopeInterpolator() {}

    public static int[] maxima(double[] x) { return extrema(x, true); }
    public static int[] minima(double[] x) { return extrema(x, false); }

    private static int[] extrema(double[] x, boolean max) {
        List<Integer> l = new ArrayList<>();
        for (int i = 1; i < x.length - 1; i++) {
            boolean ok = max ? (x[i] > x[i - 1] && x[i] >= x[i + 1]) : (x[i] < x[i - 1] && x[i] <= x[i + 1]);
            if (ok) l.add(i);
        }
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    /** @return {superior, inferior} o null si no hay extremos suficientes para interpolar. */
    public static double[][] envelopes(double[] x) {
        int[] mx = maxima(x), mn = minima(x);
        if (mx.length < 2 || mn.length < 2) return null;
        return new double[][]{envelope(x, mx), envelope(x, mn)};
    }

    private static double[] envelope(double[] x, int[] idx) {
        int n = x.length, k = idx.length, ext = Math.min(2, k);
        List<double[]> pts = new ArrayList<>();
        for (int j = ext - 1; j >= 0; j--) if (idx[j] > 0) pts.add(new double[]{-idx[j], x[idx[j]]});
        for (int i : idx) pts.add(new double[]{i, x[i]});
        for (int j = 0; j < ext; j++) { int i = idx[k - 1 - j]; if (i < n - 1) pts.add(new double[]{2.0 * (n - 1) - i, x[i]}); }
        double[] px = new double[pts.size()], py = new double[pts.size()];
        for (int i = 0; i < px.length; i++) { px[i] = pts.get(i)[0]; py[i] = pts.get(i)[1]; }
        double[] t = new double[n];
        for (int i = 0; i < n; i++) t[i] = i;
        return new CubicSpline(px, py).evalAll(t);
    }
}
