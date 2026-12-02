package neurosignal.numerical.comparison;

import neurosignal.numerical.multitaper.*;
import neurosignal.util.Stats;

import java.util.*;

/** Experimento 2: Periodograma vs Multitaper (variabilidad, rugosidad, fuga espectral, RMSE entre estimadores). */
public final class SpectralComparator {
    private SpectralComparator() {}

    private static double[] logBand(double[] f, double[] p, double lo, double hi) {
        List<Double> l = new ArrayList<>();
        for (int i = 0; i < f.length; i++) if (f[i] >= lo && f[i] <= hi) l.add(Math.log10(p[i] + 1e-20));
        return l.stream().mapToDouble(Double::doubleValue).toArray();
    }

    public static ComparisonResult compare(List<double[]> epochs, double fs, double nw, int k) {
        Periodogram perRect = new Periodogram(fs, false, 0), perHann = new Periodogram(fs, true, 0);
        Multitaper mt = new Multitaper(fs, nw, k);
        List<double[]> pr = new ArrayList<>(), ph = new ArrayList<>(), pm = new ArrayList<>();
        double fr[] = null; double tr = 0, th = 0, tm = 0;
        for (double[] e : epochs) {
            MultitaperResult a = perRect.execute(e); tr += perRect.getMetrics().getExecutionTimeMs();
            MultitaperResult b = perHann.execute(e); th += perHann.getMetrics().getExecutionTimeMs();
            MultitaperResult c = mt.execute(e); tm += mt.getMetrics().getExecutionTimeMs();
            fr = a.freqs(); pr.add(a.psd()); ph.add(b.psd()); pm.add(c.psd());
        }
        double[] rough = {rough(fr, pr), rough(fr, ph), rough(fr, pm)};
        double[] cv = {cv(fr, pr), cv(fr, ph), cv(fr, pm)};
        // RMSE (dB) entre estimadores promediada sobre épocas, 0.5-30 Hz
        double rmseRH = 0, rmseRM = 0, rmseHM = 0;
        for (int i = 0; i < epochs.size(); i++) {
            double[] a = logBand(fr, pr.get(i), 0.5, 30), b = logBand(fr, ph.get(i), 0.5, 30), c = logBand(fr, pm.get(i), 0.5, 30);
            // los tres usan la misma rejilla de frecuencias (nfft de cada época es el mismo)
            rmseRH += 10 * Stats.rmse(a, b); rmseRM += 10 * Stats.rmse(a, c); rmseHM += 10 * Stats.rmse(b, c);
        }
        int n = Math.max(1, epochs.size());
        double[] leak = leakage(fs, epochs.get(0).length, nw, k);
        ComparisonResult r = new ComparisonResult("Estimación espectral: Periodograma vs. Multitaper", "Criterio", "Period. rect.", "Period. Hann", "Multitaper");
        r.row("Rugosidad (desv. est. de d log10 PSD)", f3(rough[0]), f3(rough[1]), f3(rough[2]));
        r.row("Variabilidad (CV sobre 0.5-30 Hz)", f3(cv[0]), f3(cv[1]), f3(cv[2]));
        r.row("Fuga espectral (dB sobre piso, 20-30 Hz)", f1(leak[0]), f1(leak[1]), f1(leak[2]));
        r.row("Tiempo medio por época (ms)", f3(tr / n), f3(th / n), f3(tm / n));
        r.row("RMSE entre estimadores (dB)", "R-H: " + f2(rmseRH / n), "R-M: " + f2(rmseRM / n), "H-M: " + f2(rmseHM / n));
        r.value("rough_per", rough[0]).value("rough_hann", rough[1]).value("rough_mt", rough[2]);
        r.value("cv_per", cv[0]).value("cv_hann", cv[1]).value("cv_mt", cv[2]);
        r.value("leak_per", leak[0]).value("leak_hann", leak[1]).value("leak_mt", leak[2]);
        r.value("time_per", tr / n).value("time_hann", th / n).value("time_mt", tm / n);
        r.value("rmse_rect_mt_db", rmseRM / n);
        r.note("Rugosidad y variabilidad menores indican una estimación más estable (menor varianza); la fuga mide cuánta potencia de un tono fuerte (10 Hz) contamina la banda 20-30 Hz.");
        return r;
    }

    /** Rugosidad: desviación estándar de la primera diferencia de log10 PSD en 0.5-30 Hz, promediada sobre épocas. */
    static double rough(double[] f, List<double[]> psds) {
        double s = 0;
        for (double[] p : psds) { double[] l = logBand(f, p, 0.5, 30); double[] d = new double[l.length - 1]; for (int i = 0; i < d.length; i++) d[i] = l[i + 1] - l[i]; s += Stats.std(d); }
        return s / psds.size();
    }
    /** Variabilidad: coeficiente de variación de log10 PSD entre épocas, promediado sobre frecuencias de 0.5-30 Hz. */
    static double cv(double[] f, List<double[]> psds) {
        double acc = 0; int cnt = 0;
        for (int i = 0; i < f.length; i++) {
            if (f[i] < 0.5 || f[i] > 30) continue;
            double[] v = new double[psds.size()];
            for (int e = 0; e < v.length; e++) v[e] = psds.get(e)[i];
            double m = Stats.mean(v); if (m > 0) { acc += Stats.std(v) / m; cnt++; }
        }
        return cnt == 0 ? 0 : acc / cnt;
    }

    /** Fuga: tono de 10 Hz (amplitud 1) + ruido de varianza 1e-8; devuelve dB de PSD media (20-30 Hz) sobre el piso verdadero. */
    public static double[] leakage(double fs, int n, double nw, int k) {
        Random rnd = new Random(7); double sigma = 1e-4; double[] x = new double[n];
        for (int i = 0; i < n; i++) x[i] = Math.sin(2 * Math.PI * 10.0137 * i / fs) + sigma * rnd.nextGaussian();
        double floor = 2 * sigma * sigma / fs;
        double[] out = new double[3];
        MultitaperResult[] res = {new Periodogram(fs, false, 0).execute(x), new Periodogram(fs, true, 0).execute(x), new Multitaper(fs, nw, k).execute(x)};
        for (int j = 0; j < 3; j++) {
            double s = 0; int c = 0;
            for (int i = 0; i < res[j].freqs().length; i++) if (res[j].freqs()[i] >= 20 && res[j].freqs()[i] <= 30) { s += res[j].psd()[i]; c++; }
            out[j] = 10 * Math.log10(s / c / floor);
        }
        return out;
    }
    private static String f1(double v) { return String.format("%.1f", v); }
    private static String f2(double v) { return String.format("%.2f", v); }
    private static String f3(double v) { return String.format("%.3f", v); }
}
