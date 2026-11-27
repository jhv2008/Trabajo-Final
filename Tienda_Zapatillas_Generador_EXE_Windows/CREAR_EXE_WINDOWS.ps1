# TiendaZapatillas — generador portable para Windows (sin WiX)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

function Paso([string]$s) { Write-Host "`n== $s ==" -ForegroundColor Cyan }
function Ejecutar([string]$exe, [string[]]$argumentos) {
    & $exe @argumentos
    if ($LASTEXITCODE -ne 0) { throw "Error $LASTEXITCODE al ejecutar $exe" }
}
function JdkValido([string]$jdkPath) {
    if ([string]::IsNullOrWhiteSpace($jdkPath)) { return $false }
    foreach ($exe in @('java.exe','javac.exe','jlink.exe','jpackage.exe')) {
        if (-not (Test-Path -LiteralPath (Join-Path $jdkPath ("bin\"+$exe)))) { return $false }
    }
    return $true
}
Paso 'Localizando JDK 21 o superior'
$candidatos = New-Object System.Collections.Generic.List[string]
if ($env:JAVA_HOME) { $candidatos.Add($env:JAVA_HOME) }
$jdks = Join-Path $env:USERPROFILE '.jdks'
if (Test-Path $jdks) {
    Get-ChildItem -LiteralPath $jdks -Directory | Where-Object { $_.Name -match '21|22|23|24|25|26' } |
        Sort-Object @{Expression={if ($_.Name -match '21') {0} else {1}}} |
        ForEach-Object { $candidatos.Add($_.FullName) }
}
foreach ($base in @('C:\Program Files\Java', 'C:\Program Files\Microsoft', 'C:\Program Files\Eclipse Adoptium')) {
    if (Test-Path $base) {
        Get-ChildItem -LiteralPath $base -Directory | ForEach-Object { $candidatos.Add($_.FullName) }
    }
}
$jdk = $null
foreach ($c in $candidatos) {
    if (JdkValido $c) {
        $javacLine = (& (Join-Path $c 'bin\javac.exe') -version | Out-String).Trim()
        if ($javacLine -match '^javac (\d+)' -and [int]$Matches[1] -ge 21) {
            $jdk=$c; break
        }
    }
}
if (-not $jdk) { throw 'No se encontró JDK 21+ con javac, jlink y jpackage. Configura JAVA_HOME con la ruta de tu JDK en IntelliJ.' }
$env:JAVA_HOME = $jdk
$env:PATH = (Join-Path $jdk 'bin') + ';' + $env:PATH
Write-Host "JDK: $jdk" -ForegroundColor Green
$proyecto = Join-Path $PSScriptRoot 'SysVentas'
$mvn = Join-Path $proyecto 'mvnw.cmd'
if (-not (Test-Path -LiteralPath $mvn)) { throw 'No se encontró SysVentas\mvnw.cmd' }

Paso 'Compilando el proyecto y descargando dependencias necesarias'
$deps = Join-Path $PSScriptRoot 'DEPENDENCIAS_TEMPORALES'
$entrada = Join-Path $PSScriptRoot 'EMPAQUETADO_TEMPORAL'
$runtime = Join-Path $PSScriptRoot 'RUNTIME_TEMPORAL'
$salida = Join-Path $PSScriptRoot 'SALIDA_EXE'
# Limpiar exclusivamente las carpetas temporales del generador.
# jlink requiere que la ruta de --output NO exista antes de ejecutarse.
foreach ($path in @($deps, $entrada, $runtime)) {
    if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path -Force -Recurse }
}
# Estas dos carpetas sí se necesitan antes de copiar los archivos.
foreach ($path in @($deps, $entrada)) {
    New-Item -ItemType Directory -Path $path -Force | Out-Null
}
# RUNTIME_TEMPORAL debe permanecer inexistente: jlink lo creará.
Push-Location $proyecto
try {
    Ejecutar -exe $mvn -argumentos @('-B', 'clean', 'package',
        'org.apache.maven.plugins:maven-dependency-plugin:3.7.1:copy-dependencies',
        '-DincludeScope=runtime', "-DoutputDirectory=$deps")
} finally { Pop-Location }
$jarApp = Join-Path $proyecto 'target\SysVentas-1.0-SNAPSHOT.jar'
if (-not (Test-Path $jarApp)) { throw "El JAR principal no aparece: $jarApp" }
$dependencias = @(Get-ChildItem -LiteralPath $deps -Filter '*.jar')
if ($dependencias.Count -lt 10) { throw 'Faltan dependencias del proyecto; comprueba Maven e Internet.' }
$winFx = @($dependencias | Where-Object { $_.Name -match '^javafx-graphics-.*-win\.jar$' })
if ($winFx.Count -eq 0) { throw 'Falta javafx-graphics para Windows. Maven debe resolver dependencias en Windows.' }
Copy-Item -LiteralPath $jarApp -Destination (Join-Path $entrada 'TiendaZapatillas-app.jar')
Copy-Item -Path (Join-Path $deps '*.jar') -Destination $entrada
Write-Host "Dependencias JAR: $($dependencias.Count)" -ForegroundColor Green

Paso 'Construyendo runtime Java'
Ejecutar -exe (Join-Path $jdk 'bin\jlink.exe') -argumentos @('--add-modules', 'java.se,jdk.crypto.ec,jdk.unsupported,jdk.charsets,jdk.zipfs',
    '--strip-debug', '--no-header-files', '--no-man-pages', '--output', $runtime)

Paso 'Creando TiendaZapatillas.exe (carpeta portable, sin WiX)'
if (-not (Test-Path $salida)) { New-Item -ItemType Directory -Path $salida | Out-Null }
$target = Join-Path $salida 'TiendaZapatillas'
if (Test-Path $target) {
    $backup = Join-Path $salida ('TiendaZapatillas_anterior_' + (Get-Date -Format 'yyyyMMdd_HHmmss'))
    Move-Item -LiteralPath $target -Destination $backup
    Write-Host "Version anterior conservada en: $backup" -ForegroundColor Yellow
}
$diagnostico = Join-Path $PSScriptRoot 'recursos\diagnostico.properties'
$ico = Join-Path $PSScriptRoot 'recursos\TiendaZapatillas.ico'
$argumentos = @('--type','app-image','--name','TiendaZapatillas',
    '--input',$entrada,'--dest',$salida,'--runtime-image',$runtime,
    '--main-jar','TiendaZapatillas-app.jar','--main-class','pe.edu.upeu.sysventas.App',
    '--icon',$ico,'--app-version','1.0','--vendor','Proyecto de Sistemas',
    '--java-options','-Dtienda.zapatillas.exe=true',
    '--java-options','-Dfile.encoding=UTF-8',
    '--add-launcher',('TiendaZapatillas-Diagnostico=' + $diagnostico))
Ejecutar -exe (Join-Path $jdk 'bin\jpackage.exe') -argumentos $argumentos
$exe = Join-Path $target 'TiendaZapatillas.exe'
if (-not (Test-Path $exe)) { throw 'jpackage terminó pero no encontramos TiendaZapatillas.exe' }
Write-Host "`nEJECUTABLE CREADO: $exe" -ForegroundColor Green
Write-Host 'Datos H2: %LOCALAPPDATA%\TiendaZapatillas\data\tienda_zapatillas.mv.db'
Write-Host 'NOTA: esta nueva base se crea en el primer inicio; no borra la del proyecto en IntelliJ.'
Write-Host 'Copia toda la carpeta TiendaZapatillas si deseas trasladar el programa, no solo el .exe.'
Write-Host 'Si falla la apertura, ejecuta TiendaZapatillas-Diagnostico.exe.'
