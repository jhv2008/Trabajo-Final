@echo off
REM Empaquetado Windows mediante JDK 21 y jpackage.
powershell -ExecutionPolicy Bypass -File "%~dp0package-win.ps1"
pause
