package neurosignal.artifacts;

import java.util.List;

public final class ArtifactDetectorFactory {
    private ArtifactDetectorFactory() {}
    public static List<ArtifactDetector> defaults(double maxAbsUv, double varZ, double kurt, double madZ, double madFrac) {
        return List.of(new AmplitudeDetector(maxAbsUv, 0.05), new VarianceDetector(varZ), new KurtosisDetector(kurt), new MADDetector(madZ, madFrac));
    }
}
