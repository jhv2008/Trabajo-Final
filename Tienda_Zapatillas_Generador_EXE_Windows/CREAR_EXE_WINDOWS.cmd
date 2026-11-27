@echo off
setlocal
cd /d "%~dp0"
title Tienda de Zapatillas - Crear EXE Windows
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0CREAR_EXE_WINDOWS.ps1"
if errorlevel 1 (
  echo.
  echo ERROR: No se pudo crear el ejecutable. Revisa el mensaje anterior.
  echo Puedes copiar el texto de la consola para pedir ayuda.
) else (
  echo.
  echo Terminado. Abre SALIDA_EXE\TiendaZapatillas\TiendaZapatillas.exe
)
echo.
pause
