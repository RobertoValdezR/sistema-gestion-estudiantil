<#
  Arranca todo el Sistema de Gestión Estudiantil.

  Uso (desde la carpeta del proyecto, en PowerShell):
      .\iniciar.ps1                 # abre una ventana por microservicio
      .\iniciar.ps1 -Compilar       # compila primero con Maven
      .\iniciar.ps1 -SinVentanas    # en segundo plano, con logs en la carpeta logs\

  Orden: Eureka -> microservicios -> API Gateway.  Luego abre http://localhost:8080
#>
param([switch]$Compilar, [switch]$SinVentanas)

$ErrorActionPreference = 'Stop'
$raiz = $PSScriptRoot
Set-Location $raiz

# Java 21 (el instalado con JAVA_HOME)
$javaHome = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'Machine')
if ($javaHome) { $env:JAVA_HOME = $javaHome; $env:Path = "$javaHome\bin;$env:Path" }

# Claves de IA guardadas con "setx" (por si esta terminal se abrió antes de crearlas)
foreach ($v in 'GEMINI_API_KEY', 'ANTHROPIC_API_KEY') {
    if (-not [Environment]::GetEnvironmentVariable($v, 'Process')) {
        $valor = [Environment]::GetEnvironmentVariable($v, 'User')
        if ($valor) { [Environment]::SetEnvironmentVariable($v, $valor, 'Process') }
    }
}
if ($env:GEMINI_API_KEY) { Write-Host "IA: Gemini" -ForegroundColor Magenta }
elseif ($env:ANTHROPIC_API_KEY) { Write-Host "IA: Claude" -ForegroundColor Magenta }
else { Write-Host "IA: modo base de conocimiento (sin clave)" -ForegroundColor DarkYellow }

if ($Compilar) {
    Write-Host "Compilando el proyecto con Maven..." -ForegroundColor Cyan
    & "$raiz\mvnw.cmd" -q -B package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "Error al compilar." }
}

$servicios = @(
    @{ n = 'discovery-server';     p = 8761 },
    @{ n = 'auth-service';         p = 8081 },
    @{ n = 'estudiante-service';   p = 8082 },
    @{ n = 'academico-service';    p = 8083 },
    @{ n = 'facturacion-service';  p = 8084 },
    @{ n = 'notas-service';        p = 8085 },
    @{ n = 'anuncios-service';     p = 8086 },
    @{ n = 'ia-asistente-service'; p = 8087 },
    @{ n = 'api-gateway';          p = 8080 }
)

function Esperar-Puerto($puerto, $segundos = 90) {
    $limite = (Get-Date).AddSeconds($segundos)
    do {
        try { $c = New-Object Net.Sockets.TcpClient('localhost', $puerto); $c.Close(); return $true } catch { Start-Sleep -Milliseconds 700 }
    } while ((Get-Date) -lt $limite)
    return $false
}

New-Item -ItemType Directory -Force -Path "$raiz\logs" | Out-Null

$inicioTotal = Get-Date
# Se arranca UNO A LA VEZ: se espera a que cada servicio abra su puerto antes de lanzar el siguiente
# (menos carga de memoria y CPU que arrancar los 9 juntos).
foreach ($s in $servicios) {
    $jar = "$raiz\$($s.n)\target\$($s.n)-1.0.0.jar"
    if (-not (Test-Path $jar)) { throw "No existe $jar. Ejecute: .\iniciar.ps1 -Compilar" }

    if (Esperar-Puerto $s.p 1) {
        Write-Host ("{0,-22} puerto {1}  ya estaba corriendo" -f $s.n, $s.p) -ForegroundColor DarkGray
        continue
    }
    Write-Host ("Iniciando {0,-22} puerto {1} ..." -f $s.n, $s.p) -ForegroundColor Green -NoNewline
    $t0 = Get-Date
    if ($SinVentanas) {
        Start-Process java -ArgumentList '-Xmx256m', '-jar', "`"$jar`"" -WorkingDirectory $raiz -WindowStyle Hidden `
            -RedirectStandardOutput "$raiz\logs\$($s.n).log" -RedirectStandardError "$raiz\logs\$($s.n).err.log"
    } else {
        # Ruta RELATIVA (sin espacios): la ventana nueva arranca en la carpeta del proyecto.
        # Tee-Object muestra el log en la ventana y además lo guarda en logs\
        $jarRelativo = "$($s.n)\target\$($s.n)-1.0.0.jar"
        $cmd = "`$host.UI.RawUI.WindowTitle='$($s.n) :$($s.p)'; java -Xmx256m -jar $jarRelativo 2>&1 | Tee-Object -FilePath logs\$($s.n).log"
        Start-Process powershell -ArgumentList '-NoExit', '-Command', $cmd -WorkingDirectory $raiz
    }
    if (Esperar-Puerto $s.p 180) {
        Write-Host (" listo en {0:N0} s" -f ((Get-Date) - $t0).TotalSeconds) -ForegroundColor Green
    } else {
        Write-Host " NO respondió en 3 minutos" -ForegroundColor Red
        Write-Warning "Revise la ventana '$($s.n)' o el archivo logs\$($s.n).log"
        return
    }
}

# Esperar a que el Gateway ya encuentre los servicios en Eureka (prueba real de una ruta)
Write-Host "Esperando a que todos se registren en Eureka..." -ForegroundColor Cyan -NoNewline
$limite = (Get-Date).AddSeconds(90); $listo = $false
while ((Get-Date) -lt $limite -and -not $listo) {
    try { $null = Invoke-WebRequest -UseBasicParsing 'http://localhost:8080/api/academico/carreras' -TimeoutSec 5; $listo = $true }
    catch { Start-Sleep -Seconds 2 }
}
Write-Host ""
if ($listo) {
    Write-Host ("`nListo en {0:N0} s:  http://localhost:8080   (Eureka: http://localhost:8761)" -f ((Get-Date) - $inicioTotal).TotalSeconds) -ForegroundColor Yellow
    if (-not $SinVentanas) { Start-Process 'http://localhost:8080' }
} else {
    Write-Warning "El Gateway responde pero aun no encuentra los servicios. Espere unos segundos y abra http://localhost:8080"
}
