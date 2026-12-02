# Métodos numéricos: detalles de implementación

## Spline cúbico (`CubicSpline`)
Spline natural (S''=0 en extremos). Segundas derivadas M_i del sistema tridiagonal
`h_{i-1}M_{i-1} + 2(h_{i-1}+h_i)M_i + h_i M_{i+1} = 6[(y_{i+1}-y_i)/h_i - (y_i-y_{i-1})/h_{i-1}]` (algoritmo de Thomas, O(n)). Evaluación por barrido lineal (`evalAll`).
Se usa en (a) envolventes de EMD y (b) remuestreo de la PSD para Simpson.

## EMD
Sifting: `h_k = h_{k-1} - m_k`, `m_k = (env_sup+env_inf)/2`; parada `SD = Σ(h_{k-1}-h_k)² / Σ h_{k-1}² < tol` (def. 0.2) o `maxIter`. Extremos con espejo en los bordes (2 por lado).
Parada global: residuo con < 3 extremos, energía residual despreciable o `maxIMF`. `E_r = ‖x − x̂‖₂/‖x‖₂`; índice de ortogonalidad de Huang; frecuencia dominante por pico espectral.
Nota: como el residuo absorbe lo no extraído, `E_r ≈ 1e-16` por construcción; la información útil está en la calidad de los componentes (ver validación con ruido).

## SSA
`X[i][j] = x[i+j]` (L×K, no se almacena); `S = X Xᵀ` por recurrencia O(L·K + L²); autovalores/vectores de S por Jacobi cíclico → `σ = √λ`, `V = XᵀU/σ`.
Componentes elementales por promedio diagonal de `u (Xᵀu)ᵀ` sin construir la matriz (O(L·K)). Agrupamiento: energía acumulada (def. 99 %) o bandas de frecuencia dominante.
`wCorrelation` (correlación ponderada) para evaluar separabilidad.

## Multitaper
Tapers DPSS = autovectores de la matriz tridiagonal de Slepian (`d_t = ((N−1−2t)/2)² cos 2πW`, `e_t = t(N−t)/2`), valores propios mayores por **bisección de Sturm**,
vectores por **iteración inversa** con eliminación tridiagonal con pivoteo (O(N) por taper; N=3000: ~70 ms todos). `S(f) = (1/K) Σ 2|FFT(x v_k)|²/fs` (unilateral, `Σ v_k² = 1`).
Concentración λ_k calculada por FFT del taper. Opciones: ponderación por λ_k y nfft. Por defecto NW=4, K=5 (K=7 incluye un taper con λ=0.938 que aumenta la fuga).

## Simpson
`I ≈ h/3[f0 + fn + 4Σ_impar + 2Σ_par]`, n par; n impar → Simpson 3/8 en los 3 últimos subintervalos; n=1 → trapecio. Error estimado por Richardson (`|S_h − S_2h|/15`).
Potencia de banda: spline de la PSD → rejilla uniforme con extremos exactos en `[f1,f2]` → Simpson.

## HMM / Viterbi
5 estados, emisiones gaussianas diagonales, entrenamiento supervisado (conteos + Laplace). Viterbi en log-espacio O(T·S²) con retroceso (`ψ`). `posteriors()` implementa forward-backward.
El clasificador base usa **las mismas emisiones** sin dinámica temporal, por lo que la diferencia base↔HMM aísla el efecto del contexto temporal.

## Características por época y canal
log10 potencia relativa en delta/theta/alpha/sigma/beta, log10 potencia total (0.5–30 Hz), SEF95, entropía espectral normalizada, movilidad y complejidad de Hjorth.
