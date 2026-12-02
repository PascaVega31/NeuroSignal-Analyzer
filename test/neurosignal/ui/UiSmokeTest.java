package neurosignal.ui;

import neurosignal.application.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Prueba de humo de la interfaz sin pantalla: construye todos los paneles, ejecuta las acciones y captura imágenes. */
public class UiSmokeTest {
    static void shot(Component c, File f, int w, int h) throws Exception {
        c.setSize(w, h);
        java.util.function.Consumer<Component> layout = new java.util.function.Consumer<>() {
            @Override public void accept(Component x) { if (x instanceof Container k) { k.doLayout(); for (Component y : k.getComponents()) accept(y); } }
        };
        layout.accept(c); layout.accept(c);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0, 0, w, h); c.paint(g); g.dispose();
        ImageIO.write(img, "png", f);
    }

    public static void main(String[] args) throws Exception {
        File outDir = new File(args.length > 0 ? args[0] : "/tmp/ui"); outDir.mkdirs();
        System.setProperty("java.awt.headless", "true");
        AppContext ctx = new AppContext();
        SwingUtilities.invokeAndWait(() -> { });
        JPanel root = MainWindow.createContent(ctx);
        ctx.ctl.generateSynthetic(4, 200, 11);
        ctx.ctl.analyzeAll((p, m) -> { });
        ctx.ctl.runClassification();
        ctx.ctl.runComparisons(ctx.analysis(), 60, 0);
        ctx.ctl.runBenchmarks(ctx.analysis(), 60, 0, (p, m) -> { });
        ctx.current = 0; ctx.fire();
        Component[] panels = ((JPanel) root.getComponent(1)).getComponents();   // center
        // dispara los botones de ejecución de métodos numéricos y comparaciones directamente
        for (Component p : panels) System.out.println("panel: " + p.getClass().getSimpleName());
        String[] names = {"dashboard", "records", "playback", "processing", "methods", "comparison", "classification", "performance", "reports"};
        // Métodos numéricos: invocar la acción por reflexión sobre el controlador y mostrar
        NumericalMethodsPanel nm = (NumericalMethodsPanel) panels[4];
        var m = NumericalMethodsPanel.class.getDeclaredMethod("show", EpochMethodResults.class); m.setAccessible(true);
        m.invoke(nm, ctx.ctl.runMethods(ctx.analysis(), 60, 0));
        ComparisonPanel cp = (ComparisonPanel) panels[5];
        var m2 = ComparisonPanel.class.getDeclaredMethod("show", java.util.List.class); m2.setAccessible(true); m2.invoke(cp, ctx.ctl.getComparisons());
        PlaybackPanel pb = (PlaybackPanel) panels[2];
        var rf = PlaybackPanel.class.getDeclaredMethod("refresh"); rf.setAccessible(true); 
        for (int i = 0; i < panels.length; i++) { shot(panels[i], new File(outDir, names[i] + ".png"), 1100, 760); }
        // reproducción lógica
        var f = PlaybackPanel.class.getDeclaredField("pc"); f.setAccessible(true);
        System.out.println("playback controller creado: " + (f.get(pb) != null));
        System.out.println("UI smoke OK");
    }
}
