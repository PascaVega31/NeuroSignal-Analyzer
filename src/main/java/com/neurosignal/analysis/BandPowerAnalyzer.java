package com.neurosignal.analysis;

import com.neurosignal.model.FrequencyBand;
import com.neurosignal.numerical.emd.CubicSpline;
import com.neurosignal.numerical.integration.*;

import java.util.*;

/**
 * Potencia de banda P(f1,f2) = integral de PSD(f) df. La PSD (rejilla discreta) se remuestrea con un spline cúbico
 * en una rejilla uniforme con subintervalos que coinciden exactamente con los extremos de banda, y se integra con
 * Simpson compuesta.
 */
public class BandPowerAnalyzer {
    private final NumericalIntegrator integrator;
    public BandPowerAnalyzer(NumericalIntegrator integrator) { this.integrator = integrator; }
    public BandPowerAnalyzer() { this(new SimpsonIntegrator()); }

    public double bandPower(double[] freqs, double[] psd, double f1, double f2) { return bandPower(freqs, psd, f1, f2, integrator, 4); }

    public static double bandPower(double[] freqs, double[] psd, double f1, double f2, NumericalIntegrator integ, int refine) {
        double df = freqs[1] - freqs[0];
        f1 = Math.max(f1, freqs[0]); f2 = Math.min(f2, freqs[freqs.length - 1]);
        if (f2 <= f1) return 0;
        int lo = Math.max(0, (int) Math.floor((f1 - freqs[0]) / df) - 2);
        int hi = Math.min(freqs.length - 1, (int) Math.ceil((f2 - freqs[0]) / df) + 2);
        double[] fx = Arrays.copyOfRange(freqs, lo, hi + 1), fy = Arrays.copyOfRange(psd, lo, hi + 1);
        CubicSpline sp = new CubicSpline(fx, fy);
        int n = Math.max(2, (int) Math.ceil((f2 - f1) / df * refine));
        if (n % 2 == 1) n++;
        double h = (f2 - f1) / n; double[] y = new double[n + 1];
        for (int i = 0; i <= n; i++) y[i] = sp.eval(f1 + i * h);
        return integ.rule(y, h);
    }

    public Map<FrequencyBand, Double> absolutePowers(double[] freqs, double[] psd) {
        Map<FrequencyBand, Double> m = new EnumMap<>(FrequencyBand.class);
        for (FrequencyBand b : FrequencyBand.values()) m.put(b, bandPower(freqs, psd, b.lo(), b.hi()));
        return m;
    }
    public double totalPower(double[] freqs, double[] psd) { return bandPower(freqs, psd, FrequencyBand.TOTAL_LO, FrequencyBand.TOTAL_HI); }

    public Map<FrequencyBand, Double> relativePowers(double[] freqs, double[] psd) {
        double tot = totalPower(freqs, psd);
        Map<FrequencyBand, Double> m = new EnumMap<>(FrequencyBand.class);
        absolutePowers(freqs, psd).forEach((b, p) -> m.put(b, tot > 0 ? p / tot : 0));
        return m;
    }
}
