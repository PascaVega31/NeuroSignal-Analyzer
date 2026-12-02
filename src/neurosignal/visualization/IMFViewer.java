package neurosignal.visualization;

import neurosignal.numerical.emd.EMDResult;
import neurosignal.util.Stats;

import java.awt.*;
import java.awt.geom.Path2D;

/** Componentes de EMD apilados: señal, IMF 1..n y residuo. */
public class IMFViewer extends PlotPanel {
    private EMDResult res; private double fs = 100;
    public IMFViewer() { title = "Descomposición EMD"; setPreferredSize(new Dimension(640, 480)); }
    public void setResult(EMDResult r, double fs) { res = r; this.fs = fs; repaint(); }

    static void lane(Graphics2D g, double[] y, Color c, int px, int top, int pw, int lh, double dur, String label, String sub) {
        double mx = Math.max(1e-9, Stats.percentile(abs(y), 99.5)) * 1.1; int mid = top + lh / 2;
        g.setColor(Axes.GRID); g.drawLine(px, mid, px + pw, mid);
        g.setColor(c); g.setStroke(new BasicStroke(1f));
        Path2D.Double p = new Path2D.Double(); int step = Math.max(1, y.length / (2 * pw));
        for (int i = 0; i < y.length; i += step) { double X = px + (double) i / (y.length - 1) * pw, Y = mid - Math.max(-1, Math.min(1, y[i] / mx)) * (lh / 2.0 - 2); if (i == 0) p.moveTo(X, Y); else p.lineTo(X, Y); }
        g.draw(p);
        g.setFont(Axes.FONT_SM); g.setColor(Axes.TEXT); g.drawString(label, px - 80, mid - 1); g.drawString(sub, px - 80, mid + 11);
        g.setColor(Axes.AXIS); g.drawLine(px, top + lh, px + pw, top + lh);
    }
    static double[] abs(double[] x) { double[] a = new double[x.length]; for (int i = 0; i < x.length; i++) a[i] = Math.abs(x[i]); return a; }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        if (res == null) { g.drawString("Sin datos", 20, 50); return; }
        int px = 84, py = 26, pw = Math.max(10, w - 104), ph = Math.max(10, h - 26 - 40);
        int n = res.numImfs() + 2, lh = ph / n; double dur = res.getOriginal().length / fs;
        double[] fr = res.dominantFrequencies();
        lane(g, res.getOriginal(), Axes.TEXT, px, py, pw, lh, dur, "Señal", "");
        for (int k = 0; k < res.numImfs(); k++) lane(g, res.getImfs()[k], PALETTE[k % PALETTE.length], px, py + (k + 1) * lh, pw, lh, dur, "IMF " + (k + 1), String.format("%.1f Hz", fr[k]));
        lane(g, res.getResidue(), new Color(0x666666), px, py + (n - 1) * lh, pw, lh, dur, "Residuo", "");
        new Axes(px, py, pw, lh * n, 0, dur, 0, 1, false, false).drawFrame(g, "Tiempo (s)", "", false, true, false);
    }
}
