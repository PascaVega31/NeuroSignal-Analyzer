package neurosignal.evaluation;

import java.util.*;

/** Partición por sujetos: garantiza que ningún sujeto aparece a la vez en entrenamiento y prueba (sin data leakage). */
public record SubjectSplit(List<Integer> train, List<Integer> test) {
    public SubjectSplit {
        Set<Integer> inter = new HashSet<>(train); inter.retainAll(test);
        if (!inter.isEmpty()) throw new IllegalStateException("Fuga de datos: sujetos en train y test: " + inter);
    }
    public static SubjectSplit holdOut(int nSubjects, Collection<Integer> testIds) {
        List<Integer> tr = new ArrayList<>(), te = new ArrayList<>(testIds);
        for (int i = 0; i < nSubjects; i++) if (!testIds.contains(i)) tr.add(i);
        return new SubjectSplit(tr, te);
    }
}
