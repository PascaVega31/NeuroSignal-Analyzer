# Validación matemática

Ejecución: `./build.sh` (o `java -cp build/classes:build/test-classes neurosignal.testing.AllTests`). **71 pruebas, 71 correctas.**

| Método | Pruebas realizadas (resumen) |
|---|---|
| Splines cúbicos | Pasa por los nodos (1e-12); reproduce rectas; error interior < 2e-3 sobre sin(x) con 21 nodos; razón de error > 6 al duplicar nodos (orden 4). |
| EMD | Reconstrucción E_r < 1e-12; IMF1 correlaciona > 0.97 con el tono de 12 Hz y alguna IMF > 0.97 con el de 3 Hz; validador de IMF; sensibilidad al ruido (abajo). |
| SSA | Sinusoide → dos valores singulares iguales y resto ≈ 0; rango-2 reconstruye con error < 1e-8; ‖X‖²_F = Σσ²; UΣVᵀ = X (< 1e-8); U ortonormal; hankelización de una matriz Hankel = identidad; rango-1 equivale a la versión densa; recuperación de tonos de 2 y 10 Hz (corr > 0.99). |
| DPSS | Ortonormalidad (1e-9); concentración espectral λ_k > 0.999 para k < 5 y decreciente; simetría par/impar. Eigen tridiagonal: autovalores exactos 2−2cos(kπ/(n+1)) (1e-9) y residuo del autovector < 1e-7. |
| Multitaper | Pico en 10 Hz; potencia del tono = A²/2 (±5 %) integrando con Simpson; PSD blanca = 2σ²/fs (±7.5 %); menor rugosidad que el periodograma (< 60 %); fuga menor que el periodograma rectangular. |
| Periodograma / FFT | Parseval (integral de PSD = varianza); FFT = DFT directa (1e-9). |
| Simpson / trapecio | Exacta para x² y x³; orden 4 (razón de errores 16 ± 1.5) frente a orden 2 (4 ± 0.4); n impar con Simpson 3/8; estimación de Richardson coherente con el error real. |
| Viterbi | Ejemplo clásico Healthy/Fever (ruta y probabilidad 0.01512); **20 HMM aleatorios comparados con fuerza bruta** (ruta y log-probabilidad idénticas). |
| HMM | Recupera estados y matriz de transición (diagonal ≈ 0.9) en secuencias sintéticas; supera al clasificador época a época; posteriores suman 1. |
| Evaluación | Matriz de confusión y P/R/F1 (macro, ponderado) con cálculo manual; `SubjectSplit` rechaza fuga de datos; cada sujeto se prueba exactamente una vez. |
| Lector EDF | Ida y vuelta EDF + EDF+ (error de cuantización < 0.01 uV); cabecera; TAL con duración, texto múltiple y marcas de tiempo; mapeo de etapas (3 y 4 → N3); alineación de épocas; validador. |
| Preprocesamiento | Banda pasante (ganancia 1 ± 0.05 en 10 Hz; rechazo de 0.05 Hz y atenuación de 45 Hz); fase cero; notch; detrending; la señal original no cambia. |
| Artefactos | Definición de MAD; detectores sobre gaussiana limpia/con picos/plana; frente a artefactos inyectados con verdad conocida: sensibilidad > 0.6 y precisión > 0.5; nada se elimina. |
| Rendimiento | Harness (calentamiento y repeticiones exactos); exponente de escalabilidad 2.00 y 1.00 en funciones de coste conocido; throughput, speedup, agregación; memoria asignada visible. |
| Informe | PDF válido (cabecera, xref, /Count = páginas), ajuste de línea, imágenes JPEG, paginación; PDF+CSV de punta a punta. |
| Reproducibilidad | Configuración y métricas se recuperan de disco y reproducen el mismo resultado numérico. |

## Resultados medidos relevantes

**Sensibilidad al ruido** (tonos de 3 y 12 Hz, N=3000, fs=100 Hz; correlación con el tono de 12 Hz de verdad conocida):

| σ del ruido | EMD (mejor IMF) | SSA (grupo de 12 Hz) |
|---|---|---|
| 0 | 0.999 | 1.000 |
| 0.05 | 0.990 | 1.000 |
| 0.10 | 0.901 | 1.000 |
| 0.15 | 0.760 | 0.999 |
| 0.30 | 0.747 | 0.997 |

EMD se degrada con ruido por mezcla de modos; SSA se mantiene robusto en este experimento. (Un solo tipo de señal sintética: no generalice sin más.)

**Concentración DPSS** (N=3000, NW=4, K=7): 1.000000, 1.000000, 0.999999, 0.999969, 0.999429, 0.992706, 0.937993.

**Fuga espectral lejana** (tono de 10 Hz y piso ≈ 85 dB menor; dB sobre el piso en 20–30 Hz): periodograma rectangular 43.2; **Hann −0.2**; multitaper K=3: 0.7, K=5: 17.2, K=7: 35.3.
El multitaper no gana en este criterio concreto frente a Hann; su ventaja es la **menor varianza** (rugosidad ≈ 0.15 vs. 0.78 del periodograma rectangular en el informe de ejemplo) con buena resolución.
Por eso el valor por defecto es K=5 (compromiso); el taper de orden 6 (λ=0.938) es el que más fuga introduce.

**Rendimiento** (1 núcleo, JVM 21): registro sintético de 8 h (960 épocas × 2 canales, EDF de 10 MB): lectura 0.2 s, análisis completo 5.6 s, heap 193 MB.

## Limitaciones de la validación
* Las pruebas fisiológicas/clasificación usan datos sintéticos; no hay resultados sobre Sleep-EDF real en este repositorio.
* Los umbrales de artefactos y las comparaciones de tiempos dependen del hardware y de los datos.
