package neurosignal.model;

import java.util.*;

/** Registro EEG completo: canales + anotaciones. */
public class EEGRecord {
    private final String id, source, patientInfo;
    private final List<EEGChannel> channels;
    private final List<EEGAnnotation> annotations;

    public EEGRecord(String id, String source, String patientInfo, List<EEGChannel> channels, List<EEGAnnotation> annotations) {
        this.id = id; this.source = source; this.patientInfo = patientInfo;
        this.channels = List.copyOf(channels); this.annotations = List.copyOf(annotations);
    }
    public String getId() { return id; }
    public String getSource() { return source; }
    public String getPatientInfo() { return patientInfo; }
    public List<EEGChannel> getChannels() { return channels; }
    public List<EEGAnnotation> getAnnotations() { return annotations; }

    public Optional<EEGChannel> findChannel(String part) {
        String k = part.toLowerCase();
        return channels.stream().filter(c -> c.label().toLowerCase().contains(k)).findFirst();
    }
    public EEGChannel channel(String part) {
        return findChannel(part).orElseThrow(() -> new NoSuchElementException("Canal no encontrado: " + part));
    }
    public double durationSec() { double d = 0; for (EEGChannel c : channels) d = Math.max(d, c.durationSec()); return d; }
    public int numEpochs(double epochSec) { return (int) Math.floor(durationSec() / epochSec + 1e-9); }
    public boolean hasStageAnnotations() { return annotations.stream().anyMatch(a -> a.stage() != SleepStage.UNKNOWN); }

    /** Etapa de cada época según su instante central; UNKNOWN si ninguna anotación la cubre. */
    public SleepStage[] stagePerEpoch(double epochSec) {
        int n = numEpochs(epochSec);
        SleepStage[] out = new SleepStage[n];
        Arrays.fill(out, SleepStage.UNKNOWN);
        for (EEGAnnotation a : annotations) {
            if (a.text() == null || !a.text().toUpperCase().startsWith("SLEEP STAGE")) continue;
            SleepStage s = a.stage();
            double end = a.onsetSec() + (a.durationSec() > 0 ? a.durationSec() : epochSec);
            int e0 = Math.max(0, (int) Math.floor(a.onsetSec() / epochSec - 0.5));
            for (int e = e0; e < n; e++) {
                double mid = (e + 0.5) * epochSec;
                if (mid >= end) break;
                if (mid >= a.onsetSec()) out[e] = s;
            }
        }
        return out;
    }
    public int[] stageIndexPerEpoch(double epochSec) {
        SleepStage[] s = stagePerEpoch(epochSec); int[] r = new int[s.length];
        for (int i = 0; i < s.length; i++) r[i] = s[i].index();
        return r;
    }
}
