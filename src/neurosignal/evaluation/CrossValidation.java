package neurosignal.evaluation;

import java.util.*;

/** Validación cruzada por sujetos (k-fold sobre sujetos, no sobre épocas). */
public final class CrossValidation {
    private CrossValidation() {}
    public static List<SubjectSplit> subjectKFold(int nSubjects, int k, long seed) {
        k = Math.max(2, Math.min(k, nSubjects));
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < nSubjects; i++) ids.add(i);
        Collections.shuffle(ids, new Random(seed));
        List<SubjectSplit> out = new ArrayList<>();
        for (int f = 0; f < k; f++) {
            List<Integer> test = new ArrayList<>();
            for (int i = f; i < nSubjects; i += k) test.add(ids.get(i));
            out.add(SubjectSplit.holdOut(nSubjects, test));
        }
        return out;
    }
}
