package neurosignal.visualization;

import neurosignal.playback.SynchronizedCursor;

import java.awt.*;
import java.awt.geom.Path2D;

/** Hipnograma (referencia y, opcionalmente, estimado). Orden vertical: W, REM, N1, N2, N3. */
public class HypnogramViewer extends PlotPanel implements SynchronizedCursor.Listener {
    private int[] truth, predicted; private double epochSec = 30, cursor = -1;
    private static final int[] LEVEL = {4, 2, 1, 0, 3};   // clase -> nivel (W, N1, N2, N3, REM)
    private static final String[] LABELS = {"N3", "N2", "N1", "REM", "W"};

    public HypnogramViewer() { title = "Hipnograma"; setPreferredSize(new Dimension(640, 170)); }
    public void setData(int[] truth, int[] predicted, double epochSec) { this.truth = truth; this.predicted = predicted; this.epochSec = epochSec; repaint(); }
    @Override public void cursorMoved(double t) { cursor = t; repaint(); }

    private void trace(Graphics2D g, int[] st, Axes a, Color c, float width) {
        g.setColor(c); g.setStroke(new BasicStroke(width));
        Path2D.Double p = new Path2D.Double(); boolean open = false; double prevY = 0;
        for (int e = 0; e < st.length; e++) {
            if (st[e] < 0) { open = false; continue; }
            double y = a.Y(LEVEL[st[e]]);
            double xa = a.X(e * epochSec / unit), xb = a.X((e + 1) * epochSec / unit);
            if (!open) { p.moveTo(xa, y); open = true; } else p.lineTo(xa, y);
            p.lineTo(xb, y); prevY = y;
        }
        g.draw(p); g.setStroke(new BasicStroke(1f));
    }
    private double unit = 3600;

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        int px = 62, py = 24, pw = Math.max(10, w - 82), ph = Math.max(10, h - 24 - 38);
        int n = truth == null ? (predicted == null ? 0 : predicted.length) : truth.length;
        double dur = Math.max(1, n * epochSec);
        unit = dur > 7200 ? 3600 : 60;
        Axes a = new Axes(px, py, pw, ph, 0, dur / unit, -0.5, 4.5, false, false);
        g.setColor(Axes.GRID);
        for (int l = 0; l <= 4; l++) g.drawLine(px, (int) a.Y(l), px + pw, (int) a.Y(l));
        g.setFont(Axes.FONT_SM); g.setColor(Axes.TEXT);
        for (int l = 0; l <= 4; l++) g.drawString(LABELS[l], px - 34, (int) a.Y(l) + 4);
        a.drawFrame(g, unit == 3600 ? "Tiempo (h)" : "Tiempo (min)", "", false, true, false);
        if (truth != null) trace(g, truth, a, PALETTE[0], 1.8f);
        if (predicted != null) trace(g, predicted, a, new Color(0xD9541E), 1.2f);
        if (truth != null && predicted != null) legend(g, px + pw - 6, py + 14, new String[]{"Referencia", "Estimado (HMM)"}, new Color[]{PALETTE[0], new Color(0xD9541E)});
        if (cursor >= 0) { int cx = (int) a.X(cursor / unit); g.setColor(new Color(0xD62828)); g.setStroke(new BasicStroke(1.5f)); g.drawLine(cx, py, cx, py + ph); g.setStroke(new BasicStroke(1f)); }
    }
}
