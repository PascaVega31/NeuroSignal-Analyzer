package com.neurosignal.analysis;

import com.neurosignal.model.EEGChannel;
import com.neurosignal.numerical.multitaper.SpectralEstimator;

/** Espectrograma por STFT (ventana Hann) con potencia en dB (10 log10 uV^2/Hz). */
public final class SpectrogramGenerator {
    public record Spectrogram(double[] times, double[] freqs, double[][] powerDb, double hopSec) {}
    private SpectrogramGenerator() {}

    public static Spectrogram generate(EEGChannel ch, double winSec, double hopSec, double maxFreq) {
        double fs = ch.sampleRate();
        int win = (int) Math.round(winSec * fs), hop = (int) Math.round(hopSec * fs);
        int nfft = com.neurosignal.util.FFT.nextPow2(win);
        double[] w = SpectralEstimator.hann(win);
        double[] all = SpectralEstimator.frequencies(nfft, fs);
        int nf = 0; while (nf < all.length && all[nf] <= maxFreq) nf++;
        int frames = Math.max(0, (ch.length() - win) / hop + 1);
        double[][] P = new double[frames][nf]; double[] t = new double[frames];
        double[] buf = new double[win];
        for (int k = 0; k < frames; k++) {
            int s = k * hop;
            double m = 0; for (int i = 0; i < win; i++) m += ch.samples()[s + i]; m /= win;
            for (int i = 0; i < win; i++) buf[i] = ch.samples()[s + i] - m;
            double[] p = SpectralEstimator.windowedPSD(buf, w, fs, nfft);
            for (int j = 0; j < nf; j++) P[k][j] = 10 * Math.log10(p[j] + 1e-12);
            t[k] = (s + win / 2.0) / fs;
        }
        double[] f = java.util.Arrays.copyOf(all, nf);
        return new Spectrogram(t, f, P, hopSec);
    }
}
