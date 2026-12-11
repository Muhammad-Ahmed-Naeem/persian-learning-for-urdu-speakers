param(
    [Parameter(Mandatory)][string]$MySqlDirectory,
    [Parameter(Mandatory)][string]$InnoCompiler,
    [string]$ManifestTool,
    [string]$VCRedist,
    [string]$Version = '4.0.0',
    [string]$SourceCommit
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$MySqlDirectory = (Resolve-Path $MySqlDirectory).Path
$InnoCompiler = (Resolve-Path -LiteralPath $InnoCompiler).Path
if (-not $ManifestTool) {
    $sdk = Join-Path ${env:ProgramFiles(x86)} 'Windows Kits/10/bin'
    $candidate = Get-ChildItem -Path (Join-Path $sdk '10.*/x64/mt.exe') -ErrorAction SilentlyContinue |
        Sort-Object { [version]$_.Directory.Parent.Name } -Descending | Select-Object -First 1
    if (-not $candidate) { throw 'Install the Windows SDK or supply its mt.exe with -ManifestTool.' }
    $ManifestTool = $candidate.FullName
}
$ManifestTool = (Resolve-Path -LiteralPath $ManifestTool).Path
$icon = (Join-Path $PSScriptRoot 'art/persian-learning.ico').Replace('\', '/')
if (-not $SourceCommit) {
    $SourceCommit = (git -C $root rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0) { throw 'Unable to determine the application source commit.' }
}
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
    param([string]$Name, [string]$Dependency, [string]$InputPath, [string[]]$Sources = @("$Name.java"))
    $classes = New-Item -ItemType Directory -Path (Join-Path $work "$Name-classes")
    $sourceFiles = $Sources | ForEach-Object { Join-Path $PSScriptRoot $_ }
    Invoke-BuildTool javac (@('-encoding','UTF-8','-cp',$Dependency,'-d',$classes.FullName) + $sourceFiles)
    $manifest = Join-Path $work "$Name.mf"
    Set-Content -LiteralPath $manifest -Encoding Ascii -Value @('Manifest-Version: 1.0',
        ('Class-Path: ' + (Split-Path $Dependency -Leaf)), '')
    Invoke-BuildTool jar @('--create','--file',(Join-Path $InputPath "$Name.jar"),
        '--manifest',$manifest,'-C',$classes.FullName,'.')
}

function Enable-UnicodeLauncherPaths {
    param([IO.FileInfo]$Launcher)
    $manifest = Join-Path $work 'launcher.manifest'
    $resource = $Launcher.FullName + ';#1'
    Invoke-BuildTool $ManifestTool @('-nologo',"-inputresource:$resource","-out:$manifest")
    $xml = [xml](Get-Content -Raw -LiteralPath $manifest)
    $ns = [Xml.XmlNamespaceManager]::new($xml.NameTable)
    $ns.AddNamespace('asm', 'urn:schemas-microsoft-com:asm.v3')
    $ns.AddNamespace('win', 'http://schemas.microsoft.com/SMI/2019/WindowsSettings')
    $settings = $xml.SelectSingleNode('//asm:application/asm:windowsSettings', $ns)
    $codepage = $settings.SelectSingleNode('win:activeCodePage', $ns)
    if (-not $codepage) {
        $codepage = $settings.AppendChild($xml.CreateElement('activeCodePage', $ns.LookupNamespace('win')))
    }
    $codepage.InnerText = 'UTF-8'
    $xml.Save($manifest)
    $Launcher.IsReadOnly = $false
    Invoke-BuildTool $ManifestTool @('-nologo','-manifest',$manifest,"-outputresource:$resource")
}

function New-ImageAndInstaller {
    param([string]$Role, [string]$Launcher, [string]$InputPath, [string[]]$Extras)
    $name = "Persian Learning $Role"
    $images = Join-Path $work 'images'
    Invoke-BuildTool jpackage (@('--type','app-image','--dest',$images,'--name',$Name,
        '--app-version',$Version,'--vendor','Persian Learning Project','--icon',$icon,
        '--input',$InputPath,'--main-jar',"$Launcher.jar",
        '--main-class',"com.persianlearning.packaging.$Launcher") + $Extras)
    $image = Join-Path $images $name
    Get-ChildItem -LiteralPath $image -Filter '*.exe' | ForEach-Object { Enable-UnicodeLauncherPaths $_ }
    Invoke-BuildTool $InnoCompiler @('/Qp',"/DRole=$Role","/DProductVersion=$Version",
        "/DImagePath=$image","/DOutputPath=$dist","/DPickerPath=$picker",
        (Join-Path $PSScriptRoot 'Setup.iss'))
}

$picker = Join-Path $work 'FolderPicker.exe'
$csc = Join-Path $env:WINDIR 'Microsoft.NET/Framework64/v4.0.30319/csc.exe'
Invoke-BuildTool $csc @('/nologo','/target:winexe','/optimize+',"/out:$picker",(Join-Path $PSScriptRoot 'FolderPicker.cs'))

$client = (Get-Item (Join-Path $target '*-client.jar')).FullName
$server = (Get-Item (Join-Path $target '*-server.jar')).FullName
$teacher = (Get-Item (Join-Path $target '*-teacher.jar')).FullName
$staging = New-Item -ItemType Directory -Path (Join-Path $work 'student')
Copy-Item -LiteralPath $client -Destination $staging.FullName
Set-Content -LiteralPath (Join-Path $staging.FullName 'SOURCE-COMMIT.txt') -Value $SourceCommit -Encoding Ascii
$studentSettings = Join-Path $work 'student-settings.properties'
Set-Content -LiteralPath $studentSettings -Encoding Ascii -Value @('arguments=--configure',"icon=$icon")
New-LauncherJar 'StudentLauncher' $client $staging.FullName
$studentExtras = @('--add-launcher',"Configure Student Connection=$studentSettings")
New-ImageAndInstaller 'Student' 'StudentLauncher' $staging.FullName $studentExtras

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
    'main-class=com.persianlearning.client.AdminWorkspaceMain',"icon=$icon")
$serverSettings = Join-Path $work 'server-settings.properties'
Set-Content -LiteralPath $serverSettings -Encoding Ascii -Value @('arguments=--configure',"icon=$icon")
New-LauncherJar 'ServerLauncher' $server $staging.FullName @('ServerLauncher.java','ServerDashboard.java')
$serverExtras = @('--add-launcher',"Persian Learning Teacher=$teacherSettings",
    '--add-launcher',"Configure Persian Learning Server=$serverSettings")
New-ImageAndInstaller 'Server' 'ServerLauncher' $staging.FullName $serverExtras

Get-ChildItem -LiteralPath $dist -Filter "Persian-Learning-*-$Version-Setup.exe" | Get-FileHash -Algorithm SHA256 |
    ForEach-Object { "$($_.Hash.ToLowerInvariant())  $(Split-Path $_.Path -Leaf)" } |
    Set-Content -LiteralPath (Join-Path $dist 'SHA256SUMS.txt') -Encoding Ascii
Write-Output "Build images and staging are in $work"
