package neurosignal.playback;

import java.util.concurrent.CopyOnWriteArrayList;

/** Cursor temporal compartido por todos los visores (EEG, espectrograma, hipnograma). */
public class SynchronizedCursor {
    public interface Listener { void cursorMoved(double timeSec); }
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private double timeSec;
    public double get() { return timeSec; }
    public void set(double t) { timeSec = t; for (Listener l : listeners) l.cursorMoved(t); }
    public void addListener(Listener l) { listeners.add(l); }
    public void removeListener(Listener l) { listeners.remove(l); }
}
