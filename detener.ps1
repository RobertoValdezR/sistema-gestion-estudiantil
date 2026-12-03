<#
  Detiene todos los microservicios del SGE (los procesos java que usan los puertos 8080-8087 y 8761).
#>
$puertos = 8080, 8081, 8082, 8083, 8084, 8085, 8086, 8087, 8761
$pids = Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue |
        Where-Object { $puertos -contains $_.LocalPort } |
        Select-Object -ExpandProperty OwningProcess -Unique
foreach ($id in $pids) {
    $p = Get-Process -Id $id -ErrorAction SilentlyContinue
    if ($p -and $p.ProcessName -eq 'java') {
        Stop-Process -Id $id -Force
        Write-Host "Detenido proceso java $id"
    }
}
Write-Host "Sistema detenido."
