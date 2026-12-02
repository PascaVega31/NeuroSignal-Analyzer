package neurosignal.reader;

import neurosignal.model.EEGAnnotation;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Escritor EDF/EDF+ (usado para generar datos sintéticos y para las pruebas de ida y vuelta). */
public final class EDFWriter {
    private EDFWriter() {}

    /**
     * @param labels etiquetas de los canales (puede ser vacío para un hipnograma EDF+ puro)
     * @param data   muestras físicas por canal (todas con la misma fs entera)
     * @param annotations anotaciones; si no es null se crea el canal "EDF Annotations"
     */
    public static void write(Path out, String patient, String recording, List<String> labels, int fs,
                             double[][] data, double physMin, double physMax, List<EEGAnnotation> annotations,
                             double recordDuration, double totalDuration) throws IOException {
        int nSig = labels.size();
        boolean plus = annotations != null;
        int nrec = (int) Math.ceil(totalDuration / recordDuration);
        int spr = (int) Math.round(fs * recordDuration);

        // Anotaciones por registro
        List<ByteArrayOutputStream> tals = new ArrayList<>();
        int annBytes = 0;
        if (plus) {
            for (int r = 0; r < nrec; r++) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                String ts = String.format(Locale.ROOT, "+%.1f", r * recordDuration);
                bo.writeBytes(ts.getBytes(StandardCharsets.US_ASCII)); bo.write(0x14); bo.write(0x14); bo.write(0);
                for (EEGAnnotation a : annotations) {
                    if (a.onsetSec() >= r * recordDuration && a.onsetSec() < (r + 1) * recordDuration) {
                        String t = String.format(Locale.ROOT, "+%.1f", a.onsetSec());
                        bo.writeBytes(t.getBytes(StandardCharsets.US_ASCII));
                        if (a.durationSec() > 0) { bo.write(0x15); bo.writeBytes(String.format(Locale.ROOT, "%.1f", a.durationSec()).getBytes(StandardCharsets.US_ASCII)); }
                        bo.write(0x14); bo.writeBytes(a.text().getBytes(StandardCharsets.UTF_8)); bo.write(0x14); bo.write(0);
                    }
                }
                tals.add(bo);
                annBytes = Math.max(annBytes, bo.size());
            }
            annBytes = annBytes + (annBytes % 2);
        }
        int annSamples = annBytes / 2;
        int ns = nSig + (plus ? 1 : 0);
        ByteArrayOutputStream hd = new ByteArrayOutputStream();
        hd.writeBytes(pad(plus ? "0" : "0", 8));
        hd.writeBytes(pad(patient, 80)); hd.writeBytes(pad(recording, 80));
        hd.writeBytes(pad("01.01.89", 8)); hd.writeBytes(pad("00.00.00", 8));
        hd.writeBytes(pad(String.valueOf(256 + ns * 256), 8));
        hd.writeBytes(pad(plus ? "EDF+C" : "", 44));
        hd.writeBytes(pad(String.valueOf(nrec), 8));
        hd.writeBytes(pad(trim(recordDuration), 8));
        hd.writeBytes(pad(String.valueOf(ns), 4));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad(i < nSig ? labels.get(i) : "EDF Annotations", 16));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad("", 80));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad(i < nSig ? "uV" : "", 8));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad(i < nSig ? trim(physMin) : "-1", 8));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad(i < nSig ? trim(physMax) : "1", 8));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad("-32768", 8));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad("32767", 8));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad("", 80));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad(String.valueOf(i < nSig ? spr : annSamples), 8));
        for (int i = 0; i < ns; i++) hd.writeBytes(pad("", 32));

        try (OutputStream os = new BufferedOutputStream(Files.newOutputStream(out))) {
            os.write(hd.toByteArray());
            double scale = 65535.0 / (physMax - physMin);
            for (int r = 0; r < nrec; r++) {
                for (int s = 0; s < nSig; s++) {
                    ByteBuffer bb = ByteBuffer.allocate(spr * 2).order(ByteOrder.LITTLE_ENDIAN);
                    for (int i = 0; i < spr; i++) {
                        int idx = r * spr + i;
                        double v = idx < data[s].length ? data[s][idx] : 0;
                        long dig = Math.round((v - physMin) * scale - 32768);
                        bb.putShort((short) Math.max(-32768, Math.min(32767, dig)));
                    }
                    os.write(bb.array());
                }
                if (plus) {
                    byte[] blk = new byte[annBytes];
                    byte[] t = tals.get(r).toByteArray();
                    System.arraycopy(t, 0, blk, 0, t.length);
                    os.write(blk);
                }
            }
        }
    }

    private static byte[] pad(String s, int n) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < n) sb.append(' ');
        return sb.substring(0, n).getBytes(StandardCharsets.US_ASCII);
    }
    private static String trim(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); }
}
