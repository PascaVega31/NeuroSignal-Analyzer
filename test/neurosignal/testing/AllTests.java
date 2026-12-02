package neurosignal.testing;

import java.lang.reflect.Method;
import java.util.*;

/** Ejecuta por reflexión todos los métodos public static void test*() de las clases listadas. Código de salida != 0 si algo falla. */
public class AllTests {
    public static void main(String[] args) throws Exception {
        String[] classes = {"numerical.NumericalMethodsTest", "numerical.SpectralTest", "classification.ClassificationTest", "reader.ReaderTest",
                "preprocessing.PreprocessingTest", "artifacts.ArtifactsTest", "performance.PerformanceTest", "reporting.ReportingTest", "application.IntegrationTest", "playback.PlaybackTest"};
        int pass = 0, fail = 0; List<String> failures = new ArrayList<>();
        for (String cn : classes) {
            Class<?> c = Class.forName("neurosignal." + cn);
            Method[] ms = c.getDeclaredMethods(); Arrays.sort(ms, Comparator.comparing(Method::getName));
            for (Method m : ms) {
                if (!m.getName().startsWith("test")) continue;
                long t0 = System.nanoTime();
                try { m.invoke(null); pass++; System.out.printf("  PASS  %-52s %6.0f ms%n", c.getSimpleName() + "." + m.getName(), (System.nanoTime() - t0) / 1e6); }
                catch (Throwable e) { fail++; Throwable r = e.getCause() != null ? e.getCause() : e; failures.add(c.getSimpleName() + "." + m.getName() + ": " + r); System.out.println("  FAIL  " + c.getSimpleName() + "." + m.getName() + " -> " + r); }
            }
        }
        System.out.println("\nResultado: " + pass + " correctas, " + fail + " fallidas");
        if (fail > 0) { failures.forEach(System.out::println); System.exit(1); }
    }
}
