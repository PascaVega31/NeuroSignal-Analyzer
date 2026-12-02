package neurosignal.numerical.multitaper;

import neurosignal.numerical.common.AbstractNumericalMethod;
import neurosignal.util.FFT;
import neurosignal.util.Stats;

/** Estimación espectral multitaper: S(f) = (1/K) sum_k |FFT(x v_k)|^2 con normalización a PSD. */
public class Multitaper extends AbstractNumericalMethod<double[], MultitaperResult> {
    private final double fs, nw;
    private final int k, nfftRequested;
    private final boolean eigenWeighted, removeMean;

    public Multitaper(double fs, double nw, int k, int nfft, boolean eigenWeighted, boolean removeMean) {
        this.fs = fs; this.nw = nw; this.k = k; this.nfftRequested = nfft; this.eigenWeighted = eigenWeighted; this.removeMean = removeMean;
    }
    public Multitaper(double fs, double nw, int k) { this(fs, nw, k, 0, false, true); }
    @Override public String getMethodName() { return "Multitaper (DPSS)"; }

    @Override protected MultitaperResult compute(double[] x) {
        int n = x.length;
        int nfft = nfftRequested > 0 ? nfftRequested : FFT.nextPow2(n);
        double[] xc = x;
        if (removeMean) { double m = Stats.mean(x); xc = new double[n]; for (int i = 0; i < n; i++) xc[i] = x[i] - m; }
        double[][] tapers = DPSSGenerator.generate(n, nw, k);
        double[][] eig = new double[k][];
        double[] lam = DPSSGenerator.concentrations(n, nw, k);
        double[] psd = new double[nfft / 2 + 1];
        double wsum = 0;
        for (int j = 0; j < k; j++) {
            eig[j] = SpectralEstimator.windowedPSD(xc, tapers[j], fs, nfft);   // tapers con energía 1 -> U = 1
            double w = eigenWeighted ? lam[j] : 1.0;
            wsum += w;
            for (int i = 0; i < psd.length; i++) psd[i] += w * eig[j][i];
        }
        for (int i = 0; i < psd.length; i++) psd[i] /= wsum;
        metrics.putExtra("K", k);
        return new MultitaperResult(SpectralEstimator.frequencies(nfft, fs), psd, eig, lam, nw, k, nfft, fs);
    }
}
