package neurosignal.numerical.multitaper;

import neurosignal.numerical.common.AbstractNumericalMethod;
import neurosignal.util.FFT;
import neurosignal.util.Stats;

/** Periodograma convencional (ventana rectangular o Hann): estimador de referencia frente a Multitaper. */
public class Periodogram extends AbstractNumericalMethod<double[], MultitaperResult> {
    private final double fs; private final boolean hann; private final int nfftReq;
    public Periodogram(double fs, boolean hann, int nfft) { this.fs = fs; this.hann = hann; this.nfftReq = nfft; }
    @Override public String getMethodName() { return hann ? "Periodograma (Hann)" : "Periodograma (rectangular)"; }

    @Override protected MultitaperResult compute(double[] x) {
        int n = x.length, nfft = nfftReq > 0 ? nfftReq : FFT.nextPow2(n);
        double m = Stats.mean(x); double[] xc = new double[n];
        for (int i = 0; i < n; i++) xc[i] = x[i] - m;
        double[] psd = SpectralEstimator.windowedPSD(xc, hann ? SpectralEstimator.hann(n) : SpectralEstimator.rect(n), fs, nfft);
        return new MultitaperResult(SpectralEstimator.frequencies(nfft, fs), psd, new double[][]{psd}, new double[]{1}, 0, 1, nfft, fs);
    }
}
