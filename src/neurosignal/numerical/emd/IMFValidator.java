package neurosignal.numerical.emd;

/** Comprueba las condiciones de Huang: (1) #extremos y #cruces por cero difieren a lo sumo en 1; (2) media de envolventes ~ 0. */
public final class IMFValidator {
    private IMFValidator() {}

    public record Validation(int extrema, int zeroCrossings, boolean countCondition, double meanEnvelopeRatio) {
        public boolean isIMF(double meanTol) { return countCondition && meanEnvelopeRatio <= meanTol; }
    }

    public static int zeroCrossings(double[] x) {
        int c = 0;
        for (int i = 1; i < x.length; i++) if ((x[i - 1] < 0 && x[i] >= 0) || (x[i - 1] >= 0 && x[i] < 0)) c++;
        return c;
    }

    public static Validation validate(double[] h) {
        int ext = EnvelopeInterpolator.maxima(h).length + EnvelopeInterpolator.minima(h).length;
        int zc = zeroCrossings(h);
        double[][] env = EnvelopeInterpolator.envelopes(h);
        double ratio = 0;
        if (env != null) {
            double m = 0, amp = 0;
            for (int i = 0; i < h.length; i++) { m = Math.max(m, Math.abs(0.5 * (env[0][i] + env[1][i]))); amp = Math.max(amp, Math.abs(h[i])); }
            ratio = amp < 1e-300 ? 0 : m / amp;
        }
        return new Validation(ext, zc, Math.abs(ext - zc) <= 1, ratio);
    }
}
