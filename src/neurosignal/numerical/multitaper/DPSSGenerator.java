package neurosignal.numerical.multitaper;

import neurosignal.util.FFT;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Secuencias esféricas prolatas discretas (Slepian). Se obtienen como vectores propios de la matriz tridiagonal
 * que conmuta con la matriz de concentración espectral (Percival & Walden, 1993, sec. 8.3).
 */
public final class DPSSGenerator {
    private static final ConcurrentHashMap<String, double[][]> CACHE = new ConcurrentHashMap<>();
    private DPSSGenerator() {}

    /** @param nw producto tiempo-ancho de banda NW; @return k tapers de longitud n con energía unitaria. */
    public static double[][] generate(int n, double nw, int k) {
        return CACHE.computeIfAbsent(n + "|" + nw + "|" + k, key -> compute(n, nw, k)).clone();
    }

    private static double[][] compute(int n, double nw, int k) {
        if (k > 2 * nw) throw new IllegalArgumentException("K debe ser <= 2NW");
        double W = nw / n, c = Math.cos(2 * Math.PI * W);
        double[] d = new double[n], e = new double[n - 1];
        for (int t = 0; t < n; t++) { double a = (n - 1 - 2.0 * t) / 2.0; d[t] = a * a * c; }
        for (int t = 1; t < n; t++) e[t - 1] = t * (double) (n - t) / 2.0;
        double[] lam = EigenvalueSolver.largestEigenvalues(d, e, k);
        double[][] v = new double[k][];
        for (int j = 0; j < k; j++) {
            v[j] = EigenvalueSolver.eigenvector(d, e, lam[j], 12345 + j);
            normalizeSign(v[j], j);
        }
        return v;
    }

    private static void normalizeSign(double[] v, int order) {
        int n = v.length; double s = 0;
        if (order % 2 == 0) for (double x : v) s += x;
        else for (int t = 0; t < n; t++) s += (t - (n - 1) / 2.0) * v[t];
        if (s < 0) for (int t = 0; t < n; t++) v[t] = -v[t];
    }

    private static final ConcurrentHashMap<String, double[]> CONC = new ConcurrentHashMap<>();
    /** Concentraciones lambda_k de los K tapers (en caché). */
    public static double[] concentrations(int n, double nw, int k) {
        return CONC.computeIfAbsent(n + "|" + nw + "|" + k, key -> {
            double[][] v = generate(n, nw, k); double[] l = new double[k];
            for (int j = 0; j < k; j++) l[j] = concentration(v[j], nw);
            return l;
        }).clone();
    }

    /** Concentración espectral lambda_k = energía de V_k(f) en |f| <= W respecto a la energía total. */
    public static double concentration(double[] taper, double nw) {
        int n = taper.length, nfft = FFT.nextPow2(n * 16);
        double[] p = FFT.powerSpectrum(taper, nfft);
        double W = nw / n, tot = 0, in = 0;
        for (int i = 0; i < p.length; i++) {
            double f = (double) i / nfft, w = (i == 0 || i == nfft / 2) ? 1 : 2;
            tot += w * p[i];
            if (f <= W) in += w * p[i];
        }
        return in / tot;
    }
}
