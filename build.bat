@echo off
REM Compila y empaqueta NeuroSignal Analyzer (requiere JDK 21+ en el PATH). Las pruebas: build.bat test
setlocal enabledelayedexpansion
cd /d "%~dp0"
if exist build rmdir /s /q build
if exist dist rmdir /s /q dist
mkdir build\classes build\test-classes dist
dir /s /b src\*.java > build\main.txt
javac -encoding UTF-8 -d build\classes @build\main.txt || exit /b 1
dir /s /b test\*.java > build\test.txt
javac -encoding UTF-8 -cp build\classes -d build\test-classes @build\test.txt || exit /b 1
if "%1"=="test" java -Djava.awt.headless=true -cp build\classes;build\test-classes neurosignal.testing.AllTests
echo Main-Class: neurosignal.Main> build\MANIFEST.MF
jar cfm dist\NeuroSignalAnalyzer.jar build\MANIFEST.MF -C build\classes .
echo Listo: dist\NeuroSignalAnalyzer.jar
echo Ejecutar: java -Xmx2g -jar dist\NeuroSignalAnalyzer.jar
