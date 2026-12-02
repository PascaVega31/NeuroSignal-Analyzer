package neurosignal.reader;

import neurosignal.model.EEGAnnotation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Interpreta los TAL (Time-stamped Annotation Lists) de EDF+. */
public final class EDFAnnotationReader {
    private EDFAnnotationReader() {}

    public static List<EEGAnnotation> read(Path file, EDFHeader h) throws IOException {
        List<EEGAnnotation> out = new ArrayList<>();
        int annIdx = -1;
        for (int i = 0; i < h.signals.size(); i++) if (h.signals.get(i).isAnnotation()) { annIdx = i; break; }
        if (annIdx < 0) return out;
        byte[] data = Files.readAllBytes(file);
        int recBytes = h.recordBytes();
        long avail = (data.length - h.headerBytes) / Math.max(1, recBytes);
        int nrec = (int) Math.min(h.numRecords, avail);
        int off = 0;
        for (int i = 0; i < annIdx; i++) off += h.signals.get(i).samplesPerRecord * 2;
        int len = h.signals.get(annIdx).samplesPerRecord * 2;
        for (int r = 0; r < nrec; r++) {
            int start = h.headerBytes + r * recBytes + off;
            out.addAll(parseTALs(Arrays.copyOfRange(data, start, start + len)));
        }
        return out;
    }

    /** Parsea los TAL de un bloque de bytes. Se omiten las marcas de tiempo sin texto. */
    public static List<EEGAnnotation> parseTALs(byte[] b) {
        List<EEGAnnotation> out = new ArrayList<>();
        int i = 0;
        while (i < b.length) {
            if (b[i] == 0) { i++; continue; }
            int j = i;
            while (j < b.length && b[j] != 0) j++;
            parseOne(b, i, j, out);
            i = j + 1;
        }
        return out;
    }

    private static void parseOne(byte[] b, int s, int e, List<EEGAnnotation> out) {
        int k = s;
        while (k < e && b[k] != 0x14) k++;
        if (k >= e) return;
        String ts = new String(b, s, k - s, StandardCharsets.US_ASCII);
        double onset, dur = 0;
        try {
            int d = ts.indexOf((char) 0x15);
            if (d >= 0) { onset = Double.parseDouble(ts.substring(0, d)); dur = Double.parseDouble(ts.substring(d + 1)); }
            else onset = Double.parseDouble(ts);
        } catch (NumberFormatException ex) { return; }
        int p = k + 1;
        while (p < e) {
            int q = p;
            while (q < e && b[q] != 0x14) q++;
            if (q > p) out.add(new EEGAnnotation(onset, dur, new String(b, p, q - p, StandardCharsets.UTF_8)));
            p = q + 1;
        }
    }
}
