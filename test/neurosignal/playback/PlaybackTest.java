package neurosignal.playback;

import neurosignal.testing.T;

public class PlaybackTest {
    static EEGPlaybackController make() { return new EEGPlaybackController(new TimelineController(300, 30), new SynchronizedCursor()); }
    public static void testPlayAdvanceAndSpeed() {
        EEGPlaybackController c = make(); c.play(); c.advance(2); T.near(2, c.cursor().get(), 1e-9, "1x"); c.setSpeed(10); c.advance(2); T.near(22, c.cursor().get(), 1e-9, "10x");
        c.pause(); c.advance(5); T.near(22, c.cursor().get(), 1e-9, "en pausa no avanza"); T.eq(PlaybackState.PAUSED, c.getState(), "estado");
    }
    public static void testSeekStepAndEnd() {
        EEGPlaybackController c = make(); c.seek(95); T.eq(3, c.timeline().epochAt(c.cursor().get()), "época de t=95"); c.stepEpochs(1); T.near(120, c.cursor().get(), 1e-9, "siguiente época");
        c.stepEpochs(-2); T.near(60, c.cursor().get(), 1e-9, "dos épocas atrás"); c.seek(-10); T.near(0, c.cursor().get(), 1e-9, "límite inferior"); c.seek(9999); T.near(300, c.cursor().get(), 1e-9, "límite superior");
        c.seek(290); c.play(); c.advance(100); T.eq(PlaybackState.PAUSED, c.getState(), "se detiene al final"); T.near(300, c.cursor().get(), 1e-9, "fin");
    }
    public static void testCursorSynchronizesListeners() {
        SynchronizedCursor cur = new SynchronizedCursor(); double[] seen = new double[2]; cur.addListener(t -> seen[0] = t); cur.addListener(t -> seen[1] = t * 2); cur.set(42);
        T.near(42, seen[0], 0, "visor 1"); T.near(84, seen[1], 0, "visor 2");
    }
}
