package neurosignal.ui;

import neurosignal.application.*;

import javax.swing.*;
import java.awt.Component;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Estado compartido de la interfaz: controlador, registro actual, notificaciones y tareas en segundo plano (SwingWorker). */
public class AppContext {
    public interface ProgressTask<T> { T run(BiConsumer<Double, String> progress) throws Exception; }

    public final EEGAnalysisController ctl = new EEGAnalysisController();
    public final JProgressBar progress = new JProgressBar(0, 100);
    public final JLabel status = new JLabel("Listo");
    public int current = 0;
    private final List<Runnable> listeners = new ArrayList<>();
    public Component parent;

    public AppContext() { progress.setVisible(false); progress.setStringPainted(true); }
    public void addListener(Runnable r) { listeners.add(r); }
    public void fire() { for (Runnable r : new ArrayList<>(listeners)) r.run(); }

    public RecordAnalysis analysis() { return ctl.getAnalyses().isEmpty() || current >= ctl.getAnalyses().size() ? null : ctl.getAnalyses().get(current); }
    public boolean hasRecords() { return !ctl.getRecords().isEmpty(); }

    public void error(Throwable t) {
        t.printStackTrace();
        Throwable c = t.getCause() != null ? t.getCause() : t;
        JOptionPane.showMessageDialog(parent, c.getClass().getSimpleName() + ": " + c.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
    public boolean requireAnalysis() {
        if (analysis() == null) { JOptionPane.showMessageDialog(parent, "Primero cargue un registro y ejecútese el análisis (secciones Registros / Procesamiento).", "Sin análisis", JOptionPane.INFORMATION_MESSAGE); return false; }
        return true;
    }

    public <T> void background(String msg, ProgressTask<T> task, Consumer<T> onDone) {
        status.setText(msg); progress.setValue(0); progress.setVisible(true);
        new SwingWorker<T, Object[]>() {
            @Override protected T doInBackground() throws Exception { return task.run((f, m) -> publish(new Object[]{f, m})); }
            @Override protected void process(List<Object[]> chunks) {
                Object[] l = chunks.get(chunks.size() - 1);
                progress.setValue((int) Math.round(100 * (Double) l[0])); status.setText((String) l[1]);
            }
            @Override protected void done() {
                progress.setVisible(false);
                try { T r = get(); status.setText("Listo"); if (onDone != null) onDone.accept(r); }
                catch (Exception e) { status.setText("Error"); error(e); }
            }
        }.execute();
    }
}
