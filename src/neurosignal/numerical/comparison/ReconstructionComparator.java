package neurosignal.numerical.comparison;

import neurosignal.numerical.common.ConvergenceCriteria;
import neurosignal.numerical.emd.*;
import neurosignal.numerical.ssa.*;
import neurosignal.util.Stats;

import java.util.*;

/** Experimento 1: EMD vs SSA sobre la misma señal (reconstrucción, componentes, contenido frecuencial, tiempo, memoria). */
public final class ReconstructionComparator {
    private ReconstructionComparator() {}

    public static ComparisonResult compare(double[] x, double fs, ConvergenceCriteria cc, int ssaL, int ssaMaxComp) {
        EMD emd = new EMD(cc, fs); EMDResult er = emd.execute(x);
        SSA ssa = new SSA(ssaL, ssaMaxComp, 0.99, fs); SSAResult sr = ssa.execute(x);

        // número de componentes que acumulan 99 % de energía (EMD: IMF + residuo ordenados por energía)
        double[] ef = er.energyFractions(); double[] sorted = ef.clone(); Arrays.sort(sorted);
        double acc = 0; int emdK = 0;
        for (int i = sorted.length - 1; i >= 0 && acc < 0.99; i--) { acc += sorted[i]; emdK++; }
        int ssaK = sr.componentsForEnergy(0.99);
        double ssaErrK = sr.reconstructionError(java.util.stream.IntStream.range(0, ssaK).toArray());
        double ssaErrAll = sr.reconstructionError(java.util.stream.IntStream.range(0, sr.computedComponents()).toArray());

        double[] ed = er.dominantFrequencies(); double[] sd = sr.getDominantFrequencies();
        String emdF = fmtFreqs(ed, 4), ssaF = fmtFreqs(sd, 4);

        ComparisonResult r = new ComparisonResult("Descomposición: EMD vs. SSA", "Criterio", "EMD", "SSA");
        r.row("Componentes obtenidos", String.valueOf(er.numImfs()) + " IMF + residuo", sr.computedComponents() + " (de L=" + ssaL + ")");
        r.row("Componentes p/ 99 % energía", String.valueOf(emdK), String.valueOf(ssaK));
        r.row("Error de reconstrucción (todos)", String.format("%.2e", er.reconstructionError()), String.format("%.2e", ssaErrAll));
        r.row("Error con comp. al 99 % energía", String.format("%.2e", er.reconstructionError()), String.format("%.2e", ssaErrK));
        r.row("Frecuencias dominantes (Hz)", emdF, ssaF);
        r.row("Iteraciones", er.getSiftIterations().length == 0 ? "0" : String.valueOf(emd.getMetrics().getIterations()) + " (sifting)", ssa.getMetrics().getIterations() + " (barridos Jacobi)");
        r.row("Tiempo (ms)", String.format("%.2f", emd.getMetrics().getExecutionTimeMs()), String.format("%.2f", ssa.getMetrics().getExecutionTimeMs()));
        r.row("Memoria asignada (KB)", String.format("%.0f", emd.getMetrics().getMemoryUsedBytes() / 1024.0), String.format("%.0f", ssa.getMetrics().getMemoryUsedBytes() / 1024.0));
        r.row("Ortogonalidad", String.format("IO = %.3f", er.orthogonalityIndex()), String.format("max|w-corr| = %.3f", maxOffDiag(sr.wCorrelation(Math.min(10, sr.computedComponents())))));
        r.value("emd_time_ms", emd.getMetrics().getExecutionTimeMs()).value("ssa_time_ms", ssa.getMetrics().getExecutionTimeMs());
        r.value("emd_mem_kb", emd.getMetrics().getMemoryUsedBytes() / 1024.0).value("ssa_mem_kb", ssa.getMetrics().getMemoryUsedBytes() / 1024.0);
        r.value("emd_err", er.reconstructionError()).value("ssa_err_99", ssaErrK).value("ssa_err_all", ssaErrAll);
        r.value("emd_components_99", emdK).value("ssa_components_99", ssaK);
        r.note("EMD reconstruye exactamente por construcción (el residuo absorbe todo lo no extraído); SSA con pocas componentes es una reconstrucción de rango reducido (filtrado).");
        r.note("Speedup T_EMD / T_SSA = " + String.format("%.2f", emd.getMetrics().getExecutionTimeMs() / Math.max(1e-9, ssa.getMetrics().getExecutionTimeMs())) + " (métodos de naturaleza distinta: indicativo).");
        return r;
    }

    /** Recuperación de componentes de verdad conocida: correlación del mejor componente con cada tono. */
    public static ComparisonResult groundTruth(double[] x, double fs, double[] truthFreqs, double[][] truth, int ssaL) {
        EMDResult er = new EMD(fs).execute(x);
        SSAResult sr = new SSA(ssaL, 30, 0.99, fs).execute(x);
        ComparisonResult r = new ComparisonResult("Recuperación de componentes conocidos", "Componente", "EMD |corr|", "SSA |corr|");
        for (int j = 0; j < truth.length; j++) {
            double best = 0;
            for (double[] imf : er.getImfs()) best = Math.max(best, Math.abs(Stats.correlation(imf, truth[j])));
            List<Integer> idx = new ArrayList<>();
            for (int k = 0; k < sr.computedComponents(); k++) if (Math.abs(sr.getDominantFrequencies()[k] - truthFreqs[j]) < 0.6) idx.add(k);
            double sc = idx.isEmpty() ? 0 : Math.abs(Stats.correlation(sr.reconstruct(idx.stream().mapToInt(Integer::intValue).toArray()), truth[j]));
            r.row(String.format("%.1f Hz", truthFreqs[j]), String.format("%.4f", best), String.format("%.4f", sc));
            r.value("emd_corr_" + j, best).value("ssa_corr_" + j, sc);
        }
        return r;
    }

    private static double maxOffDiag(double[][] w) { double m = 0; for (int i = 0; i < w.length; i++) for (int j = 0; j < w.length; j++) if (i != j) m = Math.max(m, Math.abs(w[i][j])); return m; }
    private static String fmtFreqs(double[] f, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(n, f.length); i++) { if (i > 0) sb.append(", "); sb.append(String.format("%.1f", f[i])); }
        return sb.toString();
    }
}
