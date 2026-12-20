# 2026 Worlds post-calibration trials | Desktop verification

## Reviewed plan v2 | 2026-12-20

On the 2026 trial branch after e751554, 112 JUnit tests, JaCoCo verification and
the robot JAR build passed. The offline Chromium test and robot loader checked
all 11 routes against the same independent +90° fixture, including every pose,
a second-leg conflict and a diagonal conflict. Browser checks also covered
closed boundaries, invalid inputs, legacy import and exact download round trips.
Java checked malformed plans, mismatched margins, altered starts and review hashes.

With the browser's two-box demo, the desktop robot refused FORWARD at 0° with
**Leg 1 / Crossbar** and completed REVERSE. Changing only heading to +90° in a
disposable copy blocked RIGHT on the same leg and box. Using the normal demo,
FOLLOW_FORWARD and SQUARE_LEFT completed. Hiding tags aborted FORWARD on MULTITAG_GAP.
One FORWARD run stopped with **PRECISION_TIMEOUT** while health read OK. Three
fresh JVM repeats finished. Cause unresolved. Investigate tracking, dwell and
scheduler timing before drawing conclusions about gains. Keep the timeout intact.
One completed follower run also showed a transient sensor stop after completion.
These checks used simulation only. Earlier all-route results below predate v2.

Run `node "MechaRAMS vision system/tools/field-creator.test.cjs"` from the repository
root with Node, Playwright and its Chromium installed. Supply an optional unused
output path to write the Crossbar plan for an isolated desktop copy. Follow page 11
for the file placement. Use the normal, unmodified checkout for the baseline tests.

Base revision `1df6bae`, branch `codex/localization-health-trajectories`. See the
[student guide](POST_CALIBRATION.md) and [printable copy](POST_CALIBRATION.pdf).

## Field creator and robot integration after 5b3cacb

The updated build passed 110 JUnit tests, the coverage gate and JAR build. Browser checks
in local Chromium covered importing the existing demo with byte preservation, adding,
editing and removing rectangles, invalid input, mismatched files, both downloads and reimport.
The robot loader additionally rejects empty maps, invalid dimensions, malformed rows,
duplicate keys, extra fields, trailing JSON, invalid revisions and unapproved hardware files.

The browser-exported two-area example on page 11 was run through the actual desktop
robot JAR with the normal deploy tree in a separate working directory. The FORWARD
arm attempt returned **ABORTED / BLOCKED_PATH** with **Leg 1 / Crossbar**.
REVERSE finished on that same map. FORWARD, FOLLOW_FORWARD and SQUARE_LEFT completed
with the normal one-area demo. To repeat the refusal check, substitute **FORWARD blocked**
in the harness command below after following page 11. Restore both demo files afterward.
The simulation uses the same loader and geometry as hardware but skips the mentor hash
approval. Hardware was not deployed or tested.

## Original guarded-trial checks at 5b3cacb

On December 20, 2026, the WPILib 2026 JDK compiled the project and built the
robot JAR. All 108 JUnit tests and the JaCoCo pure-logic coverage check passed.
The guard tests cover mode changes, release, stale holds, recovery and timeouts.
Geometry tests include an obstacle crossing between clear endpoints, inflated
rectangles, rotation at one point, field bounds and a 90-degree start.

The desktop harness runs the actual Robot lifecycle with simulated Driver Station
packets, NetworkTables, Phoenix, four PhotonVision simulators, the checked-in
8 × 4 m demo and synthetic mounts. It starts with both buttons held through enable,
requires WAIT_RELEASE and READY before a fresh hold, looks for the terminal status
and checks that a continued or renewed hold cannot restart motion. Each row below
is a separate process. See [captured status transitions](evidence/trial-desktop-status.txt).

| Screen | Expected and observed |
|---|---|
| FORWARD, REVERSE, LEFT, RIGHT | COMPLETE |
| CCW, CW | COMPLETE |
| OUT_BACK, SQUARE_LEFT, SQUARE_RIGHT | COMPLETE |
| DIAGONAL_TURN, FOLLOW_FORWARD | COMPLETE |
| FORWARD hide tags | ABORTED / MULTITAG_GAP |
| OUT_BACK release | ABORTED / RELEASED |
| FORWARD disable | ABORTED / MODE_OR_DISABLE |
| FORWARD remove simulated controller buttons | ABORTED / DS_XBOX_OR_FMS |

## Repeat on a Windows development PC

From `VisionTestingAndCalibration`, with hardware disconnected and the demo layout intact,
close any other simulator and run the following in PowerShell. The harness lives outside
the robot source tree. Use a separate JVM for each case.

```powershell
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat compileJava test jacocoTestCoverageVerification jar
$jni = (Resolve-Path 'build/jni/release').Path
$env:PATH = $jni + ';' + $env:PATH
$jar = 'build/libs/VisionTestingAndCalibration.jar'
New-Item -ItemType Directory -Force build/desktop-validation
& "$env:JAVA_HOME/bin/javac.exe" -cp $jar -d build/desktop-validation tools/TrialScreen.java
& "$env:JAVA_HOME/bin/java.exe" "-Djava.library.path=$jni" -cp "$jar;build/desktop-validation" TrialScreen FORWARD finish
```

Require `SCREEN PASS` for the requested case. Replace the final two arguments with
the route name and `finish`, or use `FORWARD gap`, `OUT_BACK release`,
`FORWARD disable` or `FORWARD unplug`. Logs are under `logs/sim`.

## What the checks do not establish

- These screens verify control flow in simulation. They do not establish physical accuracy,
  independence of the camera reference, real radio latency, stopping distance, safe gains,
  motor current margins or hardware watchdog timing. No robot or Pi was deployed.
- The first screen caught missing drive periodic calls without a default drive command.
  The trial profile explicitly registers the subsystem and checks gyro freshness. The
  original calibration branch was left untouched. Do the post-calibration drive-log
  comparisons here if drive telemetry is absent in that earlier build.
- Desktop runs emitted startup CAN freshness warnings and scheduler overruns. Inspect
  the real logs before proceeding. A later screen stopped on simulated steering stator
  limiting. The isolated Phoenix 26.3.0 flag 512 was checked against the named
  `getFault_StatorCurrLimit` signal. Only simulation permits that flag alone on a
  connected motor with fresh data. Hardware rejects all nonzero motor fault fields.
  A current-limiting event may abort a real run. Investigate it before repeating.
- The per-loop log is authoritative for timing. Dashboard summaries can lag by 0.2 s.
  Real limits, obstacle coordinates, approved file hash and mount rows remain unset.
  The software can check only the entered geometry. It cannot detect a moved obstacle.
  The hardware monitor pauses for the isolated enabled Test steering procedure.
