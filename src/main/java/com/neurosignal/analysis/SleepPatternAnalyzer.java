package com.neurosignal.analysis;

import com.neurosignal.model.SleepStage;

import java.util.*;

/** Estadísticos clásicos del hipnograma. */
public final class SleepPatternAnalyzer {
    public record SleepStats(double recordingMin, double totalSleepMin, double efficiencyPct, double sleepLatencyMin,
                             double remLatencyMin, double wasoMin, int transitions, Map<SleepStage, Double> stagePct) {}
    private SleepPatternAnalyzer() {}

    public static SleepStats analyze(SleepStage[] hyp, double epochSec) {
        int n = hyp.length; double ep = epochSec / 60.0;
        int first = -1, firstRem = -1, lastSleep = -1, sleep = 0, trans = 0;
        Map<SleepStage, Integer> cnt = new EnumMap<>(SleepStage.class);
        int valid = 0;
        for (int i = 0; i < n; i++) {
            SleepStage s = hyp[i];
            if (s == SleepStage.UNKNOWN) continue;
            valid++; cnt.merge(s, 1, Integer::sum);
            if (s != SleepStage.W) { sleep++; if (first < 0) first = i; lastSleep = i; }
            if (s == SleepStage.REM && firstRem < 0) firstRem = i;
            if (i > 0 && hyp[i - 1] != SleepStage.UNKNOWN && hyp[i - 1] != s) trans++;
        }
        int waso = 0;
        if (first >= 0) for (int i = first; i <= lastSleep; i++) if (hyp[i] == SleepStage.W) waso++;
        Map<SleepStage, Double> pct = new EnumMap<>(SleepStage.class);
        for (SleepStage s : new SleepStage[]{SleepStage.W, SleepStage.N1, SleepStage.N2, SleepStage.N3, SleepStage.REM})
            pct.put(s, valid == 0 ? 0 : 100.0 * cnt.getOrDefault(s, 0) / valid);
        return new SleepStats(valid * ep, sleep * ep, valid == 0 ? 0 : 100.0 * sleep / valid,
                first < 0 ? Double.NaN : first * ep, (first < 0 || firstRem < 0) ? Double.NaN : (firstRem - first) * ep, waso * ep, trans, pct);
    }
}
