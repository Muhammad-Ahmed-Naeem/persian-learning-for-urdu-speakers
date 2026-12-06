$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
$config = Join-Path $root "client.properties"
$clientJar = Join-Path $root "target\persian-learning-app-1.0-SNAPSHOT-client.jar"
if (-not (Test-Path $config)) {
    Write-Error "client.properties was not found. Copy src\main\resources\client.properties.example to client.properties and set the server host, registry port, and service name."
    exit 1
}
if (-not (Test-Path $clientJar)) {
    Write-Error "The client artifact is missing. From the project folder run: mvn -q package"
    exit 1
}
& java -cp $clientJar com.persianlearning.deploy.ConfigCheckMain client $config
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& java "-Dpersian.client.config=$config" -cp $clientJar com.persianlearning.client.ClientMain
exit $LASTEXITCODE
