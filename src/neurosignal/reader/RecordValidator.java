package neurosignal.reader;

import neurosignal.model.*;
import neurosignal.util.Stats;

import java.util.ArrayList;
import java.util.List;

/** Validaciones de integridad de un registro cargado. */
public final class RecordValidator {
    private RecordValidator() {}

    public static List<String> validate(EEGRecord rec, double epochSec) {
        List<String> msgs = new ArrayList<>();
        if (rec.getChannels().isEmpty()) msgs.add("ERROR: el registro no contiene canales.");
        for (EEGChannel c : rec.getChannels()) {
            int bad = 0;
            for (double v : c.samples()) if (Double.isNaN(v) || Double.isInfinite(v)) bad++;
            if (bad > 0) msgs.add("ERROR: " + c.label() + " contiene " + bad + " valores no finitos.");
            if (c.length() > 10 && Stats.std(c.samples()) < 1e-9) msgs.add("AVISO: " + c.label() + " es una señal plana.");
            if (c.sampleRate() < 50) msgs.add("AVISO: " + c.label() + " tiene baja frecuencia de muestreo (" + c.sampleRate() + " Hz).");
        }
        for (String need : new String[]{"Fpz-Cz", "Pz-Oz"})
            if (rec.findChannel(need).isEmpty()) msgs.add("AVISO: no se encontró el canal " + need + ".");
        if (!rec.hasStageAnnotations()) msgs.add("AVISO: no hay anotaciones de etapas de sueño (no se podrá evaluar clasificación).");
        else {
            double lastEnd = 0;
            for (EEGAnnotation a : rec.getAnnotations()) lastEnd = Math.max(lastEnd, a.onsetSec() + a.durationSec());
            if (lastEnd > rec.durationSec() + epochSec) msgs.add("AVISO: el hipnograma excede la duración de la señal; se recortará.");
        }
        if (msgs.isEmpty()) msgs.add("OK: registro válido (" + rec.numEpochs(epochSec) + " épocas de " + (int) epochSec + " s).");
        return msgs;
    }
}
