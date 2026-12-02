package neurosignal.model;

/** Segmento (época) de un canal. */
public record EEGSegment(String recordId, String channelLabel, int epochIndex, double startSec, double fs, double[] data) {
    public double endSec() { return startSec + data.length / fs; }
}
