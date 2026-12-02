package neurosignal.visualization;

import java.awt.*;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/** Ejes cartesianos con ticks "agradables" (lineales o logarítmicos). */
public final class Axes {
    public static final Color GRID = new Color(0xE3E6EA), AXIS = new Color(0x444B55), TEXT = new Color(0x2A2F36);
    public static final Font FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11), FONT_SM = new Font(Font.SANS_SERIF, Font.PLAIN, 10), FONT_B = new Font(Font.SANS_SERIF, Font.BOLD, 12);
    public final int px, py, pw, ph;
    public double x0, x1, y0, y1; public boolean logX, logY;

    public Axes(int px, int py, int pw, int ph, double x0, double x1, double y0, double y1, boolean logX, boolean logY) {
        this.px = px; this.py = py; this.pw = pw; this.ph = ph; this.x0 = x0; this.x1 = x1; this.y0 = y0; this.y1 = y1; this.logX = logX; this.logY = logY;
    }
    public double X(double x) { double a = logX ? Math.log10(Math.max(x, 1e-300)) : x, lo = logX ? Math.log10(x0) : x0, hi = logX ? Math.log10(x1) : x1; return px + (a - lo) / (hi - lo) * pw; }
    public double Y(double y) { double a = logY ? Math.log10(Math.max(y, 1e-300)) : y, lo = logY ? Math.log10(y0) : y0, hi = logY ? Math.log10(y1) : y1; return py + ph - (a - lo) / (hi - lo) * ph; }

    public static double niceStep(double range, int target) {
        double raw = range / Math.max(1, target), mag = Math.pow(10, Math.floor(Math.log10(raw))), r = raw / mag;
        return (r < 1.5 ? 1 : r < 3 ? 2 : r < 7 ? 5 : 10) * mag;
    }
    public static List<Double> ticks(double lo, double hi, boolean log, int target) {
        List<Double> t = new ArrayList<>();
        if (log) { for (int e = (int) Math.floor(Math.log10(lo)); e <= Math.ceil(Math.log10(hi)); e++) { double v = Math.pow(10, e); if (v >= lo * 0.999 && v <= hi * 1.001) t.add(v); } }
        else { double s = niceStep(hi - lo, target); for (double v = Math.ceil(lo / s) * s; v <= hi + 1e-9 * s; v += s) t.add(Math.abs(v) < 1e-12 * s ? 0.0 : v); }
        return t;
    }
    public static String fmt(double v) {
        double a = Math.abs(v);
        if (a == 0) return "0";
        if (a >= 1e4 || a < 1e-2) return String.format("%.0e", v).replace("e+0", "e").replace("e-0", "e-").replace("e+", "e");
        if (a >= 100 || v == Math.rint(v)) return String.format("%.0f", v);
        return a >= 10 ? String.format("%.1f", v) : String.format("%.2f", v);
    }

    public void drawFrame(Graphics2D g, String xLabel, String yLabel, boolean grid, boolean xTicks, boolean yTicks) {
        g.setFont(FONT_SM);
        FontMetrics fm = g.getFontMetrics();
        if (grid) {
            g.setColor(GRID);
            if (xTicks) for (double t : ticks(x0, x1, logX, 8)) { double x = X(t); g.draw(new Line2D.Double(x, py, x, py + ph)); }
            if (yTicks) for (double t : ticks(y0, y1, logY, 6)) { double y = Y(t); g.draw(new Line2D.Double(px, y, px + pw, y)); }
        }
        g.setColor(AXIS);
        g.drawRect(px, py, pw, ph);
        g.setColor(TEXT);
        if (xTicks) for (double t : ticks(x0, x1, logX, 8)) { String s = fmt(t); g.drawString(s, (int) (X(t) - fm.stringWidth(s) / 2.0), py + ph + 13); }
        if (yTicks) for (double t : ticks(y0, y1, logY, 6)) { String s = fmt(t); g.drawString(s, px - 5 - fm.stringWidth(s), (int) (Y(t) + 4)); }
        g.setFont(FONT);
        fm = g.getFontMetrics();
        if (xLabel != null && !xLabel.isEmpty()) g.drawString(xLabel, px + (pw - fm.stringWidth(xLabel)) / 2, py + ph + 30);
        if (yLabel != null && !yLabel.isEmpty()) {
            Graphics2D r = (Graphics2D) g.create();
            r.rotate(-Math.PI / 2, 12, py + ph / 2.0);
            r.drawString(yLabel, 12 - fm.stringWidth(yLabel) / 2, py + ph / 2 + 4);
            r.dispose();
        }
    }
}
