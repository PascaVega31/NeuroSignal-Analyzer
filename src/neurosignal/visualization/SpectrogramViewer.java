package neurosignal.visualization;

import neurosignal.analysis.SpectrogramGenerator.Spectrogram;
import neurosignal.playback.SynchronizedCursor;
import neurosignal.util.Stats;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Espectrograma (tiempo-frecuencia) con cursor sincronizado. */
public class SpectrogramViewer extends PlotPanel implements SynchronizedCursor.Listener {
    private Spectrogram sg; private BufferedImage img; private double cursor = -1;
    public SpectrogramViewer() { title = "Espectrograma"; setPreferredSize(new Dimension(640, 220)); }

    public void setSpectrogram(Spectrogram s) {
        sg = s;
        if (s == null || s.powerDb().length == 0) { img = null; repaint(); return; }
        int T = s.powerDb().length, F = s.freqs().length;
        double[] all = new double[T * F]; int k = 0;
        for (double[] r : s.powerDb()) for (double v : r) all[k++] = v;
        double lo = Stats.percentile(all, 2), hi = Stats.percentile(all, 99.5);
        img = new BufferedImage(T, F, BufferedImage.TYPE_INT_RGB);
        for (int t = 0; t < T; t++) for (int f = 0; f < F; f++) img.setRGB(t, F - 1 - f, viridis((s.powerDb()[t][f] - lo) / (hi - lo)).getRGB());
        repaint();
    }
    @Override public void cursorMoved(double t) { cursor = t; repaint(); }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        int px = 62, py = 26, pw = Math.max(10, w - 82), ph = Math.max(10, h - 26 - 42);
        if (sg == null || img == null) { g.setColor(Axes.TEXT); g.drawString("Sin datos", px + 10, py + 20); return; }
        double dur = sg.times()[sg.times().length - 1], fmax = sg.freqs()[sg.freqs().length - 1];
        boolean hours = dur > 7200; double div = hours ? 3600 : 60;   // misma regla que el hipnograma
        g.drawImage(img, px, py, pw, ph, null);
        Axes a = new Axes(px, py, pw, ph, 0, dur / div, 0, fmax, false, false);
        a.drawFrame(g, hours ? "Tiempo (h)" : "Tiempo (min)", "Frecuencia (Hz)", false, true, true);
        if (cursor >= 0) { int cx = (int) a.X(cursor / div); g.setColor(Color.WHITE); g.setStroke(new BasicStroke(1.5f)); g.drawLine(cx, py, cx, py + ph); g.setStroke(new BasicStroke(1f)); }
    }
}
