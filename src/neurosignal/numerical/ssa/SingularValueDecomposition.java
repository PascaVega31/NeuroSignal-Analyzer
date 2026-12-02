package neurosignal.numerical.ssa;

import java.util.Arrays;

/**
 * SVD de la matriz de trayectoria X = U Sigma V^T, calculada con el método de Jacobi cíclico sobre S = X X^T
 * (valores propios de S = sigma^2). Implementación propia: no depende de ninguna librería de álgebra lineal.
 */
public final class SingularValueDecomposition {
    private final double[] sigma;
    private final double[][] U;          // U[k] = k-ésimo vector singular izquierdo (longitud L)
    private final TrajectoryMatrix X;
    private final int sweeps;

    private SingularValueDecomposition(double[] sigma, double[][] U, TrajectoryMatrix X, int sweeps) {
        this.sigma = sigma; this.U = U; this.X = X; this.sweeps = sweeps;
    }
    public double[] singularValues() { return sigma; }
    public double[] leftVector(int k) { return U[k]; }
    public int rank() { return sigma.length; }
    public int jacobiSweeps() { return sweeps; }

    /** V_k = X^T U_k / sigma_k (longitud K). */
    public double[] rightVector(int k) {
        double[] w = X.transposeTimes(U[k]);
        double s = sigma[k] < 1e-300 ? 1 : sigma[k];
        for (int j = 0; j < w.length; j++) w[j] /= s;
        return w;
    }

    public static SingularValueDecomposition of(TrajectoryMatrix X) {
        double[][] S = X.lagCovariance();
        int n = S.length;
        double[][] V = new double[n][n];
        for (int i = 0; i < n; i++) V[i][i] = 1;
        double fro = 0;
        for (double[] r : S) for (double v : r) fro += v * v;
        int sweep = 0;
        for (; sweep < 60; sweep++) {
            double off = 0;
            for (int p = 0; p < n; p++) for (int q = p + 1; q < n; q++) off += S[p][q] * S[p][q];
            if (off <= 1e-26 * fro) break;
            for (int p = 0; p < n - 1; p++)
                for (int q = p + 1; q < n; q++) {
                    double apq = S[p][q];
                    if (Math.abs(apq) < 1e-300) continue;
                    double theta = (S[q][q] - S[p][p]) / (2 * apq);
                    double t = Math.signum(theta == 0 ? 1 : theta) / (Math.abs(theta) + Math.sqrt(theta * theta + 1));
                    double c = 1 / Math.sqrt(t * t + 1), s = t * c;
                    for (int k = 0; k < n; k++) {
                        double akp = S[k][p], akq = S[k][q];
                        S[k][p] = c * akp - s * akq; S[k][q] = s * akp + c * akq;
                    }
                    for (int k = 0; k < n; k++) {
                        double apk = S[p][k], aqk = S[q][k];
                        S[p][k] = c * apk - s * aqk; S[q][k] = s * apk + c * aqk;
                    }
                    for (int k = 0; k < n; k++) {
                        double vkp = V[k][p], vkq = V[k][q];
                        V[k][p] = c * vkp - s * vkq; V[k][q] = s * vkp + c * vkq;
                    }
                }
        }
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        final double[][] Sf = S;
        Arrays.sort(order, (a, b) -> Double.compare(Sf[b][b], Sf[a][a]));
        double[] sig = new double[n];
        double[][] U = new double[n][n];
        for (int k = 0; k < n; k++) {
            int c = order[k];
            sig[k] = Math.sqrt(Math.max(0, S[c][c]));
            for (int i = 0; i < n; i++) U[k][i] = V[i][c];
        }
        return new SingularValueDecomposition(sig, U, X, sweep);
    }
}
