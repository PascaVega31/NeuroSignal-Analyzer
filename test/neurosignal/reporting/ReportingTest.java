package neurosignal.reporting;

import neurosignal.testing.T;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ReportingTest {
    public static void testPdfStructureAndPagination() throws Exception {
        PDFDocumentBuilder b = new PDFDocumentBuilder("Prueba", "Pie");
        b.title("Título", "sub");
        for (int i = 0; i < 120; i++) b.paragraph("Párrafo " + i + " con acentos áéíóú ñ µV y paréntesis (a) \\ barra.");
        List<String[]> rows = new ArrayList<>(); for (int i = 0; i < 60; i++) rows.add(new String[]{"fila " + i, "valor " + i, "texto largo ".repeat(10)});
        b.table(new String[]{"A", "B", "C"}, rows, new double[]{0.2, 0.2, 0.6});
        b.image(new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB), 300);
        byte[] pdf = b.build(); String s = new String(pdf, StandardCharsets.ISO_8859_1);
        T.isTrue(s.startsWith("%PDF-1.4"), "cabecera"); T.isTrue(s.trim().endsWith("%%EOF"), "fin de archivo"); T.isTrue(s.contains("/DCTDecode"), "imagen JPEG incrustada");
        int count = 0, idx = 0; while ((idx = s.indexOf("/Type /Page ", idx)) >= 0) { count++; idx++; } T.greater(count, 3, "varias páginas");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("/Count (\\d+)").matcher(s); T.isTrue(m.find(), "/Count"); T.eq(count, Integer.parseInt(m.group(1)), "/Count coincide con las páginas");
        // xref: los desplazamientos apuntan a "n 0 obj"
        int xr = s.lastIndexOf("startxref"); long off = Long.parseLong(s.substring(xr + 9, s.indexOf("%%EOF")).trim()); T.isTrue(s.startsWith("xref", (int) off), "startxref apunta a xref");
    }
    public static void testTextWrapRespectsWidth() {
        PDFDocumentBuilder b = new PDFDocumentBuilder("t", "f"); List<String> lines = b.wrap("palabra ".repeat(80) + "x".repeat(200), 200, false, false, 10);
        for (String l : lines) T.isTrue(PDFDocumentBuilder.textWidth(l, false, false, 10) <= 200.5, "línea más ancha que el límite: " + l.length());
        T.greater(lines.size(), 5, "se ajusta en varias líneas");
    }
    public static void testSanitize() {
        T.eq("a -> b >= c", PDFDocumentBuilder.sanitize("a → b ≥ c"), "sustitución de símbolos fuera de WinAnsi");
    }
}
