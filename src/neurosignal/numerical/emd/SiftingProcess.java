package neurosignal.numerical.emd;

import neurosignal.numerical.common.ConvergenceCriteria;

/** Extrae una IMF mediante sifting iterativo con criterio de parada SD (desviación estándar de Huang). */
public final class SiftingProcess {
    public record SiftResult(double[] imf, int iterations, boolean converged, double finalSD) {}
    private SiftingProcess() {}

    public static SiftResult extract(double[] x, ConvergenceCriteria cc) {
        double[] h = x.clone();
        double sd = Double.NaN; boolean conv = false; int it = 0;
        for (it = 1; it <= cc.maxIterations(); it++) {
            double[][] env = EnvelopeInterpolator.envelopes(h);
            if (env == null) { conv = true; break; }
            double[] nh = new double[h.length];
            double num = 0, den = 0;
            for (int i = 0; i < h.length; i++) {
                nh[i] = h[i] - 0.5 * (env[0][i] + env[1][i]);
                double d = h[i] - nh[i];
                num += d * d; den += h[i] * h[i];
            }
            sd = den < 1e-300 ? 0 : num / den;
            h = nh;
            if (sd < cc.tolerance()) { conv = true; break; }
        }
        return new SiftResult(h, Math.min(it, cc.maxIterations()), conv, sd);
    }
}
