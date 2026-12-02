package neurosignal.numerical.ssa;

import neurosignal.numerical.common.NumericalResult;
import neurosignal.util.Stats;

import java.util.*;

/** Resultado de SSA: valores singulares, componentes elementales y reconstrucciones por grupo. */
public class SSAResult implements NumericalResult {
    private final double[] original, sigma;
    private final double[][] elementary;       // componentes elementales reconstruidas (primeras r)
    private final List<ComponentGrouping.Group> groups;
    private final int windowLength;
    private final double fs;
    private final double[] dominantFreq;

    public SSAResult(double[] original, double[] sigma, double[][] elementary, List<ComponentGrouping.Group> groups, int L, double fs, double[] dominantFreq) {
        this.original = original; this.sigma = sigma; this.elementary = elementary; this.groups = groups;
        this.windowLength = L; this.fs = fs; this.dominantFreq = dominantFreq;
    }
    public double[] getOriginal() { return original; }
    public double[] getSingularValues() { return sigma; }
    public double[][] getElementaryComponents() { return elementary; }
    public List<ComponentGrouping.Group> getGroups() { return groups; }
    public int getWindowLength() { return windowLength; }
    public double[] getDominantFrequencies() { return dominantFreq; }
    public int computedComponents() { return elementary.length; }

    public double[] reconstruct(int[] indices) {
        double[] r = new double[original.length];
        for (int k : indices) if (k < elementary.length) for (int i = 0; i < r.length; i++) r[i] += elementary[k][i];
        return r;
    }
    public double[] reconstructFirst(int count) {
        int[] idx = new int[Math.min(count, elementary.length)];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        return reconstruct(idx);
    }
    public double reconstructionError(int[] indices) { return Stats.relativeError(original, reconstruct(indices)); }

    /** Fracción de energía (varianza) explicada por cada valor singular. */
    public double[] explainedVariance() {
        double tot = 0; for (double s : sigma) tot += s * s;
        double[] e = new double[sigma.length];
        for (int i = 0; i < e.length; i++) e[i] = tot == 0 ? 0 : sigma[i] * sigma[i] / tot;
        return e;
    }

    /** Matriz de correlación ponderada (w-correlation) entre las primeras m componentes elementales. */
    public double[][] wCorrelation(int m) {
        m = Math.min(m, elementary.length);
        int N = original.length, L = windowLength, K = N - L + 1;
        int Ls = Math.min(L, K), Ks = Math.max(L, K);
        double[] w = new double[N];
        for (int i = 0; i < N; i++) w[i] = i < Ls ? i + 1 : (i <= Ks - 1 ? Ls : N - i);
        double[] nrm = new double[m];
        for (int a = 0; a < m; a++) { double s = 0; for (int i = 0; i < N; i++) s += w[i] * elementary[a][i] * elementary[a][i]; nrm[a] = Math.sqrt(s); }
        double[][] W = new double[m][m];
        for (int a = 0; a < m; a++) for (int b = 0; b < m; b++) {
            double s = 0; for (int i = 0; i < N; i++) s += w[i] * elementary[a][i] * elementary[b][i];
            W[a][b] = (nrm[a] * nrm[b]) < 1e-300 ? 0 : s / (nrm[a] * nrm[b]);
        }
        return W;
    }

    /** Número mínimo de componentes necesarios para acumular la fracción de energía indicada. */
    public int componentsForEnergy(double fraction) {
        double[] e = explainedVariance(); double acc = 0;
        for (int i = 0; i < e.length; i++) { acc += e[i]; if (acc >= fraction) return i + 1; }
        return e.length;
    }

    @Override public String getMethodName() { return "SSA"; }
    @Override public Map<String, Double> summary() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("window_L", (double) windowLength);
        m.put("components_computed", (double) elementary.length);
        m.put("components_for_99pct", (double) componentsForEnergy(0.99));
        m.put("reconstruction_error_all", reconstructionError(java.util.stream.IntStream.range(0, elementary.length).toArray()));
        return m;
    }
}
