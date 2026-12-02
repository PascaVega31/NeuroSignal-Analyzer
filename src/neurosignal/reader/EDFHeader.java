package neurosignal.reader;

import java.util.ArrayList;
import java.util.List;

/** Cabecera EDF/EDF+ (campos ASCII de longitud fija). */
public class EDFHeader {
    public String version, patientId, recordingId, startDate, startTime;
    public int headerBytes, numRecords, numSignals;
    public double recordDuration;
    public final List<SignalHeader> signals = new ArrayList<>();

    public static class SignalHeader {
        public String label, transducer, physDim, prefilter;
        public double physMin, physMax;
        public int digMin, digMax, samplesPerRecord;
        public boolean isAnnotation() { return label.trim().equals("EDF Annotations"); }
        public double gain() { return (physMax - physMin) / (double) (digMax - digMin); }
        public double toPhysical(int dig) { return (dig - digMin) * gain() + physMin; }
        public double sampleRate(double recDur) { return samplesPerRecord / recDur; }
    }

    public int recordBytes() {
        int s = 0;
        for (SignalHeader h : signals) s += h.samplesPerRecord * 2;
        return s;
    }
    public boolean isEdfPlus() { return version != null && patientId != null && recordingId != null && signals.stream().anyMatch(SignalHeader::isAnnotation); }
}
