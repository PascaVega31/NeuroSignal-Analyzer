package neurosignal.util;

import java.util.concurrent.ConcurrentHashMap;

/** Transformada rápida de Fourier radix-2 implementada desde cero. */
public final class FFT {
    private static final ConcurrentHashMap<Integer, double[][]> TWIDDLES = new ConcurrentHashMap<>();
    private FFT() {}

    public static int nextPow2(int n) { int p = 1; while (p < n) p <<= 1; return p; }

    private static double[][] twiddles(int n) {
        return TWIDDLES.computeIfAbsent(n, k -> {
            double[] c = new double[k / 2], s = new double[k / 2];
            for (int i = 0; i < k / 2; i++) { double a = -2.0 * Math.PI * i / k; c[i] = Math.cos(a); s[i] = Math.sin(a); }
            return new double[][]{c, s};
        });
    }

    /** FFT in-place; la longitud debe ser potencia de 2. */
    public static void fft(double[] re, double[] im) {
        int n = re.length;
        if (n == 1) return;
        if ((n & (n - 1)) != 0) throw new IllegalArgumentException("Longitud no es potencia de 2: " + n);
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) { double t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t; }
        }
        double[][] tw = twiddles(n);
        for (int len = 2; len <= n; len <<= 1) {
            int half = len >> 1, step = n / len;
            for (int i = 0; i < n; i += len)
                for (int k = 0; k < half; k++) {
                    double wr = tw[0][k * step], wi = tw[1][k * step];
                    int a = i + k, b = a + half;
                    double xr = re[b] * wr - im[b] * wi, xi = re[b] * wi + im[b] * wr;
                    re[b] = re[a] - xr; im[b] = im[a] - xi; re[a] += xr; im[a] += xi;
                }
        }
    }

    /** |X[k]|^2 para k = 0..nfft/2 (x rellenada con ceros hasta nfft). */
    public static double[] powerSpectrum(double[] x, int nfft) {
        double[] re = new double[nfft], im = new double[nfft];
        System.arraycopy(x, 0, re, 0, Math.min(x.length, nfft));
        fft(re, im);
        double[] p = new double[nfft / 2 + 1];
        for (int k = 0; k < p.length; k++) p[k] = re[k] * re[k] + im[k] * im[k];
        return p;
    }
}
