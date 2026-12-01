package com.neurosignal.analysis;

import com.neurosignal.model.EEGSegment;
import com.neurosignal.numerical.multitaper.*;

/** PSD de una época mediante Multitaper. */
public class SpectralAnalysis {
    private final double nw; private final int k; private final int nfft;
    public SpectralAnalysis(double nw, int k, int nfft) { this.nw = nw; this.k = k; this.nfft = nfft; }
    public MultitaperResult analyze(EEGSegment s) { return new Multitaper(s.fs(), nw, k, nfft, false, true).execute(s.data()); }
}
