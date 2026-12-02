package neurosignal.numerical.multitaper;

import java.util.Random;

/**
 * Valores y vectores propios de una matriz simétrica tridiagonal (diag d, subdiagonal e) sin construir la matriz densa:
 * valores propios extremos por bisección con secuencias de Sturm; vectores por iteración inversa con eliminación
 * tridiagonal con pivoteo parcial. Coste O(N) por vector (la matriz DPSS tiene N hasta varios miles).
 */
public final class EigenvalueSolver {
    private EigenvalueSolver() {}

    /** Número de valores propios estrictamente menores que x (recuento de Sturm). */
    static int countBelow(double[] d, double[] e, double x) {
        int n = d.length, c = 0;
        double q = d[0] - x;
        if (q < 0) c++;
        for (int i = 1; i < n; i++) {
            if (q == 0) q = 1e-300;
            q = d[i] - x - e[i - 1] * e[i - 1] / q;
            if (q < 0) c++;
        }
        return c;
    }

    /** k valores propios mayores en orden descendente. */
    public static double[] largestEigenvalues(double[] d, double[] e, int k) {
        int n = d.length;
        double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            double r = (i > 0 ? Math.abs(e[i - 1]) : 0) + (i < n - 1 ? Math.abs(e[i]) : 0);
            lo = Math.min(lo, d[i] - r); hi = Math.max(hi, d[i] + r);
        }
        double[] out = new double[k];
        for (int j = 0; j < k; j++) {
            int t = n - 1 - j;                       // índice ascendente del j-ésimo mayor
            double a = lo, b = hi;
            for (int it = 0; it < 200 && b - a > 1e-15 * Math.max(1, Math.abs(a) + Math.abs(b)); it++) {
                double mid = 0.5 * (a + b);
                if (countBelow(d, e, mid) >= t + 1) b = mid; else a = mid;
            }
            out[j] = 0.5 * (a + b);
        }
        return out;
    }

    /** Vector propio (norma 1) asociado a lambda, por iteración inversa. */
    public static double[] eigenvector(double[] d, double[] e, double lambda, long seed) {
        int n = d.length;
        Random rnd = new Random(seed);
        double[] v = new double[n];
        for (int i = 0; i < n; i++) v[i] = rnd.nextDouble() - 0.5;
        double scale = 0;
        for (double x : d) scale = Math.max(scale, Math.abs(x));
        double shift = lambda + 1e-12 * Math.max(1, scale);
        for (int it = 0; it < 6; it++) {
            v = solveShifted(d, e, shift, v);
            double nr = 0; for (double x : v) nr += x * x;
            nr = Math.sqrt(nr);
            for (int i = 0; i < n; i++) v[i] /= nr;
        }
        return v;
    }

    /** Resuelve (T - shift I) y = b (eliminación gaussiana tridiagonal con pivoteo parcial, estilo dgtsv). */
    static double[] solveShifted(double[] d, double[] e, double shift, double[] b) {
        int n = d.length;
        double[] dl = new double[n - 1], dd = new double[n], du = new double[n - 1], du2 = new double[Math.max(0, n - 2)];
        double[] x = b.clone();
        for (int i = 0; i < n; i++) dd[i] = d[i] - shift;
        for (int i = 0; i < n - 1; i++) { dl[i] = e[i]; du[i] = e[i]; }
        double tiny = 1e-300;
        for (int i = 0; i < n - 1; i++) {
            if (Math.abs(dd[i]) >= Math.abs(dl[i])) {
                if (dd[i] == 0) dd[i] = 1e-30;
                double f = dl[i] / dd[i];
                dd[i + 1] -= f * du[i];
                x[i + 1] -= f * x[i];
                if (i < n - 2) du2[i] = 0;
            } else {
                double f = dd[i] / dl[i];
                dd[i] = dl[i];
                double tmp = dd[i + 1];
                dd[i + 1] = du[i] - f * tmp;
                if (i < n - 2) { du2[i] = du[i + 1]; du[i + 1] = -f * du2[i]; }
                du[i] = tmp;
                double t = x[i]; x[i] = x[i + 1]; x[i + 1] = t - f * x[i + 1];
            }
        }
        if (dd[n - 1] == 0) dd[n - 1] = 1e-30;
        x[n - 1] /= dd[n - 1];
        if (n > 1) x[n - 2] = (x[n - 2] - du[n - 2] * x[n - 1]) / (Math.abs(dd[n - 2]) < tiny ? 1e-30 : dd[n - 2]);
        for (int i = n - 3; i >= 0; i--) x[i] = (x[i] - du[i] * x[i + 1] - du2[i] * x[i + 2]) / (Math.abs(dd[i]) < tiny ? 1e-30 : dd[i]);
        return x;
    }
}
