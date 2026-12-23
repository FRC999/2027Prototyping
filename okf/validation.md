---
type: Evidence
title: Desktop verification and unresolved checks
description: Lists reproducible checks for the reviewed plan implementation and the limits of this evidence.
tags: [testing, simulation, localization]
---

# December 21 handoff

[Latest diagnostics](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md)
include the Teleop timeline and evidence limits. The mentor reported success
with `3fe0ee5`. No independent validation of that manual revision was performed.

## Driver practice at 422f6d3 | 2026-12-20

**Earlier hardware**. [December 21 diagnostics](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md) cover
the deployed `5dc03bc` build, 123 tests, two disabled simulation reviews
and two disabled hardware reviews. Motion has not been qualified.

**Later hardware evidence at `63a8056`** — [Four disabled wheel checks](../MechaRAMS%20vision%20system/wheel-checks/2026-12-20/README.md)
show a peak 861.406 ms cycle on capture 3 and 20.369 ms on capture 4.
The [Driver Station trace](../MechaRAMS%20vision%20system/wheel-checks/2026-12-20/TIMING.md)
identifies a failed configuration read in that long cycle. Its duration is
unmeasured. Hold motion. The subsequent `23ede59` candidate passed
121 tests and coverage. A simulated 862 ms worker delay left the peak
capture loop at 3.605 ms. `23ede59` was deployed December 21. See the timing investigation for the disabled idle baseline. The following
earlier results are desktop-only.

WPILib 2026 compilation, 117 JUnit tests, JaCoCo gate and JAR passed.
[Driver practice](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md) is the
new default. No hardware was connected, enabled or deployed by the assistant.

- DriveScreen exercised the full Robot lifecycle with simulated Driver Station
  packets and Phoenix. It checked the default, centered sticks, fresh hold,
  both release paths, mode change, disconnect, disable and no restart.
- Straight Check requested ±0.45 m/s with zero lateral and yaw requests despite
  off-axis inputs. Practice requested 0.73 m/s at half forward. Strafe and
  turn signs agreed with simulated feedback.
- The first full-stick run stopped on SENSOR_FAULT. The saved log ended before
  the specific fault. Added LastSensorFault to the harness failure message.
  Nine fresh runs passed. The last requested 5.85 m/s and sampled 4.94 m/s in
  simulation. Startup CAN freshness warnings occurred. Root cause remains open.
  Do not waive the interlock or infer physical speed or safe stopping distance.
- TrialScreen automatically selects the separate vision simulation. FORWARD
  release and finish passed. The older precision timeout remains unresolved.

From VisionTestingAndCalibration use the WPILib 2026 JDK with the robot
disconnected. Start with FRC999_LEGACY_SIM and FRC999_TRIAL_SIM unset.

```powershell
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat compileJava test jacocoTestCoverageVerification jar
$jni = (Resolve-Path 'build/jni/release').Path
$env:PATH = $jni + ';' + $env:PATH
$jar = 'build/libs/VisionTestingAndCalibration.jar'
New-Item -ItemType Directory -Force build/desktop-validation
& "$env:JAVA_HOME/bin/javac.exe" -cp $jar -d build/desktop-validation tools/DriveScreen.java
foreach ($case in 'straight','practice','full','switch','unplug','disable') {
  & "$env:JAVA_HOME/bin/java.exe" "-Djava.library.path=$jni" -cp "$jar;build/desktop-validation" DriveScreen $case
  if ($LASTEXITCODE -ne 0) { throw "DriveScreen failed for $case" }
}
```

## Earlier validation at implementation 7925be6

The Gradle build, 112 JUnit tests, JaCoCo gate and JAR passed. The browser
and Java independently checked all targets and first blockers against
`VisionTestingAndCalibration/src/test/resources/preview.json`. For the offline
browser test run these PowerShell commands from the checkout root with Node
and npm installed. This keeps test dependencies outside the repository.

```powershell
$deps = Join-Path $env:TEMP 'frc999-browser-test'
npm install --prefix "$deps" playwright
$env:NODE_PATH = Join-Path $deps 'node_modules'
& "$deps/node_modules/.bin/playwright.cmd" install chromium
node "MechaRAMS vision system/tools/field-creator.test.cjs"
```

Use [the harness instructions](https://github.com/FRC999/2027Prototyping/blob/codex/localization-health-trajectories/MechaRAMS%20vision%20system/TRIAL_EVIDENCE.md) with the robot disconnected.
At 0° the two-box Crossbar demo blocked FORWARD and allowed REVERSE. At +90°
it blocked RIGHT. The normal demo completed FOLLOW_FORWARD and SQUARE_LEFT.
Suppressing tags aborted FORWARD. One clear FORWARD timed out despite healthy
localization, then three repeats completed. Inspect trial targets and outputs,
controller finish conditions, localization timestamps and loop timing on repeats.
A transient sensor fault appeared after one follower completion. Do not widen
limits based on these screens.

No real hardware deployment, braking test or field accuracy measurement was
performed. Obtain [calibration records](robot.md) and independently verify
[the field plan](plans.md). Return to [the restart checklist](resume.md).
