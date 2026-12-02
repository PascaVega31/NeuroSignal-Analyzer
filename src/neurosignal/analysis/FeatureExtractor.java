package neurosignal.analysis;

import neurosignal.model.*;
import neurosignal.numerical.multitaper.MultitaperResult;
import neurosignal.util.Stats;

import java.util.*;

/** Características por época y canal: log potencias relativas, potencia total, SEF95, entropía espectral, Hjorth. */
public class FeatureExtractor {
    public static final String[] BASE_NAMES = {"log_rel_delta", "log_rel_theta", "log_rel_alpha", "log_rel_sigma", "log_rel_beta",
            "log_total_power", "sef95", "spectral_entropy", "hjorth_mobility", "hjorth_complexity"};
    private final BandPowerAnalyzer bands = new BandPowerAnalyzer();

    public int featuresPerChannel() { return BASE_NAMES.length; }

    public double[] extract(EEGSegment seg, MultitaperResult psd) {
        Map<FrequencyBand, Double> rel = bands.relativePowers(psd.freqs(), psd.psd());
        double tot = bands.totalPower(psd.freqs(), psd.psd());
        double[] f = new double[BASE_NAMES.length];
        int i = 0;
        for (FrequencyBand b : FrequencyBand.values()) f[i++] = Math.log10(rel.get(b) + 1e-6);
        f[i++] = Math.log10(tot + 1e-9);
        // SEF95 y entropía espectral sobre 0.5-30 Hz
        double[] fr = psd.freqs(), p = psd.psd();
        double sum = 0;
        for (int j = 0; j < fr.length; j++) if (fr[j] >= 0.5 && fr[j] <= 30) sum += p[j];
        double acc = 0, sef = 30, ent = 0;
        boolean found = false;
        for (int j = 0; j < fr.length; j++) {
            if (fr[j] < 0.5 || fr[j] > 30) continue;
            acc += p[j];
            if (!found && acc >= 0.95 * sum) { sef = fr[j]; found = true; }
            double q = p[j] / sum; if (q > 0) ent -= q * Math.log(q);
        }
        int nb = 0; for (double v : fr) if (v >= 0.5 && v <= 30) nb++;
        f[i++] = sef;
        f[i++] = nb > 1 ? ent / Math.log(nb) : 0;
        double[] h = hjorth(seg.data());
        f[i++] = h[1]; f[i] = h[2];
        return f;
    }

    /** {actividad, movilidad, complejidad}. */
    public static double[] hjorth(double[] x) {
        double[] d1 = diff(x), d2 = diff(d1);
        double v0 = Stats.variance(x), v1 = Stats.variance(d1), v2 = Stats.variance(d2);
        double mob = v0 > 1e-12 ? Math.sqrt(v1 / v0) : 0;
        double mob1 = v1 > 1e-12 ? Math.sqrt(v2 / v1) : 0;
        return new double[]{v0, mob, mob > 1e-12 ? mob1 / mob : 0};
    }
    private static double[] diff(double[] x) { double[] d = new double[x.length - 1]; for (int i = 0; i < d.length; i++) d[i] = x[i + 1] - x[i]; return d; }

    public static String[] names(List<String> channels) {
        List<String> n = new ArrayList<>();
        for (String c : channels) for (String b : BASE_NAMES) n.add(c + ":" + b);
        return n.toArray(new String[0]);
    }
}
