package neurosignal.visualization;

import neurosignal.model.EEGChannel;
import neurosignal.playback.SynchronizedCursor;
import neurosignal.util.Stats;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** Visor de EEG multicanal por ventanas (una época = una ventana) con cursor sincronizado. */
public class EEGViewer extends PlotPanel implements SynchronizedCursor.Listener {
    private final List<EEGChannel> channels = new ArrayList<>();
    private double t0 = 0, win = 30, cursor = -1;
    private double fixedScaleUv = 0;   // 0 = autoescala

    public EEGViewer() { title = "EEG"; }
    public void setChannels(List<EEGChannel> ch) { channels.clear(); channels.addAll(ch); repaint(); }
    public void setWindow(double start, double length) { t0 = Math.max(0, start); win = length; repaint(); }
    public void setFixedScale(double uv) { fixedScaleUv = uv; repaint(); }
    public double windowStart() { return t0; }
    public void setCursor(double t) { cursor = t; repaint(); }

    @Override public void cursorMoved(double t) {
        cursor = t;
        if (t < t0 || t >= t0 + win) t0 = Math.floor(t / win) * win;
        repaint();
    }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        int px = 70, py = 28, pw = Math.max(10, w - 90), ph = Math.max(10, h - 28 - 40);
        Axes frame = new Axes(px, py, pw, ph, t0, t0 + win, 0, 1, false, false);
        int n = Math.max(1, channels.size()), lane = ph / n;
        g.setFont(Axes.FONT_SM);
        for (int c = 0; c < channels.size(); c++) {
            EEGChannel ch = channels.get(c); double fs = ch.sampleRate();
            int i0 = (int) Math.max(0, Math.floor(t0 * fs)), i1 = (int) Math.min(ch.length(), Math.ceil((t0 + win) * fs));
            if (i1 <= i0) continue;
            double[] seg = java.util.Arrays.copyOfRange(ch.samples(), i0, i1);
            double scale = fixedScaleUv > 0 ? fixedScaleUv : Math.max(30, 1.15 * Stats.percentile(absArr(seg), 99));
            int top = py + c * lane, mid = top + lane / 2;
            g.setColor(Axes.GRID); g.drawLine(px, mid, px + pw, mid);
            g.setColor(PALETTE[c % PALETTE.length]); g.setStroke(new BasicStroke(1f));
            Path2D.Double p = new Path2D.Double();
            int px0 = -1; double mn = 0, mx = 0; boolean any = false;
            for (int i = 0; i < seg.length; i++) {
                double X = px + (i / (double) (seg.length - 1)) * pw * ((i1 - i0) / (win * fs));
                int col = (int) X;
                double Y = mid - seg[i] / scale * (lane / 2.0 - 3);
                if (seg.length > 4 * pw) {              // min/max por columna
                    if (col != px0) { if (any) { p.lineTo(px0, mn); p.lineTo(px0, mx); } px0 = col; mn = mx = Y; if (!any) p.moveTo(col, Y); any = true; }
                    else { mn = Math.min(mn, Y); mx = Math.max(mx, Y); }
                } else { if (i == 0) p.moveTo(X, Y); else p.lineTo(X, Y); }
            }
            g.draw(p);
            g.setColor(Axes.TEXT);
            g.drawString(ch.label().replace("EEG ", ""), 4, mid - 2);
            g.drawString("±" + (int) scale + " " + ch.unit(), 4, mid + 11);
            g.setColor(Axes.AXIS); g.drawLine(px, top + lane, px + pw, top + lane);
        }
        frame.drawFrame(g, "Tiempo (s)", "", false, true, false);
        if (cursor >= t0 && cursor <= t0 + win) {
            int cx = (int) frame.X(cursor);
            g.setColor(new Color(0xD62828)); g.setStroke(new BasicStroke(1.5f)); g.drawLine(cx, py, cx, py + ph); g.setStroke(new BasicStroke(1f));
        }
    }
    private static double[] absArr(double[] x) { double[] a = new double[x.length]; for (int i = 0; i < x.length; i++) a[i] = Math.abs(x[i]); return a; }
}
