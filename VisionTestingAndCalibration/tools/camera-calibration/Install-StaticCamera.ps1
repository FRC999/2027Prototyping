# Close SmartDashboard before installation. The solver uses a per-user virtual environment.
[CmdletBinding()]
param(
    [string]$WpilibRoot = 'C:\Users\Public\wpilib\2026',
    [string]$Python = 'python',
    [string]$Destination = (Join-Path $env:USERPROFILE 'SmartDashboard\extensions')
)
$ErrorActionPreference = 'Stop'
$base = Join-Path $env:LOCALAPPDATA 'Team999\CameraCalibration'
$venv = Join-Path $base 'venv'
$interpreter = Join-Path $venv 'Scripts\python.exe'
if (!(Test-Path -LiteralPath $interpreter)) {
    & $Python -m venv $venv
    if ($LASTEXITCODE) { throw 'Use 64-bit Python 3.13 for the offline solver.' }
}
& $interpreter -m pip install --disable-pip-version-check -r "$PSScriptRoot\requirements.txt"
if ($LASTEXITCODE) { throw 'Python dependency installation failed.' }
$classes = Join-Path ([IO.Path]::GetTempPath()) ("team999-camera-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $classes | Out-Null
& "$WpilibRoot\jdk\bin\javac.exe" --release 17 -encoding UTF-8 -classpath "$WpilibRoot\tools\SmartDashboard.jar" -d $classes "$PSScriptRoot\StaticCameraWidget.java"
if ($LASTEXITCODE) { throw 'Camera widget compilation failed.' }
New-Item -ItemType Directory -Force -Path $Destination | Out-Null
& "$WpilibRoot\jdk\bin\jar.exe" --create --file "$Destination\Team999StaticCamera.jar" -C $classes .
if ($LASTEXITCODE) { throw 'Close SmartDashboard and retry installation.' }
Copy-Item -LiteralPath "$PSScriptRoot\solve.py" -Destination $base -Force
Write-Output "Installed Team 999 Static Camera Calibration in $Destination"
Write-Output "Laptop files in $base"
