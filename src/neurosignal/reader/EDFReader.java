package neurosignal.reader;

import neurosignal.model.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Punto de entrada para leer registros EDF/EDF+ (PSG + hipnograma opcional, como en Sleep-EDF). */
public final class EDFReader {
    public static final List<String> DEFAULT_CHANNELS = List.of("Fpz-Cz", "Pz-Oz");
    private EDFReader() {}

    public static EEGRecord read(Path psg, Path hypnogram) throws IOException { return read(psg, hypnogram, DEFAULT_CHANNELS); }

    /** Lee los canales cuyo nombre contiene alguno de los filtros (si no hay coincidencias, todos los de >= 50 Hz). */
    public static EEGRecord read(Path psg, Path hypnogram, List<String> channelFilters) throws IOException {
        EDFHeader h = EDFHeaderReader.read(psg);
        Set<Integer> wanted = new LinkedHashSet<>();
        for (int i = 0; i < h.signals.size(); i++) {
            EDFHeader.SignalHeader s = h.signals.get(i);
            if (s.isAnnotation()) continue;
            for (String f : channelFilters) if (s.label.toLowerCase().contains(f.toLowerCase())) { wanted.add(i); break; }
        }
        if (wanted.isEmpty())
            for (int i = 0; i < h.signals.size(); i++) {
                EDFHeader.SignalHeader s = h.signals.get(i);
                if (!s.isAnnotation() && s.sampleRate(h.recordDuration) >= 50) wanted.add(i);
            }
        List<double[]> data = EDFSignalReader.read(psg, h, wanted);
        List<EEGChannel> channels = new ArrayList<>();
        for (int i : wanted) {
            EDFHeader.SignalHeader s = h.signals.get(i);
            channels.add(new EEGChannel(s.label, s.sampleRate(h.recordDuration), s.physDim.isEmpty() ? "uV" : s.physDim, data.get(i)));
        }
        List<EEGAnnotation> ann = new ArrayList<>(EDFAnnotationReader.read(psg, h));
        if (hypnogram != null) ann.addAll(EDFAnnotationReader.read(hypnogram, EDFHeaderReader.read(hypnogram)));
        String id = psg.getFileName().toString().replaceAll("(?i)(-PSG)?\\.edf$", "");
        return new EEGRecord(id, psg.toString(), h.patientId + " | " + h.recordingId, channels, ann);
    }
}
