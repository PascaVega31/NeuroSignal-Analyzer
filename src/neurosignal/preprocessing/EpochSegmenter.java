package neurosignal.preprocessing;

import neurosignal.model.*;

import java.util.*;

/** Segmenta un canal en épocas consecutivas sin solape (se descarta la época final incompleta). */
public final class EpochSegmenter {
    private EpochSegmenter() {}
    public static List<EEGSegment> segment(String recordId, EEGChannel ch, double epochSec) {
        int len = (int) Math.round(epochSec * ch.sampleRate());
        int n = ch.length() / len;
        List<EEGSegment> out = new ArrayList<>(n);
        for (int e = 0; e < n; e++)
            out.add(new EEGSegment(recordId, ch.label(), e, e * epochSec, ch.sampleRate(), Arrays.copyOfRange(ch.samples(), e * len, (e + 1) * len)));
        return out;
    }
}
