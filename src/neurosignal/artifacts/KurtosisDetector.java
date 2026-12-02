package neurosignal.artifacts;

import neurosignal.util.Stats;

/** Curtosis en exceso elevada: picos/transitorios extremos. */
public class KurtosisDetector implements ArtifactDetector {
    private final double threshold;
    public KurtosisDetector(double threshold) { this.threshold = threshold; }
    @Override public String name() { return "Curtosis"; }
    @Override public Detection detect(double[] x, double fs) {
        double k = Stats.excessKurtosis(x);
        return new Detection(k > threshold, k, String.format("kurt=%.1f", k));
    }
}
