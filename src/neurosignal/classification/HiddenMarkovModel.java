package neurosignal.classification;

import java.util.*;

/** HMM de 5 estados {W,N1,N2,N3,REM}, entrenamiento supervisado (conteos + suavizado de Laplace). */
public class HiddenMarkovModel implements EEGClassifier {
    private final int S = 5;
    private double[] logPi; private double[][] logA;
    private final GaussianEmissionModel emis = new GaussianEmissionModel(5);
    private final FeatureScaler scaler = new FeatureScaler();
    private final double laplace;
    public HiddenMarkovModel(double laplace) { this.laplace = laplace; }
    public HiddenMarkovModel() { this(1.0); }
    @Override public String name() { return "HMM + Viterbi"; }

    @Override public void train(List<double[][]> seqs, List<int[]> labels) {
        scaler.fit(seqs);
        List<double[][]> z = new ArrayList<>();
        for (double[][] s : seqs) z.add(scaler.transform(s));
        emis.fit(z, labels);
        double[] pi = new double[S]; double[][] A = new double[S][S];
        Arrays.fill(pi, laplace);
        for (double[] r : A) Arrays.fill(r, laplace);
        for (int[] y : labels) {
            if (y.length == 0) continue;
            if (y[0] >= 0) pi[y[0]]++;
            for (int t = 1; t < y.length; t++) if (y[t - 1] >= 0 && y[t] >= 0) A[y[t - 1]][y[t]]++;
        }
        logPi = normLog(pi); logA = new double[S][];
        for (int i = 0; i < S; i++) logA[i] = normLog(A[i]);
    }
    private static double[] normLog(double[] v) { double s = 0; for (double x : v) s += x; double[] o = new double[v.length]; for (int i = 0; i < v.length; i++) o[i] = Math.log(v[i] / s); return o; }

    @Override public int[] predict(double[][] seq) {
        return Viterbi.decode(logPi, logA, emis.logObservationMatrix(scaler.transform(seq))).path();
    }

    public double[][] transitionMatrix() { double[][] a = new double[S][S]; for (int i = 0; i < S; i++) for (int j = 0; j < S; j++) a[i][j] = Math.exp(logA[i][j]); return a; }

    /** Probabilidades posteriores P(S_t | O) mediante forward-backward (decodificación suavizada alternativa). */
    public double[][] posteriors(double[][] seq) {
        double[][] lb = emis.logObservationMatrix(scaler.transform(seq)); int T = lb.length;
        double[][] a = new double[T][S], b = new double[T][S], g = new double[T][S];
        for (int t = 0; t < T; t++) {
            double mx = Double.NEGATIVE_INFINITY; for (double v : lb[t]) mx = Math.max(mx, v);
            for (int s = 0; s < S; s++) lb[t][s] = Math.exp(lb[t][s] - mx);   // escala por época (no cambia posteriores)
        }
        double[][] A = transitionMatrix();
        for (int s = 0; s < S; s++) a[0][s] = Math.exp(logPi[s]) * lb[0][s];
        norm(a[0]);
        for (int t = 1; t < T; t++) { for (int j = 0; j < S; j++) { double s = 0; for (int i = 0; i < S; i++) s += a[t - 1][i] * A[i][j]; a[t][j] = s * lb[t][j]; } norm(a[t]); }
        Arrays.fill(b[T - 1], 1);
        for (int t = T - 2; t >= 0; t--) { for (int i = 0; i < S; i++) { double s = 0; for (int j = 0; j < S; j++) s += A[i][j] * lb[t + 1][j] * b[t + 1][j]; b[t][i] = s; } norm(b[t]); }
        for (int t = 0; t < T; t++) { for (int s = 0; s < S; s++) g[t][s] = a[t][s] * b[t][s]; norm(g[t]); }
        return g;
    }
    private static void norm(double[] v) { double s = 0; for (double x : v) s += x; if (s > 0) for (int i = 0; i < v.length; i++) v[i] /= s; }
}
