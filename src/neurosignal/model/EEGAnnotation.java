package neurosignal.model;

/** Anotación EDF+ (TAL). */
public record EEGAnnotation(double onsetSec, double durationSec, String text) {
    public SleepStage stage() { return SleepStage.fromAnnotation(text); }
}
