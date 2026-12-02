package neurosignal.artifacts;

import neurosignal.model.*;
import neurosignal.preprocessing.EpochSegmenter;
import neurosignal.synthetic.SyntheticSleepGenerator;
import neurosignal.testing.T;
import neurosignal.util.Stats;

import java.util.*;

public class ArtifactsTest {
    static double[] gauss(int n, double sd, long seed) { Random r = new Random(seed); double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = sd * r.nextGaussian(); return x; }
    public static void testMadMatchesDefinition() {
        double[] x = {1, 2, 3, 4, 100}; T.near(1.0, Stats.mad(x), 1e-12, "MAD = mediana(|x - mediana|)"); T.near(3.0, Stats.median(x), 1e-12, "mediana");
    }
    public static void testDetectorsPassCleanGaussian() {
        double[] x = gauss(3000, 20, 1);
        T.isTrue(!new AmplitudeDetector(400, 0.05).detect(x, 100).flagged(), "amplitud"); T.isTrue(!new KurtosisDetector(8).detect(x, 100).flagged(), "curtosis"); T.isTrue(!new MADDetector(6, 0.005).detect(x, 100).flagged(), "MAD");
    }
    public static void testDetectorsFlagSpikes() {
        double[] x = gauss(3000, 20, 2); for (int i = 0; i < 3000; i += 300) x[i] += 900;
        T.isTrue(new AmplitudeDetector(400, 0.05).detect(x, 100).flagged(), "amplitud"); T.isTrue(new KurtosisDetector(8).detect(x, 100).flagged(), "curtosis"); T.isTrue(new MADDetector(6, 0.002).detect(x, 100).flagged(), "MAD");
    }
    public static void testFlatAndVarianceDetectors() {
        T.isTrue(new AmplitudeDetector(400, 0.05).detect(new double[3000], 100).flagged(), "señal plana");
        List<double[]> eps = new ArrayList<>(); for (int i = 0; i < 50; i++) eps.add(gauss(3000, 20, i)); VarianceDetector v = new VarianceDetector(4); v.calibrate(eps);
        T.isTrue(!v.detect(eps.get(3), 100).flagged(), "época normal"); T.isTrue(v.detect(gauss(3000, 400, 99), 100).flagged(), "varianza anómala");
    }
    public static void testDetectionAgainstKnownArtifacts() {
        int n = 300; boolean[] mask = new boolean[n]; EEGRecord rec = SyntheticSleepGenerator.generate("A1", n, 21, mask);
        List<EEGSegment> segs = EpochSegmenter.segment("A1", rec.getChannels().get(0), 30);
        ArtifactReport rep = ArtifactReport.analyze(segs, ArtifactDetectorFactory.defaults(400, 4, 8, 6, 0.005)); double[] prf = rep.compareWithReference(mask);
        int inj = 0; for (boolean b : mask) if (b) inj++; T.greater(inj, 3, "se inyectaron artefactos");
        T.greater(prf[1], 0.6, "sensibilidad frente a artefactos conocidos"); T.greater(prf[0], 0.5, "precisión frente a artefactos conocidos");
        T.eq(n, rep.count(ArtifactReport.Quality.ACCEPTABLE) + rep.count(ArtifactReport.Quality.POSSIBLE) + rep.count(ArtifactReport.Quality.INSUFFICIENT), "ninguna época se elimina: solo se marcan");
    }
}
