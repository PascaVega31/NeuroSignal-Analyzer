@echo off
REM ============================================================================
REM  package.bat - Genera un instalador .exe de Windows para NeuroSignal Analyzer
REM  Requisitos: JDK 21+ en el PATH y WiX Toolset v3.x instalado.
REM  Uso:  package.bat
REM  Salida: dist\installer\NeuroSignal Analyzer-1.0.0.exe
REM ============================================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

set APP_NAME=NeuroSignal Analyzer
set APP_VERSION=1.0.0
set VENDOR=NeuroSignal
set MAIN_JAR=NeuroSignalAnalyzer.jar
set MAIN_CLASS=neurosignal.Main
set RUNTIME_DIR=build\runtime
set INPUT_DIR=dist
set INSTALLER_OUT=dist\installer

REM --- 1) Compilar y generar el JAR (reutiliza build.bat) --------------------
echo [1/4] Compilando el proyecto...
call ".\build.bat" || (echo ERROR: fallo al compilar & exit /b 1)

REM --- 2) Runtime minimo con jlink ------------------------------------------
echo [2/4] Creando runtime minimo con jlink...
if exist "%RUNTIME_DIR%" rmdir /s /q "%RUNTIME_DIR%"
jlink --add-modules java.base,java.desktop,jdk.management ^
      --strip-debug --no-header-files --no-man-pages --compress=2 ^
      --output "%RUNTIME_DIR%" || (echo ERROR: fallo jlink & exit /b 1)

REM --- 3) Asegurar poner WiX en el PATH -------------------------------------
if exist "%ProgramFiles(x86)%\WiX Toolset v3.14\bin\light.exe" set "PATH=%PATH%;%ProgramFiles(x86)%\WiX Toolset v3.14\bin"
if exist "%ProgramFiles%\WiX Toolset v3.14\bin\light.exe" set "PATH=%PATH%;%ProgramFiles%\WiX Toolset v3.14\bin"

REM --- 4) Generar el instalador .exe con jpackage ---------------------------
echo [3/4] Generando el instalador .exe con jpackage...
if exist "%INSTALLER_OUT%" rmdir /s /q "%INSTALLER_OUT%"
mkdir "%INSTALLER_OUT%"
jpackage ^
  --type exe ^
  --name "%APP_NAME%" ^
  --app-version %APP_VERSION% ^
  --vendor "%VENDOR%" ^
  --description "EEG Numerical Processing and Analysis Platform" ^
  --input "%INPUT_DIR%" ^
  --main-jar "%MAIN_JAR%" ^
  --main-class %MAIN_CLASS% ^
  --runtime-image "%RUNTIME_DIR%" ^
  --java-options "-Xmx2g" ^
  --dest "%INSTALLER_OUT%" ^
  --win-dir-chooser ^
  --win-menu ^
  --win-shortcut ^
  --win-shortcut-prompt || (echo ERROR: fallo jpackage & exit /b 1)

echo [4/4] Listo.
echo Instalador generado en: %INSTALLER_OUT%
dir /b "%INSTALLER_OUT%"
endlocal
