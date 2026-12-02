package neurosignal.reporting;

import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.DeflaterOutputStream;

/**
 * Constructor de PDF 1.4 sin dependencias: texto (Helvetica/Courier estándar), tablas con ajuste de línea,
 * imágenes JPEG (DCTDecode) y paginación "Página X / Y". Las gráficas se incrustan en alta resolución.
 */
public class PDFDocumentBuilder {
    public static final double W = 595, H = 842, ML = 50, MR = 50, MT = 56, MB = 56;
    private static final int[] HELV = {278,278,355,556,556,889,667,191,333,333,389,584,278,333,278,278,556,556,556,556,556,556,556,556,556,556,278,278,584,584,584,556,
            1015,667,667,722,722,667,611,778,722,278,500,667,556,833,722,778,667,778,722,667,611,722,667,944,667,667,611,278,278,278,469,556,
            333,556,556,500,556,556,278,556,556,222,222,500,222,833,556,556,556,556,333,500,278,556,500,722,500,500,500,334,260,334,584};

    private static class Page { final StringBuilder c = new StringBuilder(); final List<BufferedImage> imgs = new ArrayList<>(); }
    private final List<Page> pages = new ArrayList<>();
    private Page cur; private double y;
    private final String footerLeft, title;

    public PDFDocumentBuilder(String title, String footerLeft) { this.title = title; this.footerLeft = footerLeft; newPage(); }

    public void newPage() { cur = new Page(); pages.add(cur); y = MT; }
    public double contentWidth() { return W - ML - MR; }
    public void ensureSpace(double h) { if (y + h > H - MB) newPage(); }
    public void spacer(double h) { y += h; }

    // ---------- texto ----------
    static String sanitize(String s) {
        if (s == null) return "";
        return s.replace("→", "->").replace("≥", ">=").replace("≤", "<=").replace("≈", "~").replace("∫", "Int").replace("∑", "sum").replace("Σ", "Sigma")
                .replace("α", "alpha").replace("δ", "delta").replace("θ", "theta").replace("σ", "sigma").replace("β", "beta").replace("λ", "lambda").replace("π", "pi")
                .replace("²", "^2").replace("×", "x").replace("−", "-").replace("’", "'").replace("“", "\"").replace("”", "\"").replace("…", "...").replace("−", "-").replace("\u00A0", " ");
    }
    private static String enc(String s) {
        String t = sanitize(s);
        return new String(t.getBytes(java.nio.charset.Charset.forName("windows-1252")), StandardCharsets.ISO_8859_1);
    }
    private static String esc(String s) { return enc(s).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)"); }

    public static double textWidth(String s, boolean bold, boolean mono, double size) {
        double w = 0;
        for (char ch : sanitize(s).toCharArray()) {
            if (mono) w += 600; else w += (ch >= 32 && ch <= 126) ? HELV[ch - 32] : 556;
        }
        return w * size / 1000.0 * (bold && !mono ? 1.05 : 1.0);
    }

    private void text(int font, double size, double x, double yTop, String s, double r, double g, double b) {
        cur.c.append(String.format(Locale.ROOT, "BT /F%d %.2f Tf %.3f %.3f %.3f rg %.2f %.2f Td (%s) Tj ET\n", font, size, r, g, b, x, H - yTop, esc(s)));
    }

