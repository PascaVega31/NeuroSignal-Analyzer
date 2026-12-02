package neurosignal.reader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Lee la cabecera de un archivo EDF/EDF+. */
public final class EDFHeaderReader {
    private EDFHeaderReader() {}

    public static EDFHeader read(Path file) throws IOException {
        byte[] all;
        try (var ch = Files.newByteChannel(file)) {
            long size = ch.size();
            if (size < 256) throw new IOException("Archivo demasiado pequeño para ser EDF: " + file);
            var buf = java.nio.ByteBuffer.allocate(256);
            ch.read(buf);
            int hb = parseInt(new String(buf.array(), 184, 8, StandardCharsets.US_ASCII), -1);
            if (hb < 256) throw new IOException("Cabecera EDF inválida");
            all = new byte[hb];
            ch.position(0);
            var b2 = java.nio.ByteBuffer.wrap(all);
            while (b2.hasRemaining() && ch.read(b2) > 0) { }
            return parse(all, size);
        }
    }

    static EDFHeader parse(byte[] b, long fileSize) throws IOException {
        EDFHeader h = new EDFHeader();
        h.version = str(b, 0, 8);
        h.patientId = str(b, 8, 80);
        h.recordingId = str(b, 88, 80);
        h.startDate = str(b, 168, 8);
        h.startTime = str(b, 176, 8);
        h.headerBytes = parseInt(str(b, 184, 8), 0);
        h.numRecords = parseInt(str(b, 236, 8), -1);
        h.recordDuration = parseDouble(str(b, 244, 8), 1.0);
        h.numSignals = parseInt(str(b, 252, 4), 0);
        int ns = h.numSignals;
        if (h.headerBytes < 256 + ns * 256) throw new IOException("Tamaño de cabecera inconsistente");
        int p = 256;
        String[] label = new String[ns], trans = new String[ns], dim = new String[ns], pre = new String[ns];
        double[] pmin = new double[ns], pmax = new double[ns];
        int[] dmin = new int[ns], dmax = new int[ns], nsamp = new int[ns];
        for (int i = 0; i < ns; i++) label[i] = str(b, p + i * 16, 16); p += ns * 16;
        for (int i = 0; i < ns; i++) trans[i] = str(b, p + i * 80, 80); p += ns * 80;
        for (int i = 0; i < ns; i++) dim[i] = str(b, p + i * 8, 8); p += ns * 8;
        for (int i = 0; i < ns; i++) pmin[i] = parseDouble(str(b, p + i * 8, 8), -1); p += ns * 8;
        for (int i = 0; i < ns; i++) pmax[i] = parseDouble(str(b, p + i * 8, 8), 1); p += ns * 8;
        for (int i = 0; i < ns; i++) dmin[i] = parseInt(str(b, p + i * 8, 8), -32768); p += ns * 8;
        for (int i = 0; i < ns; i++) dmax[i] = parseInt(str(b, p + i * 8, 8), 32767); p += ns * 8;
        for (int i = 0; i < ns; i++) pre[i] = str(b, p + i * 80, 80); p += ns * 80;
        for (int i = 0; i < ns; i++) nsamp[i] = parseInt(str(b, p + i * 8, 8), 0); p += ns * 8;
        for (int i = 0; i < ns; i++) {
            EDFHeader.SignalHeader s = new EDFHeader.SignalHeader();
            s.label = label[i]; s.transducer = trans[i]; s.physDim = dim[i]; s.prefilter = pre[i];
            s.physMin = pmin[i]; s.physMax = pmax[i]; s.digMin = dmin[i]; s.digMax = dmax[i]; s.samplesPerRecord = nsamp[i];
            h.signals.add(s);
        }
        if (h.numRecords < 0 && h.recordBytes() > 0) h.numRecords = (int) ((fileSize - h.headerBytes) / h.recordBytes());
        return h;
    }

    static String str(byte[] b, int off, int len) { return new String(b, off, len, StandardCharsets.US_ASCII).trim(); }
    static int parseInt(String s, int def) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; } }
    static double parseDouble(String s, double def) { try { return Double.parseDouble(s.trim()); } catch (Exception e) { return def; } }
}
