$root = Split-Path -Parent $PSScriptRoot
$teacherJar = Join-Path $root "target\persian-learning-app-1.0-SNAPSHOT-teacher.jar"
if (-not (Test-Path -LiteralPath $teacherJar)) {
    Write-Error "The teacher artifact is missing. Build the project with mvn package."
    exit 1
}
& java -jar $teacherJar
exit $LASTEXITCODE
