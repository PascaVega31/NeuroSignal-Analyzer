package neurosignal.classification;

import java.util.List;

/** Emisiones gaussianas de covarianza diagonal por estado. */
public class GaussianEmissionModel {
    private final int nStates; private double[][] mean, var; private double[] logPrior;
    public GaussianEmissionModel(int nStates) { this.nStates = nStates; }

    public void fit(List<double[][]> X, List<int[]> y) {
        int d = X.get(0)[0].length;
        mean = new double[nStates][d]; var = new double[nStates][d]; logPrior = new double[nStates];
        double[] cnt = new double[nStates]; double total = 0;
        for (int s = 0; s < X.size(); s++) for (int i = 0; i < X.get(s).length; i++) {
            int c = y.get(s)[i]; if (c < 0) continue;
            cnt[c]++; total++; for (int j = 0; j < d; j++) mean[c][j] += X.get(s)[i][j];
        }
        for (int c = 0; c < nStates; c++) if (cnt[c] > 0) for (int j = 0; j < d; j++) mean[c][j] /= cnt[c];
        for (int s = 0; s < X.size(); s++) for (int i = 0; i < X.get(s).length; i++) {
            int c = y.get(s)[i]; if (c < 0) continue;
            for (int j = 0; j < d; j++) { double t = X.get(s)[i][j] - mean[c][j]; var[c][j] += t * t; }
        }
        for (int c = 0; c < nStates; c++) {
            for (int j = 0; j < d; j++) var[c][j] = cnt[c] > 1 ? Math.max(var[c][j] / cnt[c], 1e-3) : 1.0;
            logPrior[c] = Math.log((cnt[c] + 1) / (total + nStates));
        }
    }
    public double logLik(double[] x, int c) {
        double s = 0;
        for (int j = 0; j < x.length; j++) { double t = x[j] - mean[c][j]; s += -0.5 * (Math.log(2 * Math.PI * var[c][j]) + t * t / var[c][j]); }
        return s;
    }
    public double[][] logObservationMatrix(double[][] seq) {
        double[][] b = new double[seq.length][nStates];
        for (int t = 0; t < seq.length; t++) for (int c = 0; c < nStates; c++) b[t][c] = logLik(seq[t], c);
        return b;
    }
    public double[] logPrior() { return logPrior; }
    public int states() { return nStates; }
}
