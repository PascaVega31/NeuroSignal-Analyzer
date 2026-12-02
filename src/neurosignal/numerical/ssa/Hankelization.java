package neurosignal.numerical.ssa;

/** Promedio diagonal (hankelización): convierte una matriz L x K en una serie de longitud N = L + K - 1. */
public final class Hankelization {
    private Hankelization() {}

    public static double[] diagonalAverage(double[][] M) {
        int L = M.length, K = M[0].length, N = L + K - 1;
        double[] g = new double[N];
        for (int s = 0; s < N; s++) {
            int a0 = Math.max(0, s - K + 1), a1 = Math.min(L - 1, s);
            double sum = 0;
            for (int a = a0; a <= a1; a++) sum += M[a][s - a];
            g[s] = sum / (a1 - a0 + 1);
        }
        return g;
    }

    /** Hankelización de la matriz de rango 1 u w^T sin construirla explícitamente. */
    public static double[] diagonalAverageRankOne(double[] u, double[] w) {
        int L = u.length, K = w.length, N = L + K - 1;
        double[] g = new double[N];
        for (int s = 0; s < N; s++) {
            int a0 = Math.max(0, s - K + 1), a1 = Math.min(L - 1, s);
            double sum = 0;
            for (int a = a0; a <= a1; a++) sum += u[a] * w[s - a];
            g[s] = sum / (a1 - a0 + 1);
        }
        return g;
    }
}
