package neurosignal.visualization;

import neurosignal.evaluation.ConfusionMatrix;
import neurosignal.model.SleepStage;

import java.awt.*;

/** Matriz de confusión con color por fracción de la fila (sensibilidad) y conteos. */
public class ConfusionMatrixViewer extends PlotPanel {
    private ConfusionMatrix cm;
    public ConfusionMatrixViewer() { title = "Matriz de confusión"; setPreferredSize(new Dimension(420, 380)); }
    public void setMatrix(String title, ConfusionMatrix cm) { this.title = title; this.cm = cm; repaint(); }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        if (cm == null) return;
        int n = cm.size(); int left = 62, top = 34, size = Math.min(w - left - 20, h - top - 46), cell = Math.max(10, size / n);
        String[] names = SleepStage.classNames();
        g.setFont(Axes.FONT);
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < n; i++) {
            int rs = Math.max(1, cm.rowSum(i));
            for (int j = 0; j < n; j++) {
                double f = (double) cm.get(i, j) / rs;
                Color c = new Color((int) (255 - f * (255 - 31)), (int) (255 - f * (255 - 111)), (int) (255 - f * (255 - 178)));
                g.setColor(c); g.fillRect(left + j * cell, top + i * cell, cell, cell);
                g.setColor(new Color(0xCCCCCC)); g.drawRect(left + j * cell, top + i * cell, cell, cell);
                g.setColor(f > 0.55 ? Color.WHITE : Axes.TEXT);
                String t1 = String.valueOf(cm.get(i, j)), t2 = String.format("%.0f%%", 100 * f);
                g.drawString(t1, left + j * cell + (cell - fm.stringWidth(t1)) / 2, top + i * cell + cell / 2);
                g.setFont(Axes.FONT_SM); g.drawString(t2, left + j * cell + (cell - g.getFontMetrics().stringWidth(t2)) / 2, top + i * cell + cell / 2 + 13); g.setFont(Axes.FONT);
            }
            g.setColor(Axes.TEXT);
            g.drawString(names[i], left - 10 - fm.stringWidth(names[i]), top + i * cell + cell / 2 + 4);
            g.drawString(names[i], left + i * cell + (cell - fm.stringWidth(names[i])) / 2, top + n * cell + 14);
        }
        g.drawString("Predicción", left + (n * cell - fm.stringWidth("Predicción")) / 2, top + n * cell + 32);
        Graphics2D r = (Graphics2D) g.create(); r.rotate(-Math.PI / 2, 12, top + n * cell / 2.0);
        r.drawString("Referencia", 12 - fm.stringWidth("Referencia") / 2, top + n * cell / 2 + 4); r.dispose();
    }
}
