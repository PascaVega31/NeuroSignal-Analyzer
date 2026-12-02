package neurosignal.visualization;

import java.awt.*;

/** Gráfico de barras agrupadas (categorías × series) con eje y lineal o logarítmico. */
public class ComparisonViewer extends PlotPanel {
    private String[] categories = {}, seriesNames = {}; private double[][] values = new double[0][0];   // [serie][categoría]
    private String yLabel = ""; private boolean log;
    public ComparisonViewer() { title = "Comparación"; }
    public void setData(String title, String yLabel, String[] categories, String[] seriesNames, double[][] values, boolean logScale) {
        this.title = title; this.yLabel = yLabel; this.categories = categories; this.seriesNames = seriesNames; this.values = values; this.log = logScale; repaint();
    }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        int px = 66, py = 28, pw = Math.max(10, w - 86), ph = Math.max(10, h - 28 - 44);
        double hi = 0, lo = Double.MAX_VALUE;
        for (double[] s : values) for (double v : s) { if (!Double.isNaN(v)) { hi = Math.max(hi, v); if (v > 0) lo = Math.min(lo, v); } }
        if (hi <= 0) hi = 1;
        double y0, y1;
        if (log) { y0 = Math.pow(10, Math.floor(Math.log10(lo == Double.MAX_VALUE ? 1e-3 : lo))); y1 = Math.pow(10, Math.ceil(Math.log10(hi))); if (y1 <= y0) y1 = y0 * 10; }
        else { y0 = 0; y1 = hi * 1.15; }
        Axes a = new Axes(px, py, pw, ph, 0, 1, y0, y1, false, log);
        a.drawFrame(g, "", yLabel, true, false, true);
        int nc = categories.length, ns = seriesNames.length; if (nc == 0 || ns == 0) return;
        double gw = pw / (double) nc, bw = gw * 0.72 / ns;
        g.setFont(Axes.FONT_SM); FontMetrics fm = g.getFontMetrics();
        for (int c = 0; c < nc; c++) {
            double gx = px + c * gw + gw * 0.14;
            for (int s = 0; s < ns; s++) {
                double v = values[s][c]; if (Double.isNaN(v)) continue;
                double top = a.Y(Math.max(v, y0)), base = log ? a.Y(y0) : a.Y(0);
                g.setColor(PALETTE[s % PALETTE.length]);
                g.fillRect((int) (gx + s * bw), (int) top, Math.max(2, (int) bw - 2), (int) Math.max(1, base - top));
                String t = Axes.fmt(v); g.setColor(Axes.TEXT);
                g.drawString(t, (int) (gx + s * bw + bw / 2 - fm.stringWidth(t) / 2), (int) top - 3);
            }
            g.setColor(Axes.TEXT);
            String cat = categories[c]; g.drawString(cat, (int) (px + c * gw + gw / 2 - fm.stringWidth(cat) / 2), py + ph + 14);
        }
        if (ns > 1) { Color[] cols = new Color[ns]; for (int i = 0; i < ns; i++) cols[i] = PALETTE[i % PALETTE.length]; legend(g, px + pw - 6, py + 16, seriesNames, cols); }
    }
}
