package neurosignal.playback;

/** Conversión entre tiempo y época dentro de la duración del registro. */
public class TimelineController {
    private final double durationSec, epochSec;
    public TimelineController(double durationSec, double epochSec) { this.durationSec = durationSec; this.epochSec = epochSec; }
    public double duration() { return durationSec; }
    public double epochSec() { return epochSec; }
    public int numEpochs() { return (int) Math.floor(durationSec / epochSec); }
    public int epochAt(double t) { return Math.max(0, Math.min(numEpochs() - 1, (int) Math.floor(t / epochSec))); }
    public double epochStart(int e) { return Math.max(0, Math.min(numEpochs() - 1, e)) * epochSec; }
    public double clamp(double t) { return Math.max(0, Math.min(durationSec, t)); }
}
