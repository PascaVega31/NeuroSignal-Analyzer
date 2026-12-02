package neurosignal.numerical.multitaper;

import neurosignal.util.FFT;

/** Estimadores espectrales elementales con normalización a PSD unilateral (unidades^2/Hz). */
public final class SpectralEstimator {
    private SpectralEstimator() {}

    public static double[] frequencies(int nfft, double fs) {
        double[] f = new double[nfft / 2 + 1];
        for (int i = 0; i < f.length; i++) f[i] = i * fs / nfft;
        return f;
    }

    /** PSD unilateral de x ponderada por una ventana w (U = sum w^2): 2|FFT(x w)|^2 / (fs U). */
    public static double[] windowedPSD(double[] x, double[] w, double fs, int nfft) {
        double[] xw = new double[x.length]; double U = 0;
        for (int i = 0; i < x.length; i++) { xw[i] = x[i] * w[i]; U += w[i] * w[i]; }
        double[] p = FFT.powerSpectrum(xw, nfft);
        double s = 1.0 / (fs * U);
        for (int i = 0; i < p.length; i++) p[i] *= s * ((i == 0 || i == nfft / 2) ? 1 : 2);
        return p;
    }

    public static double[] hann(int n) {
        double[] w = new double[n];
        for (int i = 0; i < n; i++) w[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * (i + 0.5) / n);
        return w;
    }
    public static double[] rect(int n) { double[] w = new double[n]; java.util.Arrays.fill(w, 1); return w; }

    /** Welch: segmentos de longitud seg con solape (0..0.9), ventana Hann, promedio de periodogramas. */
    public static double[] welch(double[] x, double fs, int seg, double overlap, int nfft) {
        int step = Math.max(1, (int) (seg * (1 - overlap)));
        double[] w = hann(seg), acc = new double[nfft / 2 + 1];
        int cnt = 0;
        for (int s = 0; s + seg <= x.length; s += step) {
            double[] p = windowedPSD(java.util.Arrays.copyOfRange(x, s, s + seg), w, fs, nfft);
            for (int i = 0; i < acc.length; i++) acc[i] += p[i];
            cnt++;
        }
        for (int i = 0; i < acc.length; i++) acc[i] /= Math.max(1, cnt);
        return acc;
    }
}
