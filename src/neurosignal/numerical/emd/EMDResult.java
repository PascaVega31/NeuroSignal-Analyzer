package neurosignal.numerical.emd;

import neurosignal.numerical.common.NumericalResult;
import neurosignal.util.FFT;
import neurosignal.util.Stats;

import java.util.*;

/** Componentes IMF, residuo y diagnósticos. x(t) = sum IMF_i(t) + r_n(t). */
public class EMDResult implements NumericalResult {
    private final double[] original, residue;
    private final double[][] imfs;
    private final int[] siftIterations;
    private final boolean[] converged;
    private final double fs;

    public EMDResult(double[] original, double[][] imfs, double[] residue, int[] it, boolean[] conv, double fs) {
        this.original = original; this.imfs = imfs; this.residue = residue; this.siftIterations = it; this.converged = conv; this.fs = fs;
    }
    public double[] getOriginal() { return original; }
    public double[][] getImfs() { return imfs; }
    public double[] getResidue() { return residue; }
    public int[] getSiftIterations() { return siftIterations; }
    public boolean[] getConverged() { return converged; }
    public int numImfs() { return imfs.length; }

    public double[] reconstruct() {
        double[] r = residue.clone();
        for (double[] imf : imfs) for (int i = 0; i < r.length; i++) r[i] += imf[i];
        return r;
    }
    /** E_r = ||x - x_hat||_2 / ||x||_2 */
    public double reconstructionError() { return Stats.relativeError(original, reconstruct()); }

    /** Índice de ortogonalidad de Huang: sum_{i != j} |<c_i,c_j>| / ||x||^2 (incluye el residuo). */
    public double orthogonalityIndex() {
        List<double[]> c = new ArrayList<>(Arrays.asList(imfs)); c.add(residue);
        double s = 0;
        for (int i = 0; i < c.size(); i++) for (int j = i + 1; j < c.size(); j++) s += Math.abs(Stats.dot(c.get(i), c.get(j)));
        double e = Stats.energy(original);
        return e < 1e-300 ? 0 : 2 * s / e;
    }

    /** Frecuencia dominante (Hz) de cada IMF mediante el pico del espectro de potencia. */
    public double[] dominantFrequencies() {
        double[] f = new double[imfs.length];
        for (int k = 0; k < imfs.length; k++) {
            int nfft = FFT.nextPow2(imfs[k].length * 2);
            double[] p = FFT.powerSpectrum(Stats.mean(imfs[k]) == 0 ? imfs[k] : center(imfs[k]), nfft);
            int best = 1; for (int i = 2; i < p.length; i++) if (p[i] > p[best]) best = i;
            f[k] = best * fs / nfft;
        }
        return f;
    }
    private static double[] center(double[] x) { double m = Stats.mean(x); double[] y = new double[x.length]; for (int i = 0; i < x.length; i++) y[i] = x[i] - m; return y; }

    /** Energía relativa de cada IMF (último elemento = residuo). */
    public double[] energyFractions() {
        double[] e = new double[imfs.length + 1]; double tot = 0;
        for (int i = 0; i < imfs.length; i++) { e[i] = Stats.energy(imfs[i]); tot += e[i]; }
        e[imfs.length] = Stats.energy(residue); tot += e[imfs.length];
        if (tot > 0) for (int i = 0; i < e.length; i++) e[i] /= tot;
        return e;
    }

    @Override public String getMethodName() { return "EMD"; }
    @Override public Map<String, Double> summary() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("n_imf", (double) imfs.length);
        m.put("reconstruction_error", reconstructionError());
        m.put("orthogonality_index", orthogonalityIndex());
        int tot = 0; for (int i : siftIterations) tot += i;
        m.put("total_sift_iterations", (double) tot);
        return m;
    }
}
