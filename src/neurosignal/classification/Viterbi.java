package neurosignal.classification;

/** Algoritmo de Viterbi (programación dinámica, espacio logarítmico): S* = argmax_S P(S | O). Coste O(T S^2). */
public final class Viterbi {
    public record Result(int[] path, double logProbability) {}
    private Viterbi() {}

    public static Result decode(double[] logPi, double[][] logA, double[][] logB) {
        int T = logB.length, S = logPi.length;
        if (T == 0) return new Result(new int[0], 0);
        double[][] delta = new double[T][S]; int[][] psi = new int[T][S];
        for (int s = 0; s < S; s++) delta[0][s] = logPi[s] + logB[0][s];
        for (int t = 1; t < T; t++)
            for (int j = 0; j < S; j++) {
                double best = Double.NEGATIVE_INFINITY; int arg = 0;
                for (int i = 0; i < S; i++) { double v = delta[t - 1][i] + logA[i][j]; if (v > best) { best = v; arg = i; } }
                delta[t][j] = best + logB[t][j]; psi[t][j] = arg;
            }
        int[] path = new int[T]; double bv = Double.NEGATIVE_INFINITY;
        for (int s = 0; s < S; s++) if (delta[T - 1][s] > bv) { bv = delta[T - 1][s]; path[T - 1] = s; }
        for (int t = T - 2; t >= 0; t--) path[t] = psi[t + 1][path[t + 1]];
        return new Result(path, bv);
    }
}
