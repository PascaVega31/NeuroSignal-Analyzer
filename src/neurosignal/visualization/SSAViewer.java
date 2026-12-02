package neurosignal.visualization;

import neurosignal.numerical.ssa.SSAResult;

import java.awt.*;
import java.awt.geom.Path2D;

/** Espectro singular (izquierda) y componentes/reconstrucciones (derecha). */
public class SSAViewer extends PlotPanel {
    private SSAResult res; private double fs = 100;
    public SSAViewer() { title = "Análisis de espectro singular"; setPreferredSize(new Dimension(640, 480)); }
    public void setResult(SSAResult r, double fs) { res = r; this.fs = fs; repaint(); }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        if (res == null) { g.drawString("Sin datos", 20, 50); return; }
        int leftW = (int) (w * 0.36);
        // espectro singular
        double[] sv = res.getSingularValues(); int m = Math.min(30, sv.length);
        double lo = Double.MAX_VALUE, hi = 0; for (int i = 0; i < m; i++) { lo = Math.min(lo, Math.max(sv[i], 1e-12)); hi = Math.max(hi, sv[i]); }
        lo = Math.pow(10, Math.floor(Math.log10(lo))); hi = Math.pow(10, Math.ceil(Math.log10(hi))); if (hi <= lo) hi = lo * 10;
        Axes a = new Axes(58, 30, leftW - 70, h - 30 - 44, 0.5, m + 0.5, lo, hi, false, true);
        a.drawFrame(g, "Índice del componente", "Valor singular", true, true, true);
        g.setColor(PALETTE[0]); g.setStroke(new BasicStroke(1.5f));
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < m; i++) { double X = a.X(i + 1), Y = a.Y(Math.max(sv[i], lo)); if (i == 0) p.moveTo(X, Y); else p.lineTo(X, Y); }
        g.draw(p);
        for (int i = 0; i < m; i++) g.fillOval((int) a.X(i + 1) - 3, (int) a.Y(Math.max(sv[i], lo)) - 3, 6, 6);
        g.setStroke(new BasicStroke(1f));
        // componentes
        int px = leftW + 70, pw = Math.max(10, w - px - 20), py = 30, ph = h - 30 - 40;
        int nl = 1 + Math.min(4, res.computedComponents()) + 1, lh = ph / nl; double dur = res.getOriginal().length / fs;
        IMFViewer.lane(g, res.getOriginal(), Axes.TEXT, px, py, pw, lh, dur, "Señal", "");
        for (int k = 0; k < Math.min(4, res.computedComponents()); k++)
            IMFViewer.lane(g, res.getElementaryComponents()[k], PALETTE[k % PALETTE.length], px, py + (k + 1) * lh, pw, lh, dur, "C" + (k + 1), String.format("%.1f Hz", res.getDominantFrequencies()[k]));
        int[] sig = res.getGroups().get(0).indices();
        IMFViewer.lane(g, res.reconstruct(sig), new Color(0x666666), px, py + (nl - 1) * lh, pw, lh, dur, "Señal 99%", sig.length + " comp.");
        new Axes(px, py, pw, lh * nl, 0, dur, 0, 1, false, false).drawFrame(g, "Tiempo (s)", "", false, true, false);
    }
}
