package neurosignal.evaluation;

/** Matriz de confusión: filas = referencia, columnas = predicción. */
public class ConfusionMatrix {
    private final int n; private final int[][] m;
    public ConfusionMatrix(int n) { this.n = n; this.m = new int[n][n]; }
    public static ConfusionMatrix of(int n, int[] truth, int[] pred) {
        ConfusionMatrix c = new ConfusionMatrix(n);
        for (int i = 0; i < truth.length; i++) if (truth[i] >= 0 && truth[i] < n && pred[i] >= 0 && pred[i] < n) c.add(truth[i], pred[i]);
        return c;
    }
    public void add(int t, int p) { m[t][p]++; }
    public int size() { return n; }
    public int get(int t, int p) { return m[t][p]; }
    public int[][] matrix() { return m; }
    public int rowSum(int t) { int s = 0; for (int j = 0; j < n; j++) s += m[t][j]; return s; }
    public int colSum(int p) { int s = 0; for (int i = 0; i < n; i++) s += m[i][p]; return s; }
    public int total() { int s = 0; for (int i = 0; i < n; i++) s += rowSum(i); return s; }
    public void merge(ConfusionMatrix o) { for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) m[i][j] += o.m[i][j]; }
}
