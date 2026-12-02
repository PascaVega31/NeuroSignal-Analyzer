package neurosignal.numerical.comparison;

import neurosignal.analysis.BandPowerAnalyzer;
import neurosignal.model.FrequencyBand;
import neurosignal.numerical.common.ConvergenceCriteria;
import neurosignal.numerical.integration.*;
import neurosignal.numerical.multitaper.*;

import java.util.List;
import java.util.function.DoubleUnaryOperator;

/** Fachada de los tres experimentos de comparación (mismos datos y parámetros controlados). */
public final class MethodComparator {
    private MethodComparator() {}

    public static ComparisonResult decomposition(double[] x, double fs, ConvergenceCriteria cc, int ssaL, int ssaMax) {
        return ReconstructionComparator.compare(x, fs, cc, ssaL, ssaMax);
    }
    public static ComparisonResult spectral(List<double[]> epochs, double fs, double nw, int k) {
        return SpectralComparator.compare(epochs, fs, nw, k);
    }

    /** Simpson vs trapecio: (a) funciones de integral analítica conocida; (b) potencia de bandas de una PSD real frente a una referencia fina. */
    public static ComparisonResult integration(double[] epoch, double fs, double nw, int k) {
        SimpsonIntegrator si = new SimpsonIntegrator(); TrapezoidIntegrator tr = new TrapezoidIntegrator();
        ComparisonResult r = new ComparisonResult("Integración: Simpson vs. Trapecio", "Caso", "Exacto / referencia", "Simpson (error)", "Trapecio (error)");
        Object[][] cases = {
                {"∫ sin x, [0, pi], n=10", (DoubleUnaryOperator) Math::sin, 0.0, Math.PI, 2.0, 10},
                {"∫ e^x, [0, 1], n=10", (DoubleUnaryOperator) Math::exp, 0.0, 1.0, Math.E - 1, 10},
                {"∫ x^3, [0, 2], n=4", (DoubleUnaryOperator) (x -> x * x * x), 0.0, 2.0, 4.0, 4},
                {"∫ 1/(1+x^2), [0, 1], n=11 (impar)", (DoubleUnaryOperator) (x -> 1 / (1 + x * x)), 0.0, 1.0, Math.PI / 4, 11}};
        double sumS = 0, sumT = 0;
        for (Object[] c : cases) {
            DoubleUnaryOperator f = (DoubleUnaryOperator) c[1];
            double exact = (double) c[4]; int n = (int) c[5];
            double s = si.integrate(f, (double) c[2], (double) c[3], n).value(), t = tr.integrate(f, (double) c[2], (double) c[3], n).value();
            r.row(ascii((String) c[0]), String.format("%.8f", exact), String.format("%.3e", Math.abs(s - exact)), String.format("%.3e", Math.abs(t - exact)));
            sumS += Math.abs(s - exact); sumT += Math.abs(t - exact);
        }
        r.value("analytic_err_simpson", sumS / cases.length).value("analytic_err_trap", sumT / cases.length);
        MultitaperResult mt = new Multitaper(fs, nw, k).execute(epoch);
        double[] f = mt.freqs(), p = mt.psd();
        double dS = 0, dT = 0;
        for (FrequencyBand b : FrequencyBand.values()) {
            double ref = BandPowerAnalyzer.bandPower(f, p, b.lo(), b.hi(), si, 32);
            double s = BandPowerAnalyzer.bandPower(f, p, b.lo(), b.hi(), si, 1), t = BandPowerAnalyzer.bandPower(f, p, b.lo(), b.hi(), tr, 1);
            double es = Math.abs(s - ref) / Math.max(ref, 1e-30), et = Math.abs(t - ref) / Math.max(ref, 1e-30);
            r.row("Potencia banda " + b.label() + " (rejilla ×1)", String.format("%.4e", ref), String.format("%.2e (rel)", es), String.format("%.2e (rel)", et));
            dS += es; dT += et;
        }
        r.value("band_relerr_simpson", dS / 5).value("band_relerr_trap", dT / 5);
        r.note("Referencia de bandas: Simpson sobre el spline de la PSD con rejilla 32 veces más fina. Simpson es exacta para polinomios de grado <= 3 y de orden O(h^4); el trapecio es O(h^2).");
        return r;
    }
    private static String ascii(String s) { return s.replace("∫", "Int").replace("π", "pi"); }
}
