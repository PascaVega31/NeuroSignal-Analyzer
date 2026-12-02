package neurosignal.artifacts;

import neurosignal.util.Stats;

/** z robusto = 0.6745 (x - mediana) / MAD; se marca si la fracción de muestras con |z| > zMax supera maxFraction. */
public class MADDetector implements ArtifactDetector {
    private final double zMax, maxFraction;
    public MADDetector(double zMax, double maxFraction) { this.zMax = zMax; this.maxFraction = maxFraction; }
    @Override public String name() { return "MAD"; }
    @Override public Detection detect(double[] x, double fs) {
        double med = Stats.median(x), mad = Stats.mad(x);
        if (mad < 1e-12) return new Detection(true, 1.0, "MAD nulo");
        int c = 0;
        for (double v : x) if (Math.abs(0.6745 * (v - med) / mad) > zMax) c++;
        double frac = (double) c / x.length;
        return new Detection(frac > maxFraction, frac, String.format("%.2f%% muestras atípicas", 100 * frac));
    }
}
