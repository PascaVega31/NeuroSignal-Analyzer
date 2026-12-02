package neurosignal.application;

import java.io.*;
import java.util.*;

/** Todos los parámetros de un análisis. Se guarda con cada experimento para poder reproducirlo. */
public class AnalysisConfiguration {
    public double epochSec = 30;
    public List<String> channels = new ArrayList<>(List.of("Fpz-Cz", "Pz-Oz"));
    // preprocesamiento
    public boolean detrend = true;
    public double highPassHz = 0.3, lowPassHz = 35, notchHz = 0;
    // EMD
    public double emdTolerance = 0.2; public int emdMaxIterations = 100, emdMaxImf = 10;
    // SSA
    public int ssaWindow = 100, ssaMaxComponents = 100; public double ssaEnergy = 0.99;
    // Multitaper
    public double mtNW = 4; public int mtK = 5, mtNfft = 4096;
    // artefactos
    public double artMaxAbsUv = 400, artVarZ = 4.0, artKurt = 8.0, artMadZ = 6.0, artMadFraction = 0.005;
    // clasificación
    public int cvFolds = 5; public long seed = 42; public double hmmLaplace = 1.0;
    // demo / benchmark
    public int demoEpoch = 100, benchWarmup = 15, benchRuns = 25;

    public Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("epochSec", "" + epochSec); p.setProperty("channels", String.join(",", channels));
        p.setProperty("detrend", "" + detrend); p.setProperty("highPassHz", "" + highPassHz); p.setProperty("lowPassHz", "" + lowPassHz); p.setProperty("notchHz", "" + notchHz);
        p.setProperty("emdTolerance", "" + emdTolerance); p.setProperty("emdMaxIterations", "" + emdMaxIterations); p.setProperty("emdMaxImf", "" + emdMaxImf);
        p.setProperty("ssaWindow", "" + ssaWindow); p.setProperty("ssaMaxComponents", "" + ssaMaxComponents); p.setProperty("ssaEnergy", "" + ssaEnergy);
        p.setProperty("mtNW", "" + mtNW); p.setProperty("mtK", "" + mtK); p.setProperty("mtNfft", "" + mtNfft);
        p.setProperty("artMaxAbsUv", "" + artMaxAbsUv); p.setProperty("artVarZ", "" + artVarZ); p.setProperty("artKurt", "" + artKurt);
        p.setProperty("artMadZ", "" + artMadZ); p.setProperty("artMadFraction", "" + artMadFraction);
        p.setProperty("cvFolds", "" + cvFolds); p.setProperty("seed", "" + seed); p.setProperty("hmmLaplace", "" + hmmLaplace);
        p.setProperty("demoEpoch", "" + demoEpoch); p.setProperty("benchWarmup", "" + benchWarmup); p.setProperty("benchRuns", "" + benchRuns);
        return p;
    }

    public static AnalysisConfiguration fromProperties(Properties p) {
        AnalysisConfiguration c = new AnalysisConfiguration();
        c.epochSec = d(p, "epochSec", c.epochSec);
        if (p.containsKey("channels")) c.channels = new ArrayList<>(Arrays.asList(p.getProperty("channels").split(",")));
        c.detrend = Boolean.parseBoolean(p.getProperty("detrend", "" + c.detrend));
        c.highPassHz = d(p, "highPassHz", c.highPassHz); c.lowPassHz = d(p, "lowPassHz", c.lowPassHz); c.notchHz = d(p, "notchHz", c.notchHz);
        c.emdTolerance = d(p, "emdTolerance", c.emdTolerance); c.emdMaxIterations = i(p, "emdMaxIterations", c.emdMaxIterations); c.emdMaxImf = i(p, "emdMaxImf", c.emdMaxImf);
        c.ssaWindow = i(p, "ssaWindow", c.ssaWindow); c.ssaMaxComponents = i(p, "ssaMaxComponents", c.ssaMaxComponents); c.ssaEnergy = d(p, "ssaEnergy", c.ssaEnergy);
        c.mtNW = d(p, "mtNW", c.mtNW); c.mtK = i(p, "mtK", c.mtK); c.mtNfft = i(p, "mtNfft", c.mtNfft);
        c.artMaxAbsUv = d(p, "artMaxAbsUv", c.artMaxAbsUv); c.artVarZ = d(p, "artVarZ", c.artVarZ); c.artKurt = d(p, "artKurt", c.artKurt);
        c.artMadZ = d(p, "artMadZ", c.artMadZ); c.artMadFraction = d(p, "artMadFraction", c.artMadFraction);
        c.cvFolds = i(p, "cvFolds", c.cvFolds); c.seed = (long) d(p, "seed", c.seed); c.hmmLaplace = d(p, "hmmLaplace", c.hmmLaplace);
        c.demoEpoch = i(p, "demoEpoch", c.demoEpoch); c.benchWarmup = i(p, "benchWarmup", c.benchWarmup); c.benchRuns = i(p, "benchRuns", c.benchRuns);
        return c;
    }
    private static double d(Properties p, String k, double def) { try { return Double.parseDouble(p.getProperty(k)); } catch (Exception e) { return def; } }
    private static int i(Properties p, String k, int def) { try { return Integer.parseInt(p.getProperty(k)); } catch (Exception e) { return def; } }

    public void save(File f) throws IOException { try (OutputStream o = new FileOutputStream(f)) { toProperties().store(o, "NeuroSignal Analyzer configuration"); } }
    public static AnalysisConfiguration load(File f) throws IOException { Properties p = new Properties(); try (InputStream in = new FileInputStream(f)) { p.load(in); } return fromProperties(p); }
}
