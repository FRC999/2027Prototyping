# Offline sweep tools

[Replay instructions and reference recording](../../../MechaRAMS%20vision%20system/evidence/turn-sweep-20261229/README.md)
cover `analyze.py`. Camera slots must match the Team 999 December 29 order
03, 02, 10, 01. Both reports count per-camera results. A sequence gap,
a result with zero targets and a rejected pose have distinct meanings.
The constant-rate report groups passes by requested angular speed and
direction. The bands report uses measured absolute gyro speed.

## Desktop-only motion simulation

`SweepSim999.java` runs the production command against CTRE simulation
with four connected camera stubs. It does not model image formation,
vision corrections or real stopping accuracy. It exits with status 0 on
completion, 1 on simulation timeout, 2 on a stopped run or 3 on a thrown error.
The command takes roughly three minutes. Run from the robot project
directory with WPILib 2026 on Windows.

```powershell
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat build
if ($LASTEXITCODE) { throw 'Build failed' }
$project = (Get-Location).Path
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
$native = Join-Path $project 'build\jni\release'
$env:PATH = "$native;$env:PATH"
$work = New-Item -ItemType Directory -Force -Path (Join-Path $env:TEMP 'Team999-sweep-sim')
Push-Location $work.FullName
try {
    & $java "-Djava.library.path=$native" -cp "$project\build\libs\VisionTestingAndCalibration.jar" "$project\tools\turn-sweep\SweepSim999.java"
} finally {
    Pop-Location
}
```
