package neurosignal.synthetic;

import neurosignal.model.*;
import neurosignal.reader.EDFWriter;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Generador de registros de sueño sintéticos (hipnograma de Markov + EEG con ritmos por etapa).
 * Sirve para probar todo el sistema sin descargar Sleep-EDF. NO representa fisiología real.
 */
public final class SyntheticSleepGenerator {
    public static final double FS = 100.0;
    // Matriz de transición por época (W,N1,N2,N3,REM)
    private static final double[][] TRANS = {
        {0.90, 0.08, 0.02, 0.00, 0.00},
        {0.10, 0.60, 0.28, 0.00, 0.02},
        {0.02, 0.03, 0.88, 0.05, 0.02},
        {0.01, 0.00, 0.09, 0.90, 0.00},
        {0.04, 0.03, 0.03, 0.00, 0.90}};
    private SyntheticSleepGenerator() {}

    public static int[] generateHypnogram(int nEpochs, Random rnd) {
        int[] h = new int[nEpochs];
        int cur = 0;
        for (int e = 0; e < nEpochs; e++) {
            h[e] = cur;
            double u = rnd.nextDouble(), acc = 0;
            for (int j = 0; j < 5; j++) { acc += TRANS[cur][j]; if (u < acc) { cur = j; break; } }
        }
        return h;
    }

    public static EEGRecord generate(String id, int nEpochs, long seed) { return generate(id, nEpochs, seed, null); }

    /** @param artifactMask si no es null se rellena con true en las épocas contaminadas con artefactos (verdad conocida). */
    public static EEGRecord generate(String id, int nEpochs, long seed, boolean[] artifactMask) {
        Random rnd = new Random(seed);
        int[] hyp = generateHypnogram(nEpochs, rnd);
        int spe = (int) (30 * FS);
        double[] fpz = new double[nEpochs * spe], pz = new double[nEpochs * spe];
        double[] ampSubj = {0.8 + 0.4 * rnd.nextDouble(), 0.8 + 0.4 * rnd.nextDouble()};
        double pf1 = 0, pf2 = 0;
        for (int e = 0; e < nEpochs; e++) {
            // variabilidad por época: jitter de frecuencia, amplitud log-normal y mezcla con otra etapa (ambigüedad realista)
            double jit = 1 + 0.10 * (rnd.nextDouble() - 0.5), amp = Math.exp(0.30 * rnd.nextGaussian());
            boolean mix = rnd.nextDouble() < 0.45;
            int alt = mix ? (hyp[e] + 1 + rnd.nextInt(4)) % 5 : hyp[e];
            double w = mix ? 0.25 + 0.45 * rnd.nextDouble() : 0;
            double ph = rnd.nextDouble() * 100;
            for (int i = 0; i < spe; i++) {
                int n = e * spe + i;
                double t = (n / FS) * jit + ph;
                double ti = i / FS;
                for (int c = 0; c < 2; c++) {
                    double main = eeg(hyp[e], t, ti, rnd, c, e), other = w > 0 ? eeg(alt, t, ti, rnd, c, e) : 0;
                    double v = amp * ((1 - w) * main + w * other) * ampSubj[c];
                    if (c == 0) fpz[n] = v; else pz[n] = v;
                }
            }
        }
        Random ar = new Random(seed * 31 + 5);
        for (int e = 0; e < nEpochs; e++) {
            if (ar.nextDouble() >= 0.04) continue;
            if (artifactMask != null) artifactMask[e] = true;
            int kind = ar.nextInt(2), s0 = e * spe + ar.nextInt(spe / 2), len = (int) (FS * (1 + 2 * ar.nextDouble()));
            for (int i = 0; i < len && s0 + i < fpz.length; i++) {
                double b = kind == 0 ? 700 * Math.sin(2 * Math.PI * 2.5 * i / FS) : (i % 37 == 0 ? 900 * (ar.nextBoolean() ? 1 : -1) : 0);   // movimiento / picos
                fpz[s0 + i] += b; pz[s0 + i] += 0.8 * b;
            }
        }
        List<EEGChannel> ch = List.of(new EEGChannel("EEG Fpz-Cz", FS, "uV", fpz), new EEGChannel("EEG Pz-Oz", FS, "uV", pz));
        List<EEGAnnotation> ann = new ArrayList<>();
        int start = 0;
        for (int e = 1; e <= nEpochs; e++)
            if (e == nEpochs || hyp[e] != hyp[start]) {
                ann.add(new EEGAnnotation(start * 30.0, (e - start) * 30.0, stageText(hyp[start])));
                start = e;
            }
        return new EEGRecord(id, "synthetic(seed=" + seed + ")", "synthetic | not real physiology", ch, ann);
    }

