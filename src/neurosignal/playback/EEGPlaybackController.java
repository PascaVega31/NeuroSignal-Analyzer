package neurosignal.playback;

import java.util.concurrent.CopyOnWriteArrayList;

/** Reproduce el registro: reproducir/pausar, avanzar/retroceder, saltar, velocidad variable. La lógica (advance) es independiente de Swing. */
public class EEGPlaybackController {
    public interface StateListener { void stateChanged(PlaybackState s); }
    private final TimelineController timeline;
    private final SynchronizedCursor cursor;
    private final CopyOnWriteArrayList<StateListener> listeners = new CopyOnWriteArrayList<>();
    private PlaybackState state = PlaybackState.STOPPED;
    private double speed = 1.0;
    private javax.swing.Timer swingTimer;
    private long lastTick;

    public EEGPlaybackController(TimelineController timeline, SynchronizedCursor cursor) { this.timeline = timeline; this.cursor = cursor; }
    public PlaybackState getState() { return state; }
    public double getSpeed() { return speed; }
    public SynchronizedCursor cursor() { return cursor; }
    public TimelineController timeline() { return timeline; }
    public void addStateListener(StateListener l) { listeners.add(l); }
    public void setSpeed(double s) { speed = Math.max(0.1, Math.min(256, s)); }

    private void setState(PlaybackState s) { state = s; for (StateListener l : listeners) l.stateChanged(s); }

    public void play() {
        if (cursor.get() >= timeline.duration()) cursor.set(0);
        setState(PlaybackState.PLAYING);
        if (swingTimer == null && !java.awt.GraphicsEnvironment.isHeadless()) {
            swingTimer = new javax.swing.Timer(40, e -> { long n = System.nanoTime(); advance((n - lastTick) / 1e9); lastTick = n; });
        }
        lastTick = System.nanoTime();
        if (swingTimer != null) swingTimer.start();
    }
    public void pause() { if (swingTimer != null) swingTimer.stop(); if (state == PlaybackState.PLAYING) setState(PlaybackState.PAUSED); }
    public void stop() { if (swingTimer != null) swingTimer.stop(); cursor.set(0); setState(PlaybackState.STOPPED); }
    public void seek(double t) { cursor.set(timeline.clamp(t)); }
    public void stepEpochs(int n) { seek(timeline.epochStart(timeline.epochAt(cursor.get()) + n)); }

    /** Avanza el cursor dtReal segundos de reloj × velocidad (solo si está reproduciendo). */
    public void advance(double dtReal) {
        if (state != PlaybackState.PLAYING) return;
        double t = cursor.get() + dtReal * speed;
        if (t >= timeline.duration()) { cursor.set(timeline.duration()); pause(); return; }
        cursor.set(t);
    }
}
