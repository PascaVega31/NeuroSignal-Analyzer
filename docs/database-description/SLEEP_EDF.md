# Sleep-EDF Expanded

* Fuente: PhysioNet `sleep-edfx`. Dos estudios: Sleep Cassette (SC, voluntarios sanos) y Sleep Telemetry (ST).
* Archivos por sujeto/noche: `SCxxxxE0-PSG.edf` (señales, EDF) y `SCxxxxEC-Hypnogram.edf` (anotaciones EDF+).
* PSG: EEG Fpz-Cz y Pz-Oz (100 Hz), EOG, EMG submentoniano, respiración, temperatura y marcador de eventos (frecuencias menores). El programa solo carga los canales cuyo nombre contiene `Fpz-Cz` / `Pz-Oz`.
* Hipnograma: TAL con onset, duración y `Sleep stage W|1|2|3|4|R|?` (y `Movement time`). Las etapas 3 y 4 se unifican en N3; `?`/movimiento → UNKNOWN (no se usa para entrenar ni evaluar).
* Unidad de análisis: época de 30 s (3000 muestras a 100 Hz). El estado de cada época se toma por su instante central.
* Validación por sujetos obligatoria: use registros de distintos sujetos en entrenamiento y prueba (los dos registros de un mismo sujeto no deben separarse).
