#!/usr/bin/env bash
# Compila, prueba y empaqueta NeuroSignal Analyzer SIN dependencias externas (solo JDK 21+).
set -euo pipefail
cd "$(dirname "$0")"
OUT=build/classes; TEST=build/test-classes; DIST=dist
rm -rf build "$DIST"; mkdir -p "$OUT" "$TEST" "$DIST"
echo "[1/4] Compilando código principal..."
javac -encoding UTF-8 -Xlint:all,-serial,-this-escape -d "$OUT" $(find src -name '*.java')
[ -d resources ] && cp -r resources/. "$OUT"/ || true
echo "[2/4] Compilando pruebas..."
javac -encoding UTF-8 -cp "$OUT" -d "$TEST" $(find test -name '*.java')
if [ "${1:-}" != "--skip-tests" ]; then
  echo "[3/4] Ejecutando pruebas de validación matemática..."
  java -Djava.awt.headless=true -cp "$OUT:$TEST" neurosignal.testing.AllTests
fi
echo "[4/4] Empaquetando JAR..."
printf 'Main-Class: neurosignal.Main\n' > build/MANIFEST.MF
jar cfm "$DIST/NeuroSignalAnalyzer.jar" build/MANIFEST.MF -C "$OUT" .
echo "Listo: $DIST/NeuroSignalAnalyzer.jar"
echo "  Interfaz gráfica : java -Xmx2g -jar $DIST/NeuroSignalAnalyzer.jar"
echo "  Sin interfaz     : java -Xmx2g -jar $DIST/NeuroSignalAnalyzer.jar --cli --subjects 4 --epochs 240"
