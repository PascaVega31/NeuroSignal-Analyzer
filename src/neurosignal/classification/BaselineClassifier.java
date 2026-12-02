package neurosignal.classification;

import java.util.List;

/** Clasificador base época a época (Bayes ingenuo gaussiano): ignora el orden temporal. */
public class BaselineClassifier implements EEGClassifier {
    private final GaussianEmissionModel model = new GaussianEmissionModel(5);
    private final FeatureScaler scaler = new FeatureScaler();
    @Override public String name() { return "Base (Bayes gaussiano)"; }
    @Override public void train(List<double[][]> seqs, List<int[]> labels) {
        scaler.fit(seqs);
        List<double[][]> z = new java.util.ArrayList<>();
        for (double[][] s : seqs) z.add(scaler.transform(s));
        model.fit(z, labels);
    }
    @Override public int[] predict(double[][] seq) {
        double[][] z = scaler.transform(seq); double[] lp = model.logPrior(); int[] out = new int[z.length];
        for (int t = 0; t < z.length; t++) {
            int best = 0; double bv = Double.NEGATIVE_INFINITY;
            for (int c = 0; c < 5; c++) { double v = model.logLik(z[t], c) + lp[c]; if (v > bv) { bv = v; best = c; } }
            out[t] = best;
        }
        return out;
    }
}
