# Team 999 | 2026 robot calibration day

**December 21 manual profile.** See [REPOSITION and A capture](DRIVER_PRACTICE.md#reposition-and-stationary-camera-capture)
and the [eight-tag sketch](field-surveys/2026-12-21/field.png). Use the
[December 21 layout](field-surveys/2026-12-21/practice-field.json) for the
stationary survey. This profile records samples without fusion or mount writes.

**Use the 2026 Worlds chassis.** Quest has been removed. This is a drivetrain and four-camera PhotonVision project. Deploying it replaces the robot program. Have a mentor confirm the target roboRIO and keep a copy of the competition program before deploying. No game mechanisms, Quest or Limelight are needed.

**Work in this order.** [Prepare and straighten the wheels](#1-prepare-the-robot) → [capture zero](#3-read-the-cancoders) → [verify steering](#4-verify-with-power-on-stands) → [make the field and configure both Pis](FIELD_AND_PHOTONVISION_2026.md) → [measure and verify the four mounts](CAMERA_SURVEY_2026.md). Use the [record sheet](CALIBRATION_SHEET_2026.md) for each build. See the [review and test evidence](REVIEW_2026.md) for engineering details.

## 1. Prepare the robot

1. Assign one mentor to the main breaker, one operator to the Driver Station and one recorder. Agree that anyone can call **STOP**. Wear safety glasses. Clear the area around every wheel and mechanism. Use the team's approved lifting procedure and load-rated, stable stands supporting the chassis. Check that wheels clear the stands and floor throughout steering travel. Never support the robot by hand. Follow the [FIRST safety manual](https://www.firstinspires.org/hubfs/web/program/all/safety-manual.pdf).
2. Click **Disable**. Turn the breaker off, disconnect the battery and make any stored energy safe. Secure moving mechanisms. Perform all hands-on alignment, marking and tool placement with power isolated. A disabled robot still has electrical power.
3. Identify the competition front using the Worlds markings. Stand behind the robot facing forward. Label front left FL, front right FR, back left BL, back right BR. This viewpoint defines left and right for the entire day. Photograph the original module witness marks. If the marks or actual forward side are unclear, stop and have the build lead identify them from the Worlds assembly. The tire alone has two straight positions.
4. Confirm the CANivore name `can` and Pigeon 2 ID 40 against the robot inventory. Compare the devices below with wiring labels and Phoenix Tuner X **Devices** before using power for steering. With the robot disabled and everyone clear, power up to inspect the device list if necessary. Resolve missing IDs, red faults, duplicate IDs or a different bus before deploying. Power off again for physical work. Do not use the Tuner generator to write a second set of offsets.
5. Locate the vertical steering pivots. Measure center to center across both rows, then along both sides. Team 999 [remeasured the steering pivots](CHASSIS_2026.md) at **567 mm across** both rows and **565 mm front to back** on both sides. The original calibration-only build and workbook predate this correction. Record actual measurements and tool uncertainty. Resolve discrepancies beyond uncertainty with the mentor. CTRE and PathPlanner agree on the measured branch at `f5db4c9`. The inherited effective wheel radius is **49.724815 mm**. Checking radius requires a separate wheel-only roll test later.

| Corner | Drive FX | Steer FX | CANcoder | Starting offset in rotations | Drive inverted |
|---|---:|---:|---:|---:|---|
| FL | 11 | 12 | 21 | −0.474365 | no |
| FR | 13 | 14 | 23 | −0.498047 | yes |
| BL | 15 | 16 | 25 | +0.003174 | no |
| BR | 17 | 18 | 27 | +0.001953 | yes |

Steer and encoder inversions are false on all four. These are [Worlds source values](https://github.com/FRC999/2026Competition/blob/a19f756f180eb846b9c6e708308f5f58a817ac58/2026Competition/src/main/java/frc/robot/Constants.java), pending today's verification.

### Load the branch and dashboard

1. On the laptop open **File Explorer**, enter `S:\MechaRAMS\2027Prototyping` in the address bar and press Enter. Right-click the folder background and choose **Open in Terminal**. On a different laptop use that laptop's checkout. Run these lines separately. If status shows work you did not expect, stop before switching. Preserve other students' edits.

```powershell
git status -sb
git fetch origin
git switch codex/2026-worlds-four-camera
git pull --ff-only
git rev-parse --short HEAD
```

2. Write down the commit. Launch **WPILib VS Code 2026**. Click **File → Open Folder**, choose the **VisionTestingAndCalibration** subfolder that contains `build.gradle` and `gradlew.bat` and click **Select Folder**. Trust only the verified team checkout.
3. Click **Terminal → New Terminal**. In PowerShell run the following. Wait for **BUILD SUCCESSFUL**. A failure means stop and save the first error.

```powershell
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat compileJava test jacocoTestCoverageVerification
```

4. With tools removed and people clear, connect the robot to the team network, restore power and open **FRC Driver Station**. On **Setup** (gear), check team **999**. Select **SmartDashboard** as the dashboard. If it is closed, launch `C:\Users\Public\wpilib\2026\tools\SmartDashboard.exe`. On the **Operation** tab click **Disable**. Check communications before deploying.
5. In VS Code press **Ctrl+Shift+P**, type **WPILib: Deploy Robot Code**, click it and confirm the team target if prompted. Wait for the deploy success message, robot restart and green **Communications** and **Robot Code**. Stay disabled. Confirm **Robot Profile** reads **2026 CALIBRATION ONLY**. If another profile appears, stop.
6. In SmartDashboard click **View → Editable** to move the widgets together. Turn **Editable** off to use them. Values and commands appear when the robot publishes them. The error and suggestion widgets first appear after a capture. Use **File → Save As** to save a separate calibration layout. If disconnected, check the team setting, the selected dashboard, the profile, the network and Driver Station code light before retrying. [WPILib dashboard instructions](https://docs.wpilib.org/en/stable/docs/software/dashboards/smartdashboard/smartdashboard-intro.html).
7. Learn the distinction below. The four mode choices are in [Driver Station](https://docs.wpilib.org/en/latest/docs/software/firstdriverstation/first-driver-station-introduction.html). SmartDashboard provides buttons and numbers. **Disable** is a separate control. Neither a selected mode nor a dashboard button alone powers the steering.

| Driver Station choice | Calibration build on the real robot |
|---|---|
| Teleoperated | Keep disabled for capture. Normal drive controls are blocked. |
| Autonomous | No Auto only. Leave disabled. |
| Practice | Do not use. Its timed sequence is unnecessary. |
| Test | Select while disabled for arming. Enable only during the supervised raised-wheel check in section 4. |

## 2. Align the wheels mechanically

**Laser setup applies to all three guides.** A mentor must identify the model, read the class label and manual, approve the workspace and follow manufacturer precautions. If unknown, leave the laser off and use taut string, a square, plumb bob and level. Ordinary safety glasses are not laser protection. Never aim at people, reflective parts or camera optics. Use matte tape, opaque beam stops and a controlled area below eye level. A plane may project in multiple directions, including behind the instrument. Block every exit path. Turn it off before moving it or changing targets. Follow [FDA laser guidance](https://www.fda.gov/radiation-emitting-products/laser-products-and-instruments/frequently-asked-questions-about-lasers).

1. Disable, isolate power again and verify the stands. Mark the center of each steering axis on matte tape on the floor with a plumb bob. Mark the midpoint of the two front pivots **F** and the two rear pivots **B**. Draw the line B→F and an arrow forward. The midpoint is **O**, the drivetrain origin. Cross-check that both diagonal lines through opposite pivots meet there. If the marks disagree, repeat the drops before continuing.
2. Extend B→F using the straight-line laser or a string through both marks. A single line on the floor establishes direction only. To transfer the line to another height, use the vertical plane or a square. Do not align by a bumper edge.
3. Make a parallel reference outside the left wheels. Use a carpenter's square at B and F to mark **the same perpendicular distance** to the left of each. Choose a distance that clears both tires. Connect these two marks and extend the line beyond both wheels. Repeat on the right. Check both ends with a tape. A laser through just one point can still be at the wrong angle.
4. Begin at FL. Turn the module gently by hand toward the known forward witness mark. Never force a binding gearbox. Use a straightedge against two equal spacers on a flat wheel face parallel to the rolling plane. Keep clear of raised lettering, hubs and tread bulges. Verify the contact surface with the mechanical lead. Extend the edge ahead of and behind the wheel.
5. Mark two points on the straightedge, for example 400 mm apart. Drop each to the floor with the plumb bob. Measure perpendicular gaps from each drop to the **same** parallel reference line. Alternately, set the vertical plane through both offset marks and read the line at each end on matte horizontal ruler cards at equal height. Write down front and rear gaps.
6. Rotate the module a little, re-seat the straightedge and repeat until the gaps agree within measurement uncertainty. A 2 mm gap difference over 400 mm means about 0.29° of skew, calculated with `atan2(2,400)`. A straightedge detects parallelism. **Check the forward mark again to eliminate the 180° alternative.**
7. Repeat on BL using the left line, then FR and BR using the right line. Have a second person remeasure all four independently. Record the readings. Remove all rulers, clamps, tape hanging near tread, laser and strings. Account for tools before restoring power.

## 3. Read the CANcoders

1. Restore power while clear. Leave Driver Station **Disabled**. Wait for robot code and a stable connection. Confirm no module moved. Never reach in to straighten a powered robot.
2. In SmartDashboard click **Wheel Zero - Capture (Disabled Only)** once. Watch **Wheel Zero Status** move from **READING** to **REVIEW - no changes written**. It reads the actual device configuration and collects 20 distinct absolute samples per wheel. Allow up to five seconds.
3. Find **Wheel Zero FL ConfiguredRot**, **Wheel Zero FL ErrorDeg** and **Wheel Zero FL SuggestedRot**. Repeat for FR, BL and BR. Copy all twelve numbers. ErrorDeg is signed residual steering angle in degrees. SuggestedRot is the complete replacement offset in rotations. It already accounts for the existing magnet offset.
4. Example only. If applied offset is −0.498 and error is +3.6°, subtract 3.6/360 = 0.010 from −0.498. Wrap −0.508 by adding 1 to obtain +0.492 rotations. A wrap does not mean the wheel turned a full revolution. Compare angles modulo one rotation. See [Phoenix magnet settings](https://api.ctr-electronics.com/phoenix6/stable/java/com/ctre/phoenix6/configs/MagnetSensorConfigs.html).
5. Repeat the capture. Then power off, re-seat the tool, independently repeat the alignment, remove tools and repeat the read. If repeatability is worse than your measurement uncertainty, investigate. Do not average a loose bracket or guessed forward mark. If the error is within measurement uncertainty, retain the existing offset.
6. If a correction is reproducible, have the mentor review the matching CANcoder ID and proposed replacement. In VS Code press **Ctrl+P**, type `Constants.java` and select `src/main/java/frc/robot/Constants.java`. Search for `FRONT_LEFT = new ModuleConfig`, `FRONT_RIGHT`, `BACK_LEFT` or `BACK_RIGHT`. Change only the fourth numeric argument, immediately after the CANcoder ID. Use decimal rotations, a keyboard minus sign and a decimal point. Keep IDs, inversions and coordinates unchanged. Do not also set the Phoenix Tuner magnet offset.
7. Save with **Ctrl+S**, inspect **Source Control → Constants.java** for unintended edits, build and deploy as in section 1. The robot applies the source configuration at startup. Reboot, read again at mechanical forward and verify the expected correction and repeatability before attempting powered steering. Record old and new values and the log. The button itself never writes offsets.

| Message | Action |
|---|---|
| REJECTED, ABORTED or CANCELLED | Disable and restart the procedure. Ignore retained numbers. |
| BUSY or READ FAILED in the [December 21 update](wheel-checks/2026-12-20/TIMING.md) | Stay disabled. BUSY means a previous read is still finishing. Check the logs for persistent failures. Neither result qualifies for Test. |
| CAN TIMEOUT, CHECK CAN CONFIG or TIMEOUT | Check the specified corner, device list, bus, firmware, offset and direction against the source. Diagnose persistent CAN errors first. |
| CHECK SENSOR OR MOTION, Module moved | Check magnet health, sample freshness and physical stability. Isolate power before touching anything. |
| STOP, more than 15° or NaN | No suggestions. Check forward orientation, swapped IDs, encoder mounting and old calibration. A 180° error is not corrected automatically. |

The 0.5° movement limit and 15° correction limit are software guardrails. They do not define the team's alignment accuracy.

## 4. Verify with power on stands

**This check physically turns the modules.** It uses the existing offsets. It cannot learn physical forward or verify drive motor polarity. Steering may also roll the tires through mechanical coupling even with neutral drive output. Do not perform it on the floor.

1. With the robot isolated, verify supports again. For a visible check, after verifying zero, turn one module a few degrees off its mark by hand. Keep all within 15°. Remove tools. Restore power, hands clear. Any offset suggestions from this intentionally displaced position must be discarded.
2. Plug an Xbox controller into the driver laptop. In Driver Station open **USB Devices**. Confirm the Xbox is assigned to **0**, move it to that slot if needed, and verify both bumper indicators separately with the robot disabled. Release both. Ensure no FMS is attached.
3. Under **Operation**, click **Disable**, then **Test**. Stay disabled. Run **Wheel Zero - Capture (Disabled Only)** again and require **REVIEW**. Within 60 seconds click **Wheel Zero - Arm Test (Disabled Only)** once. Require **Wheel Zero Test = ARMED**. A successful review can arm only once. A **FAULT** means stop and check the controller, Test selection, sensor health, alignment and recent capture. No bypass.
4. Clear the perimeter and confirm the mentor can cut power. With both bumpers released, within 30 seconds of arming click **Enable** in Test. Wait for **READY**. If **WAIT_RELEASE** appears, let go of both bumpers. If anything moves before both are pressed, immediately disable and cut power.
5. Hold **LB + RB** together. **STEERING** requests absolute zero at all four azimuths with drive neutral. Observe from a safe distance. Release either bumper immediately at alignment or at any unexpected sound or movement. The check ends after at most two seconds. Expect **RELEASED** or **TIMEOUT**. Re-pressing cannot restart it. On a fault, controller loss or unexpected motion, disable immediately. Use Driver Station emergency stop if needed.
6. Click **Disable** immediately. Confirm **OFF**. Isolate power. Inspect the witness marks and repeat the straightedge check. Power up disabled for a fresh read at true forward. Record outcomes for all four. If a straight wheel is reversed, halt for a mechanical and wiring review. Do not attempt a driving test to compensate.
7. Turn off and disconnect power before lowering the robot. Follow the team lift procedure. Survey cameras **on the floor at running weight**, never on these stands.

## 5. Drive Motor Check on blocks

Purpose: observe forward rotation, speed agreement, steering and stopping
together. An unloaded wheel check cannot establish floor tracking.

1. Secure the chassis on stands with wheels free and everyone clear.
   Keep a mentor ready to cut power and the operator ready to disable.
   Select Test while disabled. Release LB and RB on Xbox 0. This prevents
   an accidental start during preparation.
2. Click **Wheel Zero - Capture (Disabled Only)** once and require REVIEW.
   This reads the existing offsets and verifies stationary sensors. A code
   update alone does not require laser alignment.
3. Within 60 seconds click **Drive Motor Check - Arm (Disabled Only)** once.
   Require **Drive Motor Check = ARMED**, **Wheel Zero Test = OFF**.
   Each capture permits one check. The Teleop chooser has no role here.
4. With bumpers released and area clear, enable Test within 30 seconds.
   Require READY and no movement. This verifies neutral before consent.
5. Hold both bumpers together for about one second. DRIVING requests
   +0.65 V per drive motor with zero azimuth. Observe all four wheels
   from a safe distance. Tops should move toward the front. Release either
   bumper, immediately disable and confirm OFF. This tests early release.
   A two-second cutoff is automatic. Never wait enabled for log review.
6. For any unexpected movement, noise, loss of control or fault, immediately
   release and disable. Use emergency stop if needed. Keep clear until stopped
   and isolate power before inspection or moving the chassis.
7. Compare logged DriveMotorCheck/SpeedMps and AngleDeg in FL/FR/BL/BR order
   against Phoenix motor signals and observed direction. Use normal Drive
   telemetry after disable. Encoder signs alone cannot verify physical direction.

The output lease lasts at most 60 ms on the Phoenix thread. Absolute and
module angles must stay within 3 degrees. Wheel speeds must start below
0.03 m/s in magnitude. Measured speeds outside -0.05 to +0.60 m/s during
the pulse trip the guard. These are detection thresholds, not speed setpoints.
Leave Teleop unarmed on stands.

## 6. Wireless floor checks

Open the [two-page field card](Team999-Floor-Check.pdf) before disconnecting
from the internet. Verify Wi-Fi disabled on stands. Isolate power for lowering.
Use the [separate Teleop FLOOR modes](DRIVER_PRACTICE.md) to measure drift,
yaw and stopping before moving to static localization.

Continue with [the field and Pi setup](FIELD_AND_PHOTONVISION_2026.md).
