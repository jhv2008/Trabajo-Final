# Empaquetado Windows

El proyecto incluye `package-win.ps1` y `package-win.bat`. Para generar el instalador `.exe`:

1. En Windows, instalar JDK 21 (incluye `jpackage`).
2. Instalar WiX Toolset si `jpackage` lo solicita para crear instaladores EXE.
3. Abrir PowerShell en la carpeta `SysVentas`.
4. Ejecutar `./package-win.ps1` o abrir `package-win.bat`.
5. El instalador quedará en `dist/`.

La generación de EXE debe hacerse en Windows; desde Linux no se puede producir un instalador Windows válido con `jpackage`.
