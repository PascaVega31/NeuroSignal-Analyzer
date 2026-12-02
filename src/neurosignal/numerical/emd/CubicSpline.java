package neurosignal.numerical.emd;

/** Spline cúbico natural: S'' = 0 en los extremos. Resuelve el sistema tridiagonal con el algoritmo de Thomas. */
public final class CubicSpline {
    private final double[] x, y, m;   // m = segundas derivadas en los nodos

    public CubicSpline(double[] x, double[] y) {
        int n = x.length;
        if (n < 2 || y.length != n) throw new IllegalArgumentException("Se requieren >= 2 nodos");
        for (int i = 1; i < n; i++) if (!(x[i] > x[i - 1])) throw new IllegalArgumentException("Nodos no estrictamente crecientes");
        this.x = x.clone(); this.y = y.clone(); this.m = new double[n];
        if (n == 2) return;                       // recta
        double[] h = new double[n - 1];
        for (int i = 0; i < n - 1; i++) h[i] = x[i + 1] - x[i];
        double[] a = new double[n], b = new double[n], c = new double[n], d = new double[n];
        b[0] = 1; b[n - 1] = 1;
        for (int i = 1; i < n - 1; i++) {
            a[i] = h[i - 1]; b[i] = 2 * (h[i - 1] + h[i]); c[i] = h[i];
            d[i] = 6 * ((y[i + 1] - y[i]) / h[i] - (y[i] - y[i - 1]) / h[i - 1]);
        }
        for (int i = 1; i < n; i++) {             // eliminación hacia adelante
            double w = a[i] / b[i - 1];
            b[i] -= w * c[i - 1]; d[i] -= w * d[i - 1];
        }
        m[n - 1] = d[n - 1] / b[n - 1];
        for (int i = n - 2; i >= 0; i--) m[i] = (d[i] - c[i] * m[i + 1]) / b[i];
    }

    public double eval(double t) {
        int n = x.length, lo = 0, hi = n - 1;
        while (hi - lo > 1) { int mid = (lo + hi) >>> 1; if (x[mid] > t) hi = mid; else lo = mid; }
        return evalAt(lo, t);
    }

    private double evalAt(int i, double t) {
        double h = x[i + 1] - x[i], A = (x[i + 1] - t) / h, B = (t - x[i]) / h;
        return A * y[i] + B * y[i + 1] + ((A * A * A - A) * m[i] + (B * B * B - B) * m[i + 1]) * h * h / 6.0;
    }

    /** Evalúa en puntos crecientes (barrido lineal). */
    public double[] evalAll(double[] t) {
        double[] out = new double[t.length]; int seg = 0, n = x.length;
        for (int k = 0; k < t.length; k++) {
            while (seg < n - 2 && t[k] > x[seg + 1]) seg++;
            out[k] = evalAt(seg, t[k]);
        }
        return out;
    }
}
