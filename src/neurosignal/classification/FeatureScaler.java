package neurosignal.classification;

import java.util.List;

/** Estandarización z con estadísticos del conjunto de entrenamiento. */
public class FeatureScaler {
    private double[] mean, std;
    public void fit(List<double[][]> seqs) {
        int d = seqs.get(0)[0].length; mean = new double[d]; std = new double[d]; long n = 0;
        for (double[][] s : seqs) for (double[] x : s) { n++; for (int j = 0; j < d; j++) mean[j] += x[j]; }
        for (int j = 0; j < d; j++) mean[j] /= Math.max(1, n);
        for (double[][] s : seqs) for (double[] x : s) for (int j = 0; j < d; j++) std[j] += (x[j] - mean[j]) * (x[j] - mean[j]);
        for (int j = 0; j < d; j++) { std[j] = Math.sqrt(std[j] / Math.max(1, n)); if (std[j] < 1e-9) std[j] = 1; }
    }
    public double[][] transform(double[][] s) {
        double[][] o = new double[s.length][];
        for (int i = 0; i < s.length; i++) { o[i] = new double[s[i].length]; for (int j = 0; j < o[i].length; j++) o[i][j] = (s[i][j] - mean[j]) / std[j]; }
        return o;
    }
}
