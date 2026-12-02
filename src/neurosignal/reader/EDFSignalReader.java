package neurosignal.reader;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.*;
import java.util.*;

/** Lee las muestras de los canales (no anotaciones) y las convierte a unidades físicas. */
public final class EDFSignalReader {
    private EDFSignalReader() {}

    /** Devuelve las muestras físicas de cada señal (null para el canal de anotaciones). */
    public static List<double[]> read(Path file, EDFHeader h, Set<Integer> wanted) throws IOException {
        byte[] data = Files.readAllBytes(file);
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int ns = h.numSignals, nrec = h.numRecords;
        long avail = (data.length - h.headerBytes) / Math.max(1, h.recordBytes());
        if (avail < nrec) nrec = (int) avail;   // archivo truncado
        List<double[]> out = new ArrayList<>();
        for (int s = 0; s < ns; s++) {
            EDFHeader.SignalHeader sh = h.signals.get(s);
            out.add((sh.isAnnotation() || (wanted != null && !wanted.contains(s))) ? null : new double[nrec * sh.samplesPerRecord]);
        }
        int pos = h.headerBytes;
        for (int r = 0; r < nrec; r++) {
            for (int s = 0; s < ns; s++) {
                EDFHeader.SignalHeader sh = h.signals.get(s);
                double[] dst = out.get(s);
                int n = sh.samplesPerRecord;
                if (dst == null) { pos += 2 * n; continue; }
                double gain = sh.gain();
                int base = r * n;
                for (int i = 0; i < n; i++) {
                    int dig = bb.getShort(pos + 2 * i);
                    dst[base + i] = (dig - sh.digMin) * gain + sh.physMin;
                }
                pos += 2 * n;
            }
        }
        return out;
    }
}
