# A new extension loads on the next SmartDashboard launch. Close it before replacing an existing JAR.
[CmdletBinding()]
param(
    [string]$WpilibRoot = 'C:\Users\Public\wpilib\2026',
    [string]$Destination = (Join-Path $env:USERPROFILE 'SmartDashboard\extensions')
)
$ErrorActionPreference = 'Stop'
$dashboard = Join-Path $WpilibRoot 'tools\SmartDashboard.jar'
$compiler = Join-Path $WpilibRoot 'jdk\bin\javac.exe'
$archiver = Join-Path $WpilibRoot 'jdk\bin\jar.exe'
$source = Join-Path $PSScriptRoot 'TeleopGoalWidget.java'
$build = Join-Path ([IO.Path]::GetTempPath()) ("team999-widget-" + [guid]::NewGuid().ToString('N'))
$classes = New-Item -ItemType Directory -Path (Join-Path $build 'classes') -Force
$package = Join-Path $build 'Team999TeleopGoal.jar'
& $compiler --release 17 -encoding UTF-8 -classpath $dashboard -d $classes.FullName $source
if ($LASTEXITCODE -ne 0) { throw 'Widget compilation failed. Check the 2026 WPILib installation.' }
& $archiver --create --file $package -C $classes.FullName .
if ($LASTEXITCODE -ne 0) { throw 'Widget packaging failed.' }
New-Item -ItemType Directory -Force -Path $Destination | Out-Null
$target = Join-Path $Destination 'Team999TeleopGoal.jar'
Copy-Item -LiteralPath $package -Destination $target -Force
Write-Output "Installed $target"
Write-Output 'Restart SmartDashboard and add Team 999 Teleop Move to the dashboard layout.'
