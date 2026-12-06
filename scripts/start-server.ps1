$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
$config = Join-Path $root "server.properties"
$serverJar = Join-Path $root "target\persian-learning-app-1.0-SNAPSHOT-server.jar"
$driver = Join-Path $root "target\lib\*"
if (-not (Test-Path $config)) {
    Write-Error "server.properties was not found. Copy src\main\resources\server.properties.example to server.properties and set the database password on this machine only."
    exit 1
}
if (-not (Test-Path $serverJar)) {
    Write-Error "The server artifact is missing. From the project folder run: mvn -q package"
    exit 1
}
$cp = "$serverJar;$driver"
& java -cp $cp com.persianlearning.deploy.ConfigCheckMain server $config
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java "-Dpersian.server.config=$config" -cp $cp com.persianlearning.server.ServerMain
exit $LASTEXITCODE
