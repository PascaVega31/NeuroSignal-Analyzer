package neurosignal.artifacts;

import neurosignal.util.Stats;

/** Amplitud excesiva (pico absoluto sobre el umbral) o señal plana. */
public class AmplitudeDetector implements ArtifactDetector {
    private final double maxAbsUv, flatStdUv;
    public AmplitudeDetector(double maxAbsUv, double flatStdUv) { this.maxAbsUv = maxAbsUv; this.flatStdUv = flatStdUv; }
    @Override public String name() { return "Amplitud"; }
    @Override public Detection detect(double[] x, double fs) {
        double m = Math.max(Math.abs(Stats.max(x)), Math.abs(Stats.min(x)));
        double sd = Stats.std(x);
        if (m > maxAbsUv) return new Detection(true, m, String.format("pico %.0f > %.0f", m, maxAbsUv));
        if (sd < flatStdUv) return new Detection(true, sd, "señal plana");
        return new Detection(false, m, "");
    }
}
