package neurosignal.testing;

/** Aserciones mínimas (el entorno de desarrollo no tiene acceso a Maven Central para JUnit 5). */
public final class T {
    private T() {}
    public static void isTrue(boolean c, String msg) { if (!c) throw new AssertionError(msg); }
    public static void near(double expected, double actual, double tol, String msg) {
        if (Double.isNaN(actual) || Math.abs(expected - actual) > tol) throw new AssertionError(msg + " (esperado " + expected + ", obtenido " + actual + ", tol " + tol + ")");
    }
    public static void less(double actual, double bound, String msg) { if (!(actual < bound)) throw new AssertionError(msg + " (" + actual + " no es < " + bound + ")"); }
    public static void greater(double actual, double bound, String msg) { if (!(actual > bound)) throw new AssertionError(msg + " (" + actual + " no es > " + bound + ")"); }
    public static void eq(Object a, Object b, String msg) { if (!java.util.Objects.equals(a, b)) throw new AssertionError(msg + " (" + a + " != " + b + ")"); }
}
