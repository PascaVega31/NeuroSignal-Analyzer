# Arquitectura

Arquitectura modular por capas; `reporting` y `performance` son transversales.

```
PRESENTATION   ui · visualization · playback
APPLICATION    application (EEGAnalysisController, ProcessingPipeline, ExperimentManager, BenchmarkSuite, CliRunner)
NUMERICAL      numerical.{emd,ssa,multitaper,integration,comparison} · artifacts · analysis · classification · evaluation
DATA           model · reader (EDFReader/Writer) · preprocessing · synthetic
CROSS-CUTTING  reporting (PDF/CSV) · performance (timer, memoria, benchmark, escalabilidad)
```

## Flujo (ProcessingPipeline)
validar → filtrar (Butterworth 2º orden, fase cero) → segmentar (30 s) → artefactos → por época y canal: Multitaper → Simpson (potencias de banda) →
características (10 por canal) → etiquetas del hipnograma → estadísticos de sueño. EMD y SSA se ejecutan como ramas alternativas sobre una época
elegida (`EEGAnalysisController.runMethods`) y se comparan (`MethodComparator`).

## Interfaz común de métodos
```java
interface NumericalMethod<I,O> { String getMethodName(); O execute(I in); NumericalMetrics getMetrics(); void reset(); }
```
`AbstractNumericalMethod` mide tiempo y bytes asignados por el hilo (`ThreadMXBean`) alrededor de `compute()`. `NumericalMetrics` incluye tiempo, memoria,
error de reconstrucción, iteraciones, convergencia y extras.

## Hilos
Todo cómputo pesado de la interfaz pasa por `AppContext.background(...)` (`SwingWorker`) con barra de progreso; el EDT solo pinta.

## Sincronización
`SynchronizedCursor` (observador) conecta `EEGPlaybackController` con `EEGViewer`, `SpectrogramViewer` e `HypnogramViewer`. El espectrograma y el hipnograma
comparten regla de eje temporal (minutos / horas) y márgenes.
