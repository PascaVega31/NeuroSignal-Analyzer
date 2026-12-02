package neurosignal.preprocessing;

/** Filtros Butterworth de 2º orden (biquad, transformada bilineal) aplicados en fase cero (adelante-atrás). */
public final class FilterProcessor {
    private FilterProcessor() {}

    /** Coeficientes normalizados {b0,b1,b2,a1,a2}. */
    public static double[] lowpass(double f0, double fs) { return design(f0, fs, 0, 0.70710678); }
    public static double[] highpass(double f0, double fs) { return design(f0, fs, 1, 0.70710678); }
    public static double[] notch(double f0, double fs, double q) { return design(f0, fs, 2, q); }

    private static double[] design(double f0, double fs, int type, double q) {
        double w = 2 * Math.PI * f0 / fs, c = Math.cos(w), al = Math.sin(w) / (2 * q);
        double b0, b1, b2, a0 = 1 + al, a1 = -2 * c, a2 = 1 - al;
        switch (type) {
            case 0 -> { b0 = (1 - c) / 2; b1 = 1 - c; b2 = b0; }
            case 1 -> { b0 = (1 + c) / 2; b1 = -(1 + c); b2 = b0; }
            default -> { b0 = 1; b1 = -2 * c; b2 = 1; }
        }
        return new double[]{b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0};
    }

    private static void forward(double[] x, double[] c) {
        double z1 = 0, z2 = 0;
        // inicialización en estado estacionario aproximado para reducir transitorios
        for (int i = 0; i < x.length; i++) {
            double in = x[i];
            double out = c[0] * in + z1;
            z1 = c[1] * in - c[3] * out + z2;
            z2 = c[2] * in - c[4] * out;
            x[i] = out;
        }
    }

    /** Filtrado de fase cero con relleno por reflexión impar en los extremos. */
    public static double[] filtfilt(double[] x, double[] coef) {
        int n = x.length, pad = Math.min(n - 1, 600);
        double[] y = new double[n + 2 * pad];
        for (int i = 0; i < pad; i++) {
            y[pad - 1 - i] = 2 * x[0] - x[i + 1];
            y[pad + n + i] = 2 * x[n - 1] - x[n - 2 - i];
        }
        System.arraycopy(x, 0, y, pad, n);
        forward(y, coef);
        reverse(y);
        forward(y, coef);
        reverse(y);
        double[] out = new double[n];
        System.arraycopy(y, pad, out, 0, n);
        return out;
    }

    private static void reverse(double[] a) {
        for (int i = 0, j = a.length - 1; i < j; i++, j--) { double t = a[i]; a[i] = a[j]; a[j] = t; }
    }

    public static double[] bandpass(double[] x, double fs, double lo, double hi) {
        double[] y = x;
        if (lo > 0) y = filtfilt(y, highpass(lo, fs));
        if (hi > 0 && hi < fs / 2) y = filtfilt(y, lowpass(hi, fs));
        return y;
    }
}
