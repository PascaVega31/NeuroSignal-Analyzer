package neurosignal.visualization;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** Gráfica de líneas genérica con ejes lineales/log y marcadores opcionales. */
public class LinePlotViewer extends PlotPanel {
    public record Series(String name, double[] x, double[] y, Color color, boolean markers) {}
    protected final List<Series> series = new ArrayList<>();
    protected String xLabel = "", yLabel = "";
    protected boolean logX, logY;
    protected double[] xRange, yRange;

    public void setSeries(List<Series> s) { series.clear(); series.addAll(s); repaint(); }
    public void setLabels(String x, String y) { xLabel = x; yLabel = y; repaint(); }
    public void setLog(boolean lx, boolean ly) { logX = lx; logY = ly; repaint(); }
    public void setRanges(double[] xr, double[] yr) { xRange = xr; yRange = yr; repaint(); }

    protected double[] extent(boolean isX, boolean log) {
        double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
        for (Series s : series) for (double v : isX ? s.x() : s.y()) { if (Double.isNaN(v) || (log && v <= 0)) continue; lo = Math.min(lo, v); hi = Math.max(hi, v); }
        if (lo > hi) { lo = 0; hi = 1; }
        if (hi == lo) hi = lo + 1;
        return new double[]{lo, hi};
    }

    protected Axes buildAxes(int w, int h) {
        double[] xe = xRange != null ? xRange : extent(true, logX), ye = yRange != null ? yRange : extent(false, logY);
        if (yRange == null) {
            if (logY) { ye[0] = Math.pow(10, Math.floor(Math.log10(ye[0]))); ye[1] = Math.pow(10, Math.ceil(Math.log10(ye[1]))); if (ye[0] == ye[1]) ye[1] *= 10; }
            else { double pad = 0.05 * (ye[1] - ye[0]); ye[0] -= pad; ye[1] += pad; }
        }
        if (xRange == null && logX) { xe[0] = Math.pow(10, Math.floor(Math.log10(xe[0]))); xe[1] = Math.pow(10, Math.ceil(Math.log10(xe[1]))); if (xe[0] == xe[1]) xe[1] *= 10; }
        return new Axes(62, 28, Math.max(10, w - 82), Math.max(10, h - 28 - 44), xe[0], xe[1], ye[0], ye[1], logX, logY);
    }

    protected void drawSeries(Graphics2D g, Axes a) {
        Shape clip = g.getClip(); g.clipRect(a.px, a.py, a.pw, a.ph);
        for (int k = 0; k < series.size(); k++) {
            Series s = series.get(k); Color c = s.color() != null ? s.color() : PALETTE[k % PALETTE.length];
            g.setColor(c); g.setStroke(new BasicStroke(1.5f));
            Path2D.Double p = new Path2D.Double(); boolean first = true;
            for (int i = 0; i < s.x().length; i++) {
                if (Double.isNaN(s.y()[i]) || (logY && s.y()[i] <= 0) || (logX && s.x()[i] <= 0)) { first = true; continue; }
                double X = a.X(s.x()[i]), Y = a.Y(s.y()[i]);
                if (first) { p.moveTo(X, Y); first = false; } else p.lineTo(X, Y);
                if (s.markers()) g.fillOval((int) X - 3, (int) Y - 3, 6, 6);
            }
            g.draw(p);
        }
        g.setStroke(new BasicStroke(1f)); g.setClip(clip);
    }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        Axes a = buildAxes(w, h);
        a.drawFrame(g, xLabel, yLabel, true, true, true);
        drawSeries(g, a);
        if (series.size() > 1 || (series.size() == 1 && series.get(0).name() != null && !series.get(0).name().isEmpty())) {
            String[] n = new String[series.size()]; Color[] c = new Color[series.size()];
            for (int i = 0; i < n.length; i++) { n[i] = series.get(i).name(); c[i] = series.get(i).color() != null ? series.get(i).color() : PALETTE[i % PALETTE.length]; }
            legend(g, a.px + a.pw - 6, a.py + 16, n, c);
        }
    }
}