    public List<String> wrap(String s, double maxW, boolean bold, boolean mono, double size) {
        List<String> out = new ArrayList<>();
        for (String para : sanitize(s).split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String trial = line.length() == 0 ? word : line + " " + word;
                if (textWidth(trial, bold, mono, size) <= maxW || line.length() == 0) line = new StringBuilder(trial);
                else { out.add(line.toString()); line = new StringBuilder(word); }
                while (textWidth(line.toString(), bold, mono, size) > maxW && line.length() > 1) {   // palabra más larga que la línea
                    int k = line.length() - 1; while (k > 1 && textWidth(line.substring(0, k), bold, mono, size) > maxW) k--;
                    out.add(line.substring(0, k)); line = new StringBuilder(line.substring(k));
                }
            }
            out.add(line.toString());
        }
        return out;
    }

    public void title(String t, String subtitle) {
        rect(ML, y, contentWidth(), 4, 0.12, 0.44, 0.70); y += 22;
        text(2, 22, ML, y + 12, t, 0.08, 0.12, 0.20); y += 30;
        if (subtitle != null) { text(1, 11, ML, y + 4, subtitle, 0.35, 0.38, 0.42); y += 20; }
    }
    public void heading1(String t) { ensureSpace(60); y += 12; rect(ML, y - 2, 4, 17, 0.12, 0.44, 0.70); text(2, 14, ML + 10, y + 11, t, 0.08, 0.12, 0.20); y += 26; }
    public void heading2(String t) { ensureSpace(40); y += 6; text(2, 11, ML, y + 9, t, 0.12, 0.30, 0.50); y += 18; }

    public void paragraph(String s) { block(s, 10, false, false, 0, 0, 0.17, 0.17, 0.2); }
    public void code(String s) { block(s, 8.5, false, true, 8, 0.1, 0.1, 0.12, 0.96); }
    public void caption(String s) { block(s, 8.5, false, false, 0, 0.4, 0.42, 0.46, -1); y += 2; }

    private void block(String s, double size, boolean bold, boolean mono, double pad, double r, double g, double b, double bg) {
        double lh = size * 1.35;
        List<String> lines = wrap(s, contentWidth() - 2 * pad, bold, mono, size);
        for (String ln : lines) {
            ensureSpace(lh + 2);
            if (mono && pad > 0) rect(ML, y - 1, contentWidth(), lh + 1, 0.95, 0.96, 0.97);
            text(mono ? 3 : (bold ? 2 : 1), size, ML + pad, y + size, ln, r, g, b); y += lh;
        }
        y += 4;
    }

    public void bullets(List<String> items) {
        double size = 10, lh = size * 1.35;
        for (String it : items) {
            List<String> lines = wrap(it, contentWidth() - 16, false, false, size);
            for (int i = 0; i < lines.size(); i++) {
                ensureSpace(lh + 2);
                if (i == 0) rect(ML + 4, y + 4, 3, 3, 0.12, 0.44, 0.70);
                text(1, size, ML + 14, y + size, lines.get(i), 0.17, 0.17, 0.2); y += lh;
            }
        }
        y += 4;
    }

    private void rect(double x, double yTop, double w, double h, double r, double g, double b) {
        cur.c.append(String.format(Locale.ROOT, "%.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f\n", r, g, b, x, H - yTop - h, w, h));
    }
    private void line(double x1, double y1, double x2, double y2, double gray) {
        cur.c.append(String.format(Locale.ROOT, "%.2f G 0.5 w %.2f %.2f m %.2f %.2f l S\n", gray, x1, H - y1, x2, H - y2));
    }

    // ---------- tablas ----------
    public void table(String[] headers, List<String[]> rows, double[] fractions) {
        double size = 8.5, lh = size * 1.3, pad = 4, tw = contentWidth();
        double[] cw = new double[headers.length];
        if (fractions == null) Arrays.fill(cw, tw / headers.length); else for (int i = 0; i < cw.length; i++) cw[i] = tw * fractions[i];
        drawRow(headers, cw, size, lh, pad, true, 0);
        int n = 0;
        for (String[] r : rows) {
            double h = rowHeight(r, cw, size, lh, pad);
            if (y + h > H - MB) { newPage(); drawRow(headers, cw, size, lh, pad, true, 0); }
            drawRow(r, cw, size, lh, pad, false, n++);
        }
        y += 8;
    }
    private double rowHeight(String[] cells, double[] cw, double size, double lh, double pad) {
        int max = 1;
        for (int i = 0; i < cells.length; i++) max = Math.max(max, wrap(cells[i], cw[i] - 2 * pad, false, false, size).size());
        return max * lh + 2 * pad - 2;
    }
    private void drawRow(String[] cells, double[] cw, double size, double lh, double pad, boolean header, int idx) {
        double h = rowHeight(cells, cw, size, lh, pad);
        ensureSpace(h);
        double x = ML;
        if (header) rect(ML, y, contentWidth(), h, 0.16, 0.36, 0.58); else if (idx % 2 == 1) rect(ML, y, contentWidth(), h, 0.95, 0.96, 0.98);
        for (int i = 0; i < cells.length; i++) {
            List<String> lines = wrap(cells[i], cw[i] - 2 * pad, header, false, size);
            for (int k = 0; k < lines.size(); k++)
                text(header ? 2 : 1, size, x + pad, y + pad + size + k * lh - 1, lines.get(k), header ? 1 : 0.1, header ? 1 : 0.1, header ? 1 : 0.12);
            x += cw[i];
        }
        line(ML, y + h, ML + contentWidth(), y + h, 0.8);
        y += h;
    }

    // ---------- imágenes ----------
    public void image(BufferedImage img, double widthPt) {
        double w = Math.min(widthPt, contentWidth()), h = w * img.getHeight() / img.getWidth();
        ensureSpace(h + 6);
        cur.imgs.add(img);
        int n = cur.imgs.size();
        double x = ML + (contentWidth() - w) / 2;
        cur.c.append(String.format(Locale.ROOT, "q %.2f 0 0 %.2f %.2f %.2f cm /Im%d Do Q\n", w, h, x, H - y - h, n));
        y += h + 4;
    }

    // ---------- salida ----------
    private static byte[] jpeg(BufferedImage img) throws IOException {
        ImageWriter wr = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam p = wr.getDefaultWriteParam(); p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(0.92f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream os = new MemoryCacheImageOutputStream(bo)) { wr.setOutput(os); wr.write(null, new IIOImage(img, null, null), p); }
        wr.dispose();
        return bo.toByteArray();
    }
    private static byte[] deflate(byte[] d) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (DeflaterOutputStream z = new DeflaterOutputStream(bo)) { z.write(d); }
        return bo.toByteArray();
    }
    private static byte[] stream(String dict, byte[] data) {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        bo.writeBytes((dict.replace("%LEN%", String.valueOf(data.length)) + "\nstream\n").getBytes(StandardCharsets.ISO_8859_1));
        bo.writeBytes(data); bo.writeBytes("\nendstream".getBytes(StandardCharsets.ISO_8859_1));
        return bo.toByteArray();
    }

    public byte[] build() throws IOException {
        int total = pages.size();
        for (int i = 0; i < total; i++) {      // pie de página con numeración total
            cur = pages.get(i);
            line(ML, H - MB + 14, W - MR, H - MB + 14, 0.75);
            text(1, 8, ML, H - MB + 28, footerLeft, 0.4, 0.42, 0.46);
            String pg = "Página " + (i + 1) + " / " + total;
            text(1, 8, W - MR - textWidth(pg, false, false, 8), H - MB + 28, pg, 0.4, 0.42, 0.46);
        }
        List<byte[]> objs = new ArrayList<>();
        objs.add(null); objs.add(null);
        for (String f : new String[]{"Helvetica", "Helvetica-Bold", "Courier", "Helvetica-Oblique"})
            objs.add(("<< /Type /Font /Subtype /Type1 /BaseFont /" + f + " /Encoding /WinAnsiEncoding >>").getBytes(StandardCharsets.ISO_8859_1));
        List<Integer> pageRefs = new ArrayList<>();
        for (Page p : pages) {
            StringBuilder xo = new StringBuilder();
            for (int i = 0; i < p.imgs.size(); i++) {
                BufferedImage im = p.imgs.get(i);
                objs.add(stream("<< /Type /XObject /Subtype /Image /Width " + im.getWidth() + " /Height " + im.getHeight()
                        + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length %LEN% >>", jpeg(im)));
                xo.append("/Im").append(i + 1).append(' ').append(objs.size()).append(" 0 R ");
            }
            objs.add(stream("<< /Filter /FlateDecode /Length %LEN% >>", deflate(p.c.toString().getBytes(StandardCharsets.ISO_8859_1))));
            int content = objs.size();
            objs.add(("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + (int) W + " " + (int) H + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R /F4 6 0 R >> /XObject << "
                    + xo + ">> >> /Contents " + content + " 0 R >>").getBytes(StandardCharsets.ISO_8859_1));
            pageRefs.add(objs.size());
        }
        objs.add(("<< /Title (" + esc(title) + ") /Producer (NeuroSignal Analyzer) >>").getBytes(StandardCharsets.ISO_8859_1));
        int info = objs.size();
        objs.set(0, "<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.ISO_8859_1));
        StringBuilder kids = new StringBuilder();
        for (int r : pageRefs) kids.append(r).append(" 0 R ");
        objs.set(1, ("<< /Type /Pages /Kids [" + kids + "] /Count " + total + " >>").getBytes(StandardCharsets.ISO_8859_1));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes("%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n".getBytes(StandardCharsets.ISO_8859_1));
        long[] off = new long[objs.size()];
        for (int i = 0; i < objs.size(); i++) {
            off[i] = out.size();
            out.writeBytes(((i + 1) + " 0 obj\n").getBytes(StandardCharsets.ISO_8859_1));
            out.writeBytes(objs.get(i)); out.writeBytes("\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        }
        long xref = out.size();
        StringBuilder x = new StringBuilder("xref\n0 " + (objs.size() + 1) + "\n0000000000 65535 f \n");
        for (long o : off) x.append(String.format("%010d 00000 n \n", o));
        x.append("trailer\n<< /Size ").append(objs.size() + 1).append(" /Root 1 0 R /Info ").append(info).append(" 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        out.writeBytes(x.toString().getBytes(StandardCharsets.ISO_8859_1));
        return out.toByteArray();
    }
}
