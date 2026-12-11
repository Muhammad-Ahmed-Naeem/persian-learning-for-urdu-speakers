param(
    [Parameter(Mandatory)][string]$MySqlDirectory,
    [Parameter(Mandatory)][string]$WixDirectory,
    [string]$VCRedist,
    [string]$Version = '4.0.0',
    [string]$SourceCommit = '681bedebe0ba56cb41e62123490cd341d34dc0aa'
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$MySqlDirectory = (Resolve-Path $MySqlDirectory).Path
$env:Path = (Resolve-Path $WixDirectory).Path + ';' + $env:Path
$work = Join-Path ([IO.Path]::GetTempPath()) ('persian-installers-' + [guid]::NewGuid().ToString('N'))
$dist = Join-Path $root 'dist'
$target = Join-Path $root 'target'
New-Item -ItemType Directory -Path $work,$dist -Force | Out-Null

function Invoke-BuildTool {
    param([string]$Tool, [string[]]$Arguments)
    & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Tool failed (exit code $LASTEXITCODE)." }
}

function New-LauncherJar {
    param([string]$Name, [string]$Dependency, [string]$InputPath)
    $classes = New-Item -ItemType Directory -Path (Join-Path $work "$Name-classes")
    Invoke-BuildTool javac @('-encoding','UTF-8','-cp',$Dependency,'-d',$classes.FullName,
        (Join-Path $PSScriptRoot "$Name.java"))
    $manifest = Join-Path $work "$Name.mf"
    Set-Content -LiteralPath $manifest -Encoding Ascii -Value @('Manifest-Version: 1.0',
        ('Class-Path: ' + (Split-Path $Dependency -Leaf)), '')
    Invoke-BuildTool jar @('--create','--file',(Join-Path $InputPath "$Name.jar"),
        '--manifest',$manifest,'-C',$classes.FullName,'.')
}

function New-ImageAndInstaller {
    param([string]$Name, [string]$Launcher, [string]$InputPath, [string[]]$Extras)
    $images = Join-Path $work 'images'
    Invoke-BuildTool jpackage (@('--type','app-image','--dest',$images,'--name',$Name,
        '--app-version',$Version,'--vendor','Persian Learning Project',
        '--input',$InputPath,'--main-jar',"$Launcher.jar",
        '--main-class',"com.persianlearning.packaging.$Launcher") + $Extras)
    Invoke-BuildTool jpackage @('--type','msi','--app-image',(Join-Path $images $Name),'--dest',$dist,'--name',$Name,
        '--app-version',$Version,'--vendor','Persian Learning Project','--win-per-user-install',
        '--win-menu','--win-menu-group','Persian Learning','--win-dir-chooser')
}

$client = (Get-Item (Join-Path $target '*-client.jar')).FullName
$server = (Get-Item (Join-Path $target '*-server.jar')).FullName
$teacher = (Get-Item (Join-Path $target '*-teacher.jar')).FullName
$staging = New-Item -ItemType Directory -Path (Join-Path $work 'student')
Copy-Item -LiteralPath $client -Destination $staging.FullName
Set-Content -LiteralPath (Join-Path $staging.FullName 'SOURCE-COMMIT.txt') -Value $SourceCommit -Encoding Ascii
$studentSettings = Join-Path $work 'student-settings.properties'
Set-Content -LiteralPath $studentSettings -Encoding Ascii -Value @('arguments=--configure','win-menu=true')
New-LauncherJar 'StudentLauncher' $client $staging.FullName
$studentExtras = @('--add-launcher',"Configure Student Connection=$studentSettings")
New-ImageAndInstaller 'Persian Learning Student' 'StudentLauncher' $staging.FullName $studentExtras

$staging = New-Item -ItemType Directory -Path (Join-Path $work 'server')
Copy-Item -LiteralPath $server,$teacher -Destination $staging.FullName
Copy-Item -LiteralPath (Join-Path $target 'lib') -Destination $staging.FullName -Recurse
Set-Content -LiteralPath (Join-Path $staging.FullName 'SOURCE-COMMIT.txt') -Value $SourceCommit -Encoding Ascii
$mysql = New-Item -ItemType Directory -Path (Join-Path $staging.FullName 'mysql')
Copy-Item -LiteralPath @((Join-Path $MySqlDirectory 'share'),(Join-Path $MySqlDirectory 'LICENSE'),
    (Join-Path $MySqlDirectory 'README')) -Destination $mysql.FullName -Recurse
$mysqlBin = New-Item -ItemType Directory -Path (Join-Path $mysql.FullName 'bin')
foreach ($exe in @('mysqld.exe','mysql.exe','mysqladmin.exe')) {
    Copy-Item -LiteralPath (Join-Path $MySqlDirectory "bin/$exe") -Destination $mysqlBin.FullName
}
Get-ChildItem -LiteralPath (Join-Path $MySqlDirectory 'bin') -Filter '*.dll' |
    Where-Object Name -NotLike '*-debug.dll' | Copy-Item -Destination $mysqlBin.FullName
if ($VCRedist) {
    $redistributable = Get-Item -LiteralPath $VCRedist
    $signature = Get-AuthenticodeSignature -LiteralPath $redistributable.FullName
    if ($signature.Status -ne 'Valid' -or $signature.SignerCertificate.Subject -notmatch 'Microsoft Corporation') {
        throw 'The Visual C++ Redistributable must have a valid Microsoft signature.'
    }
    Copy-Item -LiteralPath $redistributable.FullName -Destination (Join-Path $mysql.FullName 'VC_redist.x64.exe')
}
$plugins = Join-Path $MySqlDirectory 'lib/plugin'
if (Test-Path -LiteralPath $plugins) {
    $mysqlLib = New-Item -ItemType Directory -Path (Join-Path $mysql.FullName 'lib')
    Copy-Item -LiteralPath $plugins -Destination $mysqlLib.FullName -Recurse
}
$schemas = New-Item -ItemType Directory -Path (Join-Path $staging.FullName 'database')
foreach ($name in @('schema.sql','demo-lessons.sql')) {
    Copy-Item -LiteralPath (Join-Path $root "database/$name") -Destination $schemas.FullName
}
$teacherSettings = Join-Path $work 'teacher.properties'
Set-Content -LiteralPath $teacherSettings -Encoding Ascii -Value @(
    ('main-jar=' + (Split-Path $teacher -Leaf)),
    'main-class=com.persianlearning.client.AdminWorkspaceMain','win-console=false','win-menu=true')
$serverSettings = Join-Path $work 'server-settings.properties'
Set-Content -LiteralPath $serverSettings -Encoding Ascii -Value @('arguments=--configure','win-console=false','win-menu=true')
New-LauncherJar 'ServerLauncher' $server $staging.FullName
$serverExtras = @('--win-console','--add-launcher',"Persian Learning Teacher=$teacherSettings",
    '--add-launcher',"Configure Persian Learning Server=$serverSettings")
New-ImageAndInstaller 'Persian Learning Server' 'ServerLauncher' $staging.FullName $serverExtras

Get-ChildItem -LiteralPath $dist -Filter "*-$Version.msi" | Get-FileHash -Algorithm SHA256 |
    ForEach-Object { "$($_.Hash.ToLowerInvariant())  $(Split-Path $_.Path -Leaf)" } |
    Set-Content -LiteralPath (Join-Path $dist 'SHA256SUMS.txt') -Encoding Ascii
Write-Output "Build images and staging are in $work"
