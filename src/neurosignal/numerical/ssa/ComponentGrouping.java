package neurosignal.numerical.ssa;

import neurosignal.util.FFT;

import java.util.*;

/** Estrategias de agrupamiento de componentes SSA. */
public final class ComponentGrouping {
    public record Group(String name, int[] indices) {}
    private ComponentGrouping() {}

    /** Grupo "señal" = menor número de componentes que acumula la fracción de energía dada; el resto = "ruido". */
    public static List<Group> byCumulativeEnergy(double[] sigma, double fraction) {
        double tot = 0; for (double s : sigma) tot += s * s;
        double acc = 0; int r = 0;
        while (r < sigma.length && acc < fraction * tot) { acc += sigma[r] * sigma[r]; r++; }
        r = Math.max(1, r);
        int[] sig = new int[r], noise = new int[sigma.length - r];
        for (int i = 0; i < r; i++) sig[i] = i;
        for (int i = r; i < sigma.length; i++) noise[i - r] = i;
        List<Group> g = new ArrayList<>();
        g.add(new Group("señal (" + (int) Math.round(fraction * 100) + "% energía)", sig));
        if (noise.length > 0) g.add(new Group("ruido", noise));
        return g;
    }

    /** Frecuencia dominante (Hz) del vector propio izquierdo k. */
    public static double dominantFrequency(double[] u, double fs) {
        int nfft = FFT.nextPow2(Math.max(512, u.length * 8));
        double mean = 0; for (double v : u) mean += v; mean /= u.length;
        double[] c = new double[u.length];
        for (int i = 0; i < u.length; i++) c[i] = u[i] - mean;
        double[] p = FFT.powerSpectrum(c, nfft);
        int best = 0; for (int i = 1; i < p.length; i++) if (p[i] > p[best]) best = i;
        return best * fs / nfft;
    }

    /** Agrupa los primeros maxComp componentes por la banda (límites en Hz) de su frecuencia dominante. */
    public static List<Group> byFrequencyBands(SingularValueDecomposition svd, double fs, int maxComp, double[] edges, String[] names) {
        int nb = names.length;
        List<List<Integer>> lists = new ArrayList<>();
        for (int i = 0; i < nb; i++) lists.add(new ArrayList<>());
        for (int k = 0; k < Math.min(maxComp, svd.rank()); k++) {
            double f = dominantFrequency(svd.leftVector(k), fs);
            for (int b = 0; b < nb; b++) if (f >= edges[b] && f < edges[b + 1]) { lists.get(b).add(k); break; }
        }
        List<Group> out = new ArrayList<>();
        for (int b = 0; b < nb; b++) out.add(new Group(names[b], lists.get(b).stream().mapToInt(Integer::intValue).toArray()));
        return out;
    }
}
