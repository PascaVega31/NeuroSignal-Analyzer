package neurosignal.numerical.multitaper;

import neurosignal.numerical.common.NumericalResult;

import java.util.*;

/** PSD multitaper unilateral en unidades^2/Hz. */
public record MultitaperResult(double[] freqs, double[] psd, double[][] eigenspectra, double[] concentrations,
                               double nw, int k, int nfft, double fs) implements NumericalResult {
    @Override public String getMethodName() { return "Multitaper"; }
    @Override public Map<String, Double> summary() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("NW", nw); m.put("K", (double) k); m.put("nfft", (double) nfft);
        m.put("freq_resolution_hz", fs / nfft);
        double bw = 2 * nw * fs / (psd.length > 0 ? (2.0 * (psd.length - 1) / 1.0) : 1);
        m.put("min_concentration", Arrays.stream(concentrations).min().orElse(Double.NaN));
        return m;
    }
}
