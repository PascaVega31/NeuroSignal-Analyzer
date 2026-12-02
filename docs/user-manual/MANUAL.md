# Manual de usuario

1. **Registros**: *Abrir EDF…* (PSG, luego hipnograma) o *Generar* datos sintéticos; *Analizar todos*. Seleccione un registro en la lista para activarlo.
2. **Dashboard**: resumen, calidad de señal, estadísticos de sueño, hipnograma y distribución de etapas.
3. **EEG Viewer**: reproducir/pausar, *« Época / Época »*, velocidad 0.5×–60×, deslizador de tiempo; el cursor se sincroniza entre EEG, espectrograma e hipnograma. Se muestra etapa de referencia, etapa estimada (HMM), calidad y potencias relativas de la época actual.
4. **Procesamiento**: filtros, parámetros de EMD/SSA/Multitaper y umbrales de artefactos; *Aplicar y analizar*. La tabla lista las épocas marcadas (no se eliminan). *Guardar experimento* persiste parámetros y métricas.
5. **Métodos numéricos**: elija canal y época → EMD (IMF), SSA (espectro singular y componentes), Multitaper (PSD vs. periodograma) e integración Simpson vs. trapecio.
6. **Comparación**: ejecuta los tres experimentos sobre los mismos datos.
7. **Clasificación**: validación cruzada por sujetos, base vs. HMM+Viterbi, matrices de confusión, métricas por etapa. Con un solo sujeto se avisa que no es validación por sujetos.
8. **Rendimiento**: benchmark con calentamiento y repeticiones, throughput/latencia por etapa y escalabilidad (exponente empírico).
9. **Informes**: PDF técnico y CSV. Si faltan clasificación o benchmarks se ejecutan automáticamente.

Consejos: use `-Xmx2g` con registros de varias horas; el análisis de una noche completa tarda unos segundos.