    static String stageText(int s) { return switch (s) { case 0 -> "Sleep stage W"; case 1 -> "Sleep stage 1"; case 2 -> "Sleep stage 2"; case 3 -> "Sleep stage 3"; default -> "Sleep stage R"; }; }

    private static final Map<Long, double[]> SPINDLES = new HashMap<>();

    private static double eeg(int stage, double t, double tEpoch, Random rnd, int chan, int epoch) {
        double pink = 0;
        // ruido tipo 1/f aproximado con ruido blanco suavizado en una ventana corta
        double noise = rnd.nextGaussian();
        double v = 0;
        switch (stage) {
            case 0 -> v = (chan == 1 ? 22 : 10) * Math.sin(2 * Math.PI * 10.2 * t + 0.3 * Math.sin(0.2 * t))
                    + 6 * Math.sin(2 * Math.PI * 19 * t) + 12 * noise + 4 * Math.sin(2 * Math.PI * 1.2 * t);
            case 1 -> v = (chan == 1 ? 9 : 5) * Math.sin(2 * Math.PI * 9.5 * t) + 14 * Math.sin(2 * Math.PI * 5.8 * t + 1)
                    + 10 * noise + 8 * Math.sin(2 * Math.PI * 1.5 * t);
            case 2 -> {
                v = 22 * Math.sin(2 * Math.PI * 1.1 * t) + 14 * Math.sin(2 * Math.PI * 6 * t) + 9 * noise;
                double ph = (tEpoch * 0.37 + epoch * 0.13) % 1.0;   // husos periódicos de ~1 s
                double env = Math.exp(-Math.pow((tEpoch % 7.0 - 3.0) / 0.45, 2));
                v += 26 * env * Math.sin(2 * Math.PI * 13.2 * t);
                if (chan == 0 && Math.abs(tEpoch - (5 + epoch % 20)) < 0.4) v -= 90 * Math.exp(-Math.pow((tEpoch - (5 + epoch % 20)) / 0.15, 2));
            }
            case 3 -> v = 75 * Math.sin(2 * Math.PI * 0.9 * t + 0.4 * Math.sin(0.05 * t)) + 40 * Math.sin(2 * Math.PI * 2.1 * t + 1.3)
                    + 8 * Math.sin(2 * Math.PI * 4 * t) + 7 * noise;
            default -> v = 12 * Math.sin(2 * Math.PI * 6.5 * t) + 8 * Math.sin(2 * Math.PI * 4.2 * t + 0.5)
                    + 3 * Math.sin(2 * Math.PI * 9 * t) + 11 * noise + 4 * Math.sin(2 * Math.PI * 17 * t);
        }
        return v + pink;
    }

    /** Escribe PSG (EDF) e hipnograma (EDF+) con el mismo formato que Sleep-EDF. Devuelve {psg, hypnogram}. */
    public static Path[] writeEdf(EEGRecord rec, Path dir) throws IOException {
        Files.createDirectories(dir);
        Path psg = dir.resolve(rec.getId() + "-PSG.edf");
        Path hyp = dir.resolve(rec.getId() + "-Hypnogram.edf");
        double dur = Math.floor(rec.durationSec());
        double[][] data = {rec.getChannels().get(0).samples(), rec.getChannels().get(1).samples()};
        EDFWriter.write(psg, "X F X synthetic", "Startdate 01-JAN-1989 synthetic", List.of("EEG Fpz-Cz", "EEG Pz-Oz"), (int) FS, data, -500, 500, null, 1, dur);
        EDFWriter.write(hyp, "X F X synthetic", "Startdate 01-JAN-1989 synthetic", List.of(), (int) FS, new double[0][], -1, 1, rec.getAnnotations(), 30, dur);
        return new Path[]{psg, hyp};
    }
}
