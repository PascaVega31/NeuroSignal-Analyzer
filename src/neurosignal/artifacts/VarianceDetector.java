package neurosignal.artifacts;

import neurosignal.util.Stats;

import java.util.List;

/** Varianza anormal respecto al registro: z robusto de log10(varianza) sobre el umbral. */
public class VarianceDetector implements ArtifactDetector {
    private final double zThreshold;
    private double med = Double.NaN, scale = 1;
    public VarianceDetector(double zThreshold) { this.zThreshold = zThreshold; }
    @Override public String name() { return "Varianza"; }
    @Override public void calibrate(List<double[]> epochs) {
        double[] lv = new double[epochs.size()];
        for (int i = 0; i < lv.length; i++) lv[i] = Math.log10(Stats.variance(epochs.get(i)) + 1e-12);
        med = Stats.median(lv);
        scale = Math.max(1e-3, Stats.mad(lv) / 0.6745);
    }
    @Override public Detection detect(double[] x, double fs) {
        if (Double.isNaN(med)) return new Detection(false, 0, "sin calibrar");
        double z = (Math.log10(Stats.variance(x) + 1e-12) - med) / scale;
        return new Detection(Math.abs(z) > zThreshold && z > 0, z, String.format("z=%.1f", z));
    }
}
