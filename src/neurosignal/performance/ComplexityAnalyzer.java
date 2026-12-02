package neurosignal.performance;

import neurosignal.util.Stats;

import java.util.function.IntFunction;
import java.util.function.IntToDoubleFunction;

/** Escalabilidad empírica: ajusta t ~ c N^p en escala log-log (p = exponente). */
public final class ComplexityAnalyzer {
    public record Scaling(String name, int[] sizes, double[] timesMs, double exponent, double r2) {}
    private ComplexityAnalyzer() {}

    /** @param timer devuelve el tiempo (ms) de la mediana de varias ejecuciones para el tamaño dado. */
    public static Scaling analyze(String name, int[] sizes, IntToDoubleFunction timer) {
        double[] t = new double[sizes.length], lx = new double[sizes.length], ly = new double[sizes.length];
        for (int i = 0; i < sizes.length; i++) { t[i] = timer.applyAsDouble(sizes[i]); lx[i] = Math.log(sizes[i]); ly[i] = Math.log(Math.max(t[i], 1e-6)); }
        double[] fit = Stats.linearFit(lx, ly);
        return new Scaling(name, sizes, t, fit[1], fit[2]);
    }
}
