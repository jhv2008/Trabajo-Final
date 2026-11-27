# Empaquetado Windows: genera un instalador EXE usando jpackage del JDK 21.
# Ejecutar desde PowerShell dentro de la carpeta SysVentas.
$ErrorActionPreference = 'Stop'

Write-Host '1/2 - Construyendo la imagen de ejecución JavaFX...'
& .\mvnw.cmd clean javafx:jlink
if ($LASTEXITCODE -ne 0) { throw 'Falló Maven. Revise JDK 21 y conexión a Internet para descargar dependencias.' }

Write-Host '2/2 - Generando instalador EXE...'
New-Item -ItemType Directory -Force -Path '.\dist' | Out-Null
jpackage --type exe --name TiendaZapatillas --app-image '.\target\app' --dest '.\dist' --vendor 'Proyecto académico - Tienda de Zapatillas' --description 'Sistema de ventas JavaFX con base de datos H2'
if ($LASTEXITCODE -ne 0) { throw 'Falló jpackage. Verifique que esté instalado WiX Toolset para generar EXE.' }
Write-Host 'EXE generado en .\dist'
