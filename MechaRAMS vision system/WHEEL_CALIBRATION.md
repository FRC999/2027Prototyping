# 2026 wheel angle calibration

**Use Driver Station → Test with the robot disabled.** The robot reads the four
CANcoders while you hold the wheels aligned. SmartDashboard shows the replacement
numbers. Nothing gets written to a CANcoder, a Java file or a preference by the
calibration buttons. Leave the robot program running until you copy the results.

## Set up the laptop once

1. Open WPILib VS Code 2026. Choose **File → Open Folder** and open
   `VisionTestingAndCalibration` from branch `codex/vision-two-orange-pis-four-cameras`.
2. Close SmartDashboard. In VS Code click **Terminal → New Terminal**. Use PowerShell.
   From the folder containing `gradlew.bat`, run the following command if the widget
   has not already been installed on this Windows account.

   ```powershell
   .\tools\wheel-calibration\Install-WheelCalibration.ps1
   ```

   Look for **Installed** and a path ending in `SmartDashboard\extensions\Team999WheelCalibration.jar`.
   The installer uses `C:\Users\Public\wpilib\2026` by default. If WPILib lives elsewhere,
   supply `-WpilibRoot` followed by the path to its `2026` folder in quotes.
3. The robot also needs the code on this branch. If it has not been deployed,
   connect to the team 999 robot and leave it disabled. In VS Code press **Ctrl+Shift+P**,
   search for **WPILib: Deploy Robot Code**, select it and wait for a successful build
   and deploy. This starts a new robot program and clears any previous snapshot.
4. Open **FRC Driver Station**. Wait for **Communications** and **Robot Code** to turn
   green. Click **Disable**, then select **Test** in the Operations tab. Leave it disabled.
5. Open **SmartDashboard** from the WPILib tools folder. Use the **SmartDashboard**
   view. Select **View → Add... → Team 999 Wheel Calibration** once. If the panel is
   already in your saved layout, skip adding it again.
6. To move the panel, check **View → Editable**, drag it by its title to open space,
   then uncheck **View → Editable** so clicks reach the controls. Choose **File → Save**
   to keep the layout. The panel hides when you leave Test. Its entry in **Add...**
   remains available for layout editing.

![SmartDashboard ready for disabled Test capture in simulation](wheel-calibration-ready.png)

## Align and capture

1. Identify the front of the robot. Left and right are from the robot's perspective
   facing forward. Start at the front left. Use the team's forward mark on the module
   to distinguish forward from exactly backward. A straight line alone cannot tell
   these apart. If the forward mark is missing, identify it with the build lead first.
2. Use a straight chassis side rail as the front-to-back reference. Set a straightedge
   parallel to that rail using equal gaps at its front and rear. If using your existing
   laser reference, use the same equal-gap check on the projected line.
3. With the robot disabled and wheels free to turn, rotate the steering module by hand
   until the front and rear edges of the same flat wheel face are equally far from
   the reference. Keep the forward mark pointing forward. Repeat for the other three
   modules. The dashboard checks devices and cannot judge mechanical alignment.
4. Look for **Ready for wheel calibration**. Each row shows the CAN IDs and live
   status of the drive motor, turn motor and CANcoder. Hover over a clipped status
   to see its full text.
5. Click **Calibrate Angles** once. Leave all four wheels still until **Values frozen**
   appears. The counter follows the slowest encoder. Each wheel supplies 20 new
   readings. All four results appear together.
6. If a wheel moved during capture, click **Recalibrate** to clear the four numbers,
   correct the alignment and click **Calibrate Angles** again. A bump after capture
   cannot change a frozen result. Leaving Test hides it. Returning to Test restores
   it until **Recalibrate** or a robot program restart.

## Copy the replacements

1. In VS Code press **Ctrl+P**, type `Constants.java` and open
   [frc/robot/Constants.java](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java).
   Press **Ctrl+F** and find `ModuleConfig FRONT_LEFT`.
2. In SmartDashboard click the MOD 0 number and press **Ctrl+C**. In VS Code select
   only the fourth argument of its `new ModuleConfig(…)`, including any minus sign.
   Press **Ctrl+V**. Leave both surrounding commas in place.
3. Repeat for the other rows in the table. Use each value exactly as shown. It is
   the entire `angleOffsetRotations` value in rotations. The sign and the previous
   offset are already accounted for.

| Dashboard | Java constant in `SwerveConstants` | Drive / turn / encoder IDs before the number |
|---|---|---|
| MOD 0 · Front left | `FRONT_LEFT` | `11, 12, 21,` |
| MOD 1 · Front right | `FRONT_RIGHT` | `13, 14, 23,` |
| MOD 2 · Rear left | `BACK_LEFT` | `15, 16, 25,` |
| MOD 3 · Rear right | `BACK_RIGHT` | `17, 18, 27,` |

4. Press **Ctrl+S**. The current robot program still has the previous offsets.
   When ready to apply the replacements, deploy the saved code as in setup step 3.
   A deploy restarts the program. Copy every number you need before deploying.

## If the panel is not ready

| What you see | What to do |
|---|---|
| No menu item | Close SmartDashboard, run the installer under the Windows account that runs the dashboard, and reopen it. |
| Menu item exists but no panel | Select Test on Driver Station, confirm the robot program and dashboard are connected to the same robot, and use the saved SmartDashboard layout. Outside Test or with no live updates the panel hides. |
| Test enabled | Click **Disable**. Both buttons are inactive while enabled. The drive and steering commands stay neutral in Test. |
| Red motor or CANcoder status | Read the ID and hover for the full cause. Check the named device in Phoenix Tuner X. Missing or stale device data prevents capture. Check magnet alignment for a non-green magnet indication. |
| Waiting for offset | The robot is reading the configured magnet offsets. Failed reads retry automatically. |
| Amber motor warning | A connected motor reports a current fault. The panel shows its fault bits and identifies RotorFault1 when present. This warning alone allows capture. |
| Capture interrupted | Any partial sample set is discarded. Once ready, click **Calibrate Angles** again. Completed results stay frozen. |
| Clicks move the widget | Uncheck **View → Editable**. |

## How the numbers are calculated

The CANcoder absolute reading already includes its configured offset. For each module
the robot reads that offset back, unwraps the fresh readings around the first sample
to handle the half-turn boundary, and computes
`wrap(applied offset − mean absolute reading)` in the interval [−0.5, 0.5).
Twelve decimal places make the Java literal easy to copy. They do not indicate sensor accuracy.

## Repeat the desktop check

On Windows with WPILib 2026, close any running robot simulation. Open a PowerShell
terminal in `VisionTestingAndCalibration`. This runs the robot JAR with simulated
devices and Driver Station data. It does not deploy.

```powershell
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat compileJava test jacocoTestCoverageVerification jar extractReleaseNative
$jni = (Resolve-Path .\build\jni\release).Path
$env:PATH = "$jni;$env:PATH"
& "$env:JAVA_HOME\bin\java.exe" "-Djava.library.path=$jni" -cp .\build\libs\VisionTestingAndCalibration.jar .\tools\wheel-calibration\WheelCalibrationScreen.java
```

Look for **Wheel calibration simulation PASS**. The check sends dashboard requests
directly and tests a bad MOD 2 magnet, recovery, capture, neutral Test output, frozen
values across mode changes, reset, stale clicks and the return to Teleop. To exercise
the actual widget, use the setup and capture sections with the robot. Desktop results
alone cannot establish physical alignment or verify the installed robot wiring.
