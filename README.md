# NeuroSignal Analyzer — EEG Numerical Processing & Analysis Platform

Aplicación de escritorio en **Java 21 + Swing** que lee, procesa, descompone, analiza y clasifica señales EEG
(Sleep-EDF Expanded, EDF/EDF+) usando **métodos numéricos implementados desde cero** como núcleo del programa:

| Método | Paquete | Uso |
|---|---|---|
| **EMD** (con splines cúbicos propios) | `numerical.emd` | Descomposición adaptativa en IMF |
| **SSA** (Hankel + SVD de Jacobi propia + hankelización) | `numerical.ssa` | Descomposición matricial |
| **Multitaper / DPSS** (bisección de Sturm + iteración inversa) | `numerical.multitaper` | PSD en uV²/Hz |
| **Integración de Simpson** (+ trapecio) | `numerical.integration` | Potencia de bandas desde la PSD |
| **HMM + Viterbi** | `classification` | Etapas de sueño W/N1/N2/N3/REM |

Además: comparación de métodos, detección de artefactos (amplitud, varianza, curtosis, MAD), evaluación con validación
cruzada **por sujetos**, reproducción temporal sincronizada (EEG · espectrograma · hipnograma), benchmarking reproducible
y un **informe técnico PDF** (+ CSV) con 7 secciones.

## Requisitos y ejecución

Solo **JDK 21 o superior**. No hay dependencias externas.

```bash
./build.sh                     # compila, ejecuta las 71 pruebas de validación y genera dist/NeuroSignalAnalyzer.jar
java -Xmx2g -jar dist/NeuroSignalAnalyzer.jar                 # interfaz gráfica
java -Xmx2g -jar dist/NeuroSignalAnalyzer.jar --cli --subjects 4 --epochs 240    # análisis completo sin ventanas -> PDF + CSV
java -jar dist/NeuroSignalAnalyzer.jar --cli --edf "SC4001E0-PSG.edf|SC4001EC-Hypnogram.edf;SC4011E0-PSG.edf|SC4011EH-Hypnogram.edf"
```
En Windows: `build.bat` (o `build.bat test` para incluir pruebas).
Opciones CLI: `--out carpeta_pdf`, `--csv carpeta_csv`, `--config archivo.properties`, `--seed N`.

### Instalador de Windows (.exe)

Para generar un instalador `.exe` autocontenido (incluye su propio runtime de Java; el usuario no necesita instalar Java):

```bat
package.bat
```
Requiere JDK 21+ y WiX Toolset v3.x. El instalador se genera en `dist/installer/`.

