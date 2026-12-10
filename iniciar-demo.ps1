param(
    [string]$UsuarioMySql = 'root',
    [ValidateRange(1,65535)][int]$PuertoMySql = 3306,
    [ValidateRange(1,65535)][int]$Puerto = 8082
)

$ErrorActionPreference = 'Stop'

# Las variables solo se aplican a los procesos iniciados por esta ejecución.
$variables = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'SPRING_PROFILES_ACTIVE', 'COLEGIO_BIBLIOTECA_DIR')
$anteriores = @{}
foreach ($nombre in $variables) {
    $anteriores[$nombre] = [Environment]::GetEnvironmentVariable($nombre, 'Process')
}

Push-Location -LiteralPath $PSScriptRoot
try {
    $java = Get-Command java.exe -ErrorAction Stop
    & $java.Source -version
    if ($LASTEXITCODE -ne 0) { throw 'Java no pudo iniciarse. Comprueba la instalación de JDK 21.' }

    $cred = Get-Credential -UserName $UsuarioMySql -Message 'Ingresa la contraseña de tu cuenta local de MySQL'
    if ($null -eq $cred) { throw 'Se canceló la configuración de MySQL.' }

    $env:DB_USERNAME = $cred.UserName
    $env:DB_PASSWORD = $cred.GetNetworkCredential().Password
    $env:DB_URL = "jdbc:mysql://localhost:$PuertoMySql/colegio_demo?createDatabaseIfNotExist=true"
    $env:COLEGIO_BIBLIOTECA_DIR = Join-Path $PSScriptRoot 'datos\demo-biblioteca'
    Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue

    & .\mvnw.cmd -B -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw 'La compilación falló. Revisa las líneas de ERROR de Maven.' }

    $jar = '.\target\demo-0.0.1-SNAPSHOT.jar'
    & $java.Source -jar $jar '--spring.profiles.active=migrar'
    if ($LASTEXITCODE -ne 0) { throw 'La migración falló. Revisa el servicio, la contraseña y los permisos de MySQL.' }

    $env:DB_URL = "jdbc:mysql://localhost:$PuertoMySql/colegio_demo"
    Write-Host "Cuando el portal termine de arrancar, abre http://localhost:$Puerto/login"
    & $java.Source -jar $jar '--spring.profiles.active=demo' "--server.port=$Puerto"
    if ($LASTEXITCODE -ne 0) { throw 'El portal se detuvo. Revisa el error de Spring Boot.' }
} finally {
    foreach ($nombre in $variables) {
        [Environment]::SetEnvironmentVariable($nombre, $anteriores[$nombre], 'Process')
    }
    Pop-Location
}
