package neurosignal.visualization;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Base de todos los visores: dibujo propio con anti-aliasing; renderizable fuera de pantalla para los informes PDF. */
public abstract class PlotPanel extends JPanel {
    public static final Color[] PALETTE = {new Color(0x1F6FB2), new Color(0xD9541E), new Color(0x2E9E5B), new Color(0x8E44AD), new Color(0xC9A227), new Color(0x17A2B8)};
    protected String title = "";

    protected PlotPanel() { setBackground(Color.WHITE); setPreferredSize(new Dimension(640, 320)); }
    public void setTitle(String t) { title = t; repaint(); }

    protected abstract void drawContent(Graphics2D g, int w, int h);

    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        prepare(g);
        drawContent(g, getWidth(), getHeight());
        g.dispose();
    }
    private static void prepare(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(Axes.FONT);
    }

    /** Renderiza el visor en una imagen (para PDF). Usa el estado actual del visor. */
    public BufferedImage render(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        prepare(g);
        g.setColor(Color.WHITE); g.fillRect(0, 0, w, h);
        drawContent(g, w, h);
        g.dispose();
        return img;
    }

    /** Renderizado de alta resolución: tamaño lógico w x h, píxeles w*scale x h*scale. */
    public BufferedImage renderScaled(int w, int h, double scale) {
        BufferedImage img = new BufferedImage((int) (w * scale), (int) (h * scale), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        prepare(g);
        g.setColor(Color.WHITE); g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.scale(scale, scale);
        drawContent(g, w, h);
        g.dispose();
        return img;
    }

    protected void drawTitle(Graphics2D g, int w) {
        if (title == null || title.isEmpty()) return;
        g.setFont(Axes.FONT_B); g.setColor(Axes.TEXT);
        g.drawString(title, 10, 18);
        g.setFont(Axes.FONT);
    }

    protected void legend(Graphics2D g, int x, int y, String[] names, Color[] colors) {
        g.setFont(Axes.FONT_SM); FontMetrics fm = g.getFontMetrics();
        int maxW = 0; for (String n : names) maxW = Math.max(maxW, fm.stringWidth(n));
        int bx = x - maxW - 28;
        g.setColor(new Color(255, 255, 255, 220)); g.fillRect(bx - 4, y - 12, maxW + 36, names.length * 15 + 4);
        for (int i = 0; i < names.length; i++) {
            g.setColor(colors[i % colors.length]); g.fillRect(bx, y + i * 15 - 6, 14, 4);
            g.setColor(Axes.TEXT); g.drawString(names[i], bx + 20, y + i * 15);
        }
    }

    public static Color viridis(double t) {
        t = Math.max(0, Math.min(1, t));
        double[][] c = {{68, 1, 84}, {59, 82, 139}, {33, 145, 140}, {94, 201, 98}, {253, 231, 37}};
        double p = t * (c.length - 1); int i = Math.min(c.length - 2, (int) p); double f = p - i;
        return new Color((int) (c[i][0] + f * (c[i + 1][0] - c[i][0])), (int) (c[i][1] + f * (c[i + 1][1] - c[i][1])), (int) (c[i][2] + f * (c[i + 1][2] - c[i][2])));
    }
}
