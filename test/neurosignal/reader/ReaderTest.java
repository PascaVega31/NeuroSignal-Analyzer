package neurosignal.reader;

import neurosignal.model.*;
import neurosignal.synthetic.SyntheticSleepGenerator;
import neurosignal.testing.T;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class ReaderTest {
    public static void testEdfRoundTrip() throws Exception {
        EEGRecord rec = SyntheticSleepGenerator.generate("RT01", 30, 3); Path dir = Files.createTempDirectory("nsa");
        Path[] f = SyntheticSleepGenerator.writeEdf(rec, dir); EEGRecord back = EDFReader.read(f[0], f[1]);
        T.eq(2, back.getChannels().size(), "canales"); T.near(100, back.channel("Fpz-Cz").sampleRate(), 1e-9, "fs"); T.near(rec.durationSec(), back.durationSec(), 1e-9, "duración");
        double maxd = 0; double[] a = rec.getChannels().get(0).samples(), b = back.channel("Fpz-Cz").samples();
        for (int i = 0; i < a.length; i++) maxd = Math.max(maxd, Math.abs(a[i] - Math.max(-500, Math.min(500, b[i]) ) + 0)); // sin saturación esperada
        double q = 0; for (int i = 0; i < a.length; i++) if (Math.abs(a[i]) < 499) q = Math.max(q, Math.abs(a[i] - b[i])); T.less(q, 0.01, "error de cuantización (uV) 16 bits sobre +-500");
        T.isTrue(Arrays.equals(rec.stageIndexPerEpoch(30), back.stageIndexPerEpoch(30)), "hipnograma conservado");
        T.eq(rec.getAnnotations().size(), back.getAnnotations().size(), "anotaciones");
    }
    public static void testHeaderParsing() throws Exception {
        EEGRecord rec = SyntheticSleepGenerator.generate("HD01", 10, 1); Path dir = Files.createTempDirectory("nsa"); Path[] f = SyntheticSleepGenerator.writeEdf(rec, dir);
        EDFHeader h = EDFHeaderReader.read(f[0]); T.eq(2, h.numSignals, "señales"); T.eq(300, h.numRecords, "registros de 1 s"); T.near(1.0, h.recordDuration, 1e-12, "duración de registro");
        T.eq("EEG Fpz-Cz", h.signals.get(0).label, "etiqueta"); T.eq(100, h.signals.get(0).samplesPerRecord, "muestras por registro");
        EDFHeader hh = EDFHeaderReader.read(f[1]); T.isTrue(hh.signals.get(0).isAnnotation(), "hipnograma = EDF+ de anotaciones");
    }
    public static void testTalParsing() {
        byte[] b = ("+0\u0014\u0014\u0000+30\u001530\u0014Sleep stage W\u0014\u0000+60.5\u001530\u0014Sleep stage 2\u0014Otra\u0014\u0000").getBytes(StandardCharsets.UTF_8);
        List<EEGAnnotation> a = EDFAnnotationReader.parseTALs(b); T.eq(3, a.size(), "anotaciones con texto (se omite la marca de tiempo)");
        T.near(30, a.get(0).onsetSec(), 1e-12, "onset"); T.near(30, a.get(0).durationSec(), 1e-12, "duración"); T.eq(SleepStage.W, a.get(0).stage(), "W"); T.eq(SleepStage.N2, a.get(1).stage(), "N2"); T.eq("Otra", a.get(2).text(), "texto múltiple");
    }
    public static void testStageMapping() {
        T.eq(SleepStage.N1, SleepStage.fromAnnotation("Sleep stage 1"), "N1"); T.eq(SleepStage.N3, SleepStage.fromAnnotation("Sleep stage 3"), "N3"); T.eq(SleepStage.N3, SleepStage.fromAnnotation("Sleep stage 4"), "4->N3");
        T.eq(SleepStage.REM, SleepStage.fromAnnotation("Sleep stage R"), "REM"); T.eq(SleepStage.UNKNOWN, SleepStage.fromAnnotation("Sleep stage ?"), "?"); T.eq(SleepStage.UNKNOWN, SleepStage.fromAnnotation("Movement time"), "movimiento");
    }
    public static void testStagePerEpochAlignment() {
        List<EEGAnnotation> ann = List.of(new EEGAnnotation(0, 60, "Sleep stage W"), new EEGAnnotation(60, 90, "Sleep stage 2"), new EEGAnnotation(150, 30, "Sleep stage R"));
        EEGRecord r = new EEGRecord("x", "t", "", List.of(new EEGChannel("EEG Fpz-Cz", 1, "uV", new double[180])), ann);
        SleepStage[] s = r.stagePerEpoch(30); T.eq(6, s.length, "épocas"); T.eq(SleepStage.W, s[1], "época 1"); T.eq(SleepStage.N2, s[2], "época 2"); T.eq(SleepStage.N2, s[4], "época 4"); T.eq(SleepStage.REM, s[5], "época 5");
    }
    public static void testValidatorFlagsProblems() {
        EEGRecord r = new EEGRecord("bad", "t", "", List.of(new EEGChannel("EEG X", 25, "uV", new double[1000])), List.of());
        String all = String.join("|", RecordValidator.validate(r, 30)); T.isTrue(all.contains("plana"), "señal plana"); T.isTrue(all.contains("Fpz-Cz"), "canal ausente"); T.isTrue(all.contains("muestreo"), "fs baja");
    }
    public static void testSignalsAreNotModifiedByDerive() {
        EEGChannel c = new EEGChannel("a", 100, "uV", new double[]{1, 2, 3}); EEGChannel d = c.derive(" [f]", new double[]{9, 9, 9}); T.eq(1.0, c.samples()[0], "el original no cambia"); T.eq("a [f]", d.label(), "etiqueta derivada");
    }
}
