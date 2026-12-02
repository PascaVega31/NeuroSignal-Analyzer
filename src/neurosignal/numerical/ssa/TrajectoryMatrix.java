package neurosignal.numerical.ssa;

/** Matriz de trayectoria (Hankel) L x K, K = N - L + 1: X[i][j] = x[i+j]. No se almacena explícitamente. */
public final class TrajectoryMatrix {
    private final double[] x;
    private final int L, K;

    public TrajectoryMatrix(double[] x, int L) {
        if (L < 2 || L > x.length / 2 + 1) throw new IllegalArgumentException("Ventana L inválida: " + L + " para N=" + x.length);
        this.x = x; this.L = L; this.K = x.length - L + 1;
    }
    public int rows() { return L; }
    public int cols() { return K; }
    public int length() { return x.length; }
    public double at(int i, int j) { return x[i + j]; }
    public double[] series() { return x; }

    /** Matriz de covarianza de retardos S = X X^T (L x L simétrica). */
    public double[][] lagCovariance() {
        double[][] S = new double[L][L];
        // S[0][j] por suma directa; recurrencia S[i+1][j+1] = S[i][j] - x[i]x[j] + x[i+K]x[j+K]
        for (int j = 0; j < L; j++) { double s = 0; for (int k = 0; k < K; k++) s += x[k] * x[j + k]; S[0][j] = s; S[j][0] = s; }
        for (int i = 0; i < L - 1; i++)
            for (int j = i; j < L - 1; j++) {
                double v = S[i][j] - x[i] * x[j] + x[i + K] * x[j + K];
                S[i + 1][j + 1] = v; S[j + 1][i + 1] = v;
            }
        return S;
    }

    /** w = X^T u  (longitud K). */
    public double[] transposeTimes(double[] u) {
        double[] w = new double[K];
        for (int j = 0; j < K; j++) { double s = 0; for (int i = 0; i < L; i++) s += u[i] * x[i + j]; w[j] = s; }
        return w;
    }
}