### Datos reales (Sleep-EDF Expanded)
Descargue de PhysioNet (<https://physionet.org/content/sleep-edfx/>) los pares `…-PSG.edf` + `…-Hypnogram.edf` y colóquelos en
`data/raw/sleep-edf/`. En la interfaz: **Registros → Abrir EDF…** (primero el PSG, luego el hipnograma). Se leen los canales
`EEG Fpz-Cz` y `EEG Pz-Oz`. Para validación por sujetos cargue **varios** registros (de distintos sujetos) y use «Analizar todos».

> Sin datos reales, **Registros → Generar** crea registros sintéticos (hipnograma de Markov + ritmos por etapa + artefactos
> inyectados) que se escriben/leen con el mismo formato EDF. Sirven para verificar el sistema; **no representan fisiología real**.

## Qué se verificó (y qué no)

* **Verificado aquí:** compilación; 71 pruebas matemáticas (todas pasan); lectura/escritura EDF/EDF+ en ida y vuelta; pipeline completo con
  un registro de 8 h (960 épocas × 2 canales) en 5.6 s con 193 MB de heap; interfaz Swing real bajo un servidor X virtual; PDF y CSV generados y revisados visualmente.
* **No verificado:** ejecución sobre **archivos reales de Sleep-EDF** (no hay acceso a PhysioNet desde el entorno de desarrollo). El lector sigue la
  especificación EDF/EDF+ y el formato conocido de Sleep-EDF (PSG EDF + hipnograma EDF+ con TAL `Sleep stage W/1/2/3/4/R/?`), pero conviene probarlo con un par real
  y reportar cualquier incidencia. Tampoco se pudo ejecutar `mvn` (sin acceso a Maven Central): la vía verificada es `build.sh`.
* Las métricas de clasificación del repositorio provienen de datos **sintéticos**; no son resultados fisiológicos.

## Decisiones de diseño que difieren del planteamiento original

| Planteamiento | Implementación | Motivo |
|---|---|---|
| EJML (SVD) | SVD propia por Jacobi cíclico (`numerical.ssa`) | El enunciado exige controlar la SVD y la reconstrucción; además el entorno no podía descargar dependencias. |
| JFreeChart | Visores Swing propios (`visualization`), renderizables fuera de pantalla | Misma razón; permite incrustar las mismas gráficas en el PDF. |
| Apache PDFBox | `PDFDocumentBuilder` propio (PDF 1.4, JPEG, tablas, «Página X / Y») | Misma razón. |
| Commons Math | No se usa (FFT, estadísticos y álgebra propios) | Núcleo numérico propio y documentable. |
| JUnit 5 | Mini-framework de pruebas (`testing.T`, `AllTests`) | Sin acceso a Maven Central; las pruebas son métodos `static` fácilmente migrables a JUnit. |
| JMH | `AlgorithmBenchmark`: calentamiento descartado + repeticiones + mediana/media/desv./P95 | JMH no estaba disponible; el harness sigue sus mismas prácticas. |

Se pueden reintroducir esas librerías **como referencia de validación** sin tocar el resto: todo el núcleo depende de las interfaces
`NumericalMethod` y `NumericalIntegrator`.

## Estructura

```
src/neurosignal/
  model/ reader/ preprocessing/ numerical/{common,emd,ssa,multitaper,integration,comparison}/
  artifacts/ analysis/ classification/ evaluation/ playback/ visualization/ performance/
  reporting/ application/ ui/ synthetic/ util/
test/neurosignal/...         pruebas de validación matemática (71)
docs/                        arquitectura, métodos, validación, base de datos, manual de usuario
data/  results/              entradas/salidas (experimentos reproducibles en results/experiments)
```
Ver `docs/architecture/ARCHITECTURE.md`.

## Principios cumplidos

1. Cada método es independiente, parametrizable, verificable y comparable (interfaz `NumericalMethod<I,O>` con `NumericalMetrics`).
2. Cada experimento guarda sus parámetros (`ExperimentManager`: `*.experiment.properties` + `*.config.properties`) y es reproducible (hay prueba).
3. Las señales originales nunca se sobrescriben (hay prueba).
4. Las comparaciones usan los mismos datos y parámetros controlados; los benchmarks descartan el calentamiento de la JVM.
5. Resultado matemático ≠ interpretación fisiológica; la clasificación no es un diagnóstico clínico (el informe lo declara).

## Fuente de datos y agradecimientos

Este proyecto usa la **Sleep-EDF Database Expanded (versión 1.0.0)**, disponible públicamente a través de PhysioNet.

La base de datos contiene 197 registros polisomnográficos de noche completa, incluyendo electroencefalografía (EEG),
electrooculografía (EOG), electromiografía de mentón (EMG) y las anotaciones de etapas de sueño puntuadas manualmente.

Las anotaciones siguen el estándar de puntuación de sueño de Rechtschaffen y Kales (R&K). Se usan como etiquetas de
referencia para la evaluación experimental de los métodos de procesamiento de señales y clasificación de etapas de sueño
implementados en este proyecto.

**DOI del dataset:** https://doi.org/10.13026/C2X676

La publicación original del dataset y la referencia de la plataforma PhysioNet están listadas en [References.md](docs/References.md).

El dataset se distribuye bajo la Open Data Commons Attribution License (ODbL) v1.0. Antes de redistribuir o reutilizar los
datos, consulte la licencia original y los requisitos de citación.

## Licencia
MIT.
