# Team 999 | Post-calibration trials

## 1. Keep the calibration build and test build separate

**For the 2026 Worlds robot.** Complete the calibration workbook on `codex/2026-worlds-four-camera` first. Keep its tested commit, four approved camera transforms, offsets, field JSON, both Pi exports and logs. This branch has no measured site or camera data at publication. It cannot start real trajectories as shipped.

1. Ask the mentor for the calibration commit and repository location. Close VS Code. Open File Explorer, open `S:\MechaRAMS\2027Prototyping` or the team checkout, right-click empty space and click **Open in Terminal**. Type `git status -sb`. If edits are listed, stop and have the mentor preserve them first.
2. In PowerShell run `git fetch origin`. Run `git switch codex/localization-health-trajectories` then `git pull --ff-only`. Run `git rev-parse --short HEAD`. Write down the result. Run **the simulation on the demonstration layout first**, before replacing any files.
3. Launch **WPILib VS Code 2026**. Click **File → Open Folder**, select **VisionTestingAndCalibration** under the repository and click **Select Folder**. Confirm that `build.gradle` and `gradlew.bat` are visible. Open **Terminal → New Terminal**. In PowerShell run these lines separately.
```
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat compileJava test jacocoTestCoverageVerification
```
4. Require **BUILD SUCCESSFUL**. Save any error and stop on a failure. Never use **Deploy** to launch simulation. Keep the robot powered off and disconnected during desktop work.
5. Gather the calibration workbook pages 19-24 and copies of sheets 32-34. Assign a driver, recorder, observer and mentor. Keep **one run ID** for the commit, route, log, video and reference measurements. Use one copy of sheet 33 for every attempt, including aborts.

**Scope.** This branch keeps No Auto. No normal joystick driving, old H routes or SysId are available on hardware. The raised steering check still uses Test. Trajectory checks exclusively use Teleoperated. Do not use Practice.

## 2. Rehearse in desktop simulation

1. Use the original 8 × 4 m demo file and synthetic cameras. Plug an Xbox controller into the laptop. In VS Code press **Ctrl+Shift+P**, type **WPILib: Simulate Robot Code**, select it, select the simulation GUI and confirm. Wait for the simulated robot to start. Do not run the real Driver Station against hardware.
2. In the [simulation window](https://docs.wpilib.org/en/stable/docs/software/wpilib-tools/robot-simulation/simulation-gui.html) find **System Joysticks**. Drag the Xbox into **Joysticks** slot **0**. Turn on **Map gamepad**. Check buttons 5 and 6 change separately when LB and RB are pressed. Release both. In **Robot State** select **Disabled**. Keep autonomous and Test off. If using a simulated Driver Station, select Teleoperated while disabled.
3. Launch `C:\Users\Public\wpilib\2026\tools\SmartDashboard.exe`. Under **File → Preferences**, double-click **Team Number**, type `localhost` and click outside the box. See [SmartDashboard connection instructions](https://docs.wpilib.org/en/stable/docs/software/dashboards/smartdashboard/smartdashboard-intro.html). Confirm **Robot Profile = TRIAL SIM**. A different profile means stop. Use **View → Editable** to arrange the Trial and Localization widgets, then uncheck Editable.
4. Open **AdvantageScope → File → Connect to Simulator**. Expand **AdvantageKit → RealOutputs**. Open **Trial** and **LocalizationHealth**. If there is no data, check the terminal for startup errors. Confirm the field is the demo and `FRC999_LEGACY_SIM` is unset.
5. Open **Trial Route**, choose **FORWARD**. Leave **SIM Hide Tags** false. Click **Trial - Reference (Disabled Only)** once. Simulation sets the synthetic start to X 2.5 m, Y 2 m, heading 0°. Real hardware never performs this reset. Wait for **Localization Health = HEALTHY / OK** and **Trial Preflight = OK**.
6. Click **Trial - Arm (Disabled Only)** once. Require **ARMED**. With both bumpers released, select **Teleoperated** in the simulator within 30 seconds. Require **READY**. Hold LB and RB together until **COMPLETE** or **ABORTED**, then release and select **Disabled**.
7. Reference again before each run. First release one bumper mid-run. Then repeat with **SIM Hide Tags** true during motion to suppress observations. Expect **ABORTED**, never automatic resumption. Restore false, disable and repeat with **FOLLOW_FORWARD**. Stop the simulation with the VS Code stop control or Ctrl+C in the running terminal.

## 3. Carry over the measured robot configuration

**Mentor checkpoint.** Keep test changes on a local team branch. All edits here are made while disabled. Isolate power before any hands-on inspection or repositioning. Follow the [FIRST safety manual](https://www.firstinspires.org/hubfs/web/program/all/safety-manual.pdf) and the workbook's safety procedure.

1. From the clean trial branch, open **Terminal → New Terminal** and run `git switch -c codex/site-trials` once. Use a unique name for a second session. Keep the tested calibration revision available for rollback. Do not switch branches with unpreserved work.
2. With the terminal in **VisionTestingAndCalibration**, compare your calibration commit with this branch. Replace CALIBRATION_COMMIT in the following command with the actual saved commit ID.
```
git diff HEAD CALIBRATION_COMMIT -- src/main/java/frc/robot/Constants.java
```
3. In **Explorer → src → main → java → frc → robot → Constants.java**, carry over the four approved `REAL_MOUNTS` rows and reviewed module offsets. Compare geometry, wheel radius and PathPlanner settings to the approved configuration. Ask the mentor to reconcile any other differences. Never copy simulator transforms or overwrite the trial code with an older project.
4. In **File Explorer**, copy the approved exported JSON to `src\main\deploy\apriltags\practice-field.json`. Open the file in VS Code. Confirm field dimensions, poses and IDs with the survey. Confirm both Pis use that same file, nickname mapping, resolution and calibrated lenses. Refresh the layout if an element moved.
5. Press **Ctrl+Shift+F** and search for `REAL_COURSE`. Open **trial → TrialSettings.java**. Leave **REAL_COURSE = null** during stationary measurements. Press **Ctrl+S**, open **Source Control** and inspect each change. Build as on page 1.
6. Follow page 6 for a disabled deployment. With limits empty, **UNCONFIGURED** is expected when sensor checks pass. Use pages 7 and 8 to collect stationary and sensor evidence. The **Reference** button starts a new wheel comparison at the current fused pose. On hardware it cannot repair an incorrect starting pose.
7. Before entering a motion course, the mentor must verify the disabled readings against independent tape or tracker references, review the field exclusion survey and record the acceptable errors. A team without validated clearance or limits stays in simulation and stationary monitoring.

## 4. Select monitoring limits from evidence

**Edit only the real declarations.** In VS Code press **Ctrl+P**, type `TrialSettings.java` and open the file under **frc/robot/trial**. Replace only `null` after `REAL_LIMITS =` with the following expression. Substitute actual positive numbers for every uppercase placeholder. Keep the existing semicolon.
```
new LocalizationHealth.Limits(AGE_S, GAP_M, RESIDUAL_M,
                              YAW_DEG, SHADOW_M)
```
1. **AGE_S.** At representative viewpoints measure the longest normal arrival gap per stream and the age of the freshest accepted MultiTag capture. Include warm-up, CPU load and turns. Pick a limit that permits normal operation while staying inside the tested blackout budget. This setting also bounds silent camera streams. The vision filter still rejects arriving observations older than 0.25 s.
2. **GAP_M.** Limit estimated translation since the last newly received MultiTag update. It integrates measured chassis speed between arrivals. Include camera latency separately when planning the safety margin. A turn can have little translation. Keep the age and heading checks enabled.
3. **RESIDUAL_M** limits the distance between each accepted camera pose and the estimator prediction at capture time. Graph signed residuals at multiple ranges. Correct bias and timestamp errors first. Choose a bound from validated repeated runs that excludes unacceptable jumps.
4. **YAW_DEG** bounds the absolute wrapped MultiTag yaw residual and the wheel-versus-fused heading difference. Single-tag yaw cannot qualify a run. **SHADOW_M** bounds wheel-versus-fused translation since Reference. Compare with an independent reference before assigning these bounds.
5. Subtract baseline error, survey uncertainty and stopping reserve from the task tolerance. Divide the remaining margin by a conservative measured drift rate. Repeat for yaw. Use the tighter time budget. If ordinary delays exceed that budget, change the setup. Do not enlarge limits simply to turn a status green.
6. Save, build and redeploy disabled with the course still null. Reference at rest. At several surveyed points require agreement with independent measurements, three consecutive qualifying MultiTag updates and healthy streams. Test each Pi loss with power isolated for wiring changes. Restore both. Repeat after warm-up.

## 5. Survey and approve the course

**No obstacle sensing.** The robot knows only the entered rectangles and field boundary. Keep the whole test area clear. A mentor must stop the trial if anyone enters or an element moves.

1. Using the field creator's fixed origin and axes, mark the robot center O and heading at the surveyed start. Measure **every obstacle's footprint** including supports, overhangs and protrusions. Project corners to the floor. For an angled element, enclose the whole projection in one or more field-axis rectangles. Record smallest X, smallest Y, largest X and largest Y in meters. A tag center alone cannot describe a structure.
2. Measure the maximum distance from O to any robot part through all headings. Add the worst stopping distance including detection delay, slip, localization error, survey uncertainty and a mentor-approved reserve. Enter this total as **CLEARANCE**. **CORRIDOR** is the maximum allowed center deviation from a planned line or point. Plan for both margins together. If braking data are missing, keep the course locked.
3. In `TrialSettings.java` replace the null value of **REAL_COURSE** with the expression below. Replace every placeholder with signed decimal numbers from the plan. Add one **new TrialCourse.Box** per rectangle, separated by commas. At least one valid rectangle is required on this field. Leave the terminating semicolon in place.
```
new TrialCourse(
    new Pose2d(X, Y, Rotation2d.fromDegrees(HEADING)),
    STEP, TURN, SPEED, ACCEL, YAW_RATE, YAW_ACCEL,
    CLEARANCE, CORRIDOR, START_M, START_DEG,
    List.of(new TrialCourse.Box(MIN_X, MIN_Y, MAX_X, MAX_Y)))
```
4. STEP is distance in meters along each selected axis. TURN is a positive angle under 180°. Use the actual start heading in degrees. Enter positive speed and acceleration in m/s and m/s², and yaw rate and acceleration in degrees/s and degrees/s². Software ceilings are 1, 1, 90 and 180 respectively. These ceilings do not establish a safe speed.
5. Set allowed start errors START_M at most CORRIDOR and START_DEG in degrees. STEP and TURN must exceed twice their respective start tolerances. Select a meaningful displacement beyond the 4 cm and 1.5° finish tolerances. Each precision leg has four seconds. Shorten an infeasible trial.
6. Plot every segment and inflated box. Touching a boundary fails. Walk the route with power isolated. Have another student verify signs and units. Record the route and limits, including clearance calculations. Reapprove after any change.

## 6. Deploy and check the starting mark

1. After reviewing the field, run the command below in the **VisionTestingAndCalibration** terminal. Copy the 64-character result inside the quotes of `REVIEWED_FIELD_SHA256` in `TrialSettings.java`. This verifies the robot file against your approved copy. It cannot check either Pi or the room.
```
(Get-FileHash .\src\main\deploy\apriltags\practice-field.json).Hash
```
2. Save all files. In **Source Control** inspect every change with the mentor. Build and run tests as on page 1. For stationary-only testing keep the course null. Log the exact revision and any local changes. Keep a known-good backup.
3. Power isolated, place the robot on its wheels at the surveyed start. Remeasure F, B and O as on workbook page 16. Confirm the full route, stopping area and turning envelope are clear. Remove tools and all laser equipment. Assign a mentor to the power cutoff and a driver ready to disable. Clear people before applying power.
4. Close simulation. Connect to the robot network. In **FRC Driver Station → Setup** confirm team **999** and **SmartDashboard**. In SmartDashboard click **File → Preferences**, double-click **Team Number**, replace localhost with **999** and click outside the box. Confirm the Xbox shows on **USB Devices → 0** and both bumper indicators work separately. Release both.
5. Select **Operation → Disable → Teleoperated**. Leave disabled. In VS Code press **Ctrl+Shift+P → WPILib: Deploy Robot Code**. Verify the target, wait for deploy success and green Communications and Robot Code. Require **Robot Profile = 2026 GUARDED TRIALS**, the correct **Survey Field**, and cameras 0-3 **CONFIGURED**. Confirm no FMS connection.
6. Verify fresh frames from both Pis in AdvantageScope. Compare **Drive → Pose** and individual MultiTag positions to the independent start, including heading. If wrong, stop and revisit calibration. While stationary and disabled click **Trial - Reference (Disabled Only)** once. Check **Multi Age s**, **Wheel Difference m** and **Localization Health**. Reference clears comparison history.
7. For monitoring only, remain disabled. For authorized motion select **Trial Route → FORWARD** initially. Wait for **HEALTHY / OK** and **Trial Preflight = OK**. Confirm the selected route with the observer. Do not enable on a failed preflight.

## 7. Run one supervised trial

**Emergency procedure.** Release either bumper and click **Disable** immediately on danger, unexpected movement, noise or lost clearance. Use Driver Station emergency stop and the team's power cutoff procedure if needed. Allow stopping distance. Do not approach until power is isolated.

1. Stay disabled in **Teleoperated**. With the route verified, the area clear and both bumpers released, click **Trial - Arm (Disabled Only)** once. Require **Trial Status = ARMED / ENABLE_TELEOP**. Do not change routes after arming. Click **Trial - Cancel** to discard the arm.
2. Within 30 seconds click **Enable**. Wait for **READY / HOLD_BOTH**. If **WAIT_RELEASE** appears, release both. No powered drive motion is expected yet. If it occurs, disable immediately. The 30-second window includes the wait for the new hold.
3. Only on the mentor's signal, hold **LB + RB** together. Watch for **RUNNING**. Keep both pressed only while safe. Both bumpers are the motion permission. The joystick sticks do not steer. On the first short run deliberately release one bumper early to verify **ABORTED / RELEASED**. Disable immediately.
4. Release both and click **Disable** at any finish or abort. Record the exact reason. Re-pressing cannot restart a run. The whole run is limited to 20 s, each precision phase and forward follower phase to 4 s. A missed 80 ms output refresh stops requests on the Phoenix control thread while it is running. This is not a physical stopping guarantee.
5. Save the log before isolating power for measurement. Measure the actual final O and heading. Record physical miss and uncertainty on worksheet 33. **COMPLETE** means all controller stops qualified. Only independent evidence can establish actual placement.
6. With power isolated, return to the original surveyed mark, check every obstacle, repeat page 6 start checks and take a fresh Reference for each motion. If no configuration changed, skip rebuild and deployment. Never use an old arm or an automatic pose reset.

**In order of difficulty.** Run FORWARD and REVERSE, LEFT and RIGHT, CCW and CW, OUT_BACK, SQUARE_LEFT and SQUARE_RIGHT, then DIAGONAL_TURN. All offsets follow the original chassis axes. Squares travel forward, sideways, backward and home with constant heading. Diagonal moves one step forward and left while turning CCW. Each waypoint stops. FOLLOW_FORWARD tests the PathPlanner controller on a straight trapezoid and transfers to precision inside 40% remaining.

## 8. Read the health and motion logs

1. Open **AdvantageScope → File → Connect to Robot → NetworkTables**. For simulation use **Connect to Simulator**. Expand **AdvantageKit → RealOutputs** live or **RealOutputs** in a saved file. Click **+ → Line Graph**. Drag **LocalizationHealth → State**, **Reason** and **Trial → Phase**, **Reason** to Discrete Fields. Drag **MultiAgeSeconds** and **TravelSinceMultiArrivalM** to Left Axis.
2. Expand **LocalizationHealth → Camera0**. Graph **StreamAgeSeconds**, **AgeSeconds**, **TagCount**, **ResidualX**, **ResidualY** and **ResidualYawDeg** on appropriate separate axes. Repeat for slots 1-3. Stream age measures arrival of any frame. AgeSeconds measures time since the last accepted capture. Minus one means unavailable. Residual is camera minus estimated pose at capture before that update. Missing history produces NaN.
3. Click **+ → 2D Field**. Drag **Drive → Pose**, **LocalizationHealth → WheelGyroPose**, **Trial → Reference** and **Trial → Target** into Poses with different colors. Reference is the moving setpoint. Target is the leg endpoint. If the field graphic differs from the room, use **+ → Table** and numeric X/Y/heading. These poses share sensors. None gives independent truth.
4. Click **+ → Line Graph**. Compare **Trial → AppliedRobot** with **Drive → Speeds** in robot coordinates. AppliedRobot is the limited request. Plot **DriveToPose → FinishQualified**, **TimedOut** and **SettleSeconds**. Scrub each leg while **Trial → Stage** is FOLLOW or PRECISION. Ignore retained targets during IDLE.
5. Click **Disable**, then SmartDashboard **Close Current Log And Start New (Disabled Only)**. Wait for **Logging → RotationPending** false, **RotationCount** up one and **LastRotationError** empty. In **File → Download Logs...** choose the just-closed file, click download and select your run folder. Open via **File → Open Log(s)...**. Verify the final event. Do not purge.
6. Repeat each safe condition at least three times. Align external tracking to robot time. Compare estimate minus reference measurement, target minus estimate and target minus actual as on workbook pages 19 and 33. Compare FORWARD with FOLLOW_FORWARD before editing gains. Keep one parameter change per test and restore baseline for comparison. Validate on an unused course.

See [AdvantageScope logging](https://docs.advantagescope.org/overview/log-files/) and [WPILib pose estimation](https://docs.wpilib.org/en/stable/docs/software/advanced-controls/state-space/state-space-pose-estimators.html).

## 9. Stop reasons and recovery

**HEALTHY** means the checks currently agree within the configured limits. It cannot certify every instant of motion. A shared tag-layout error, bad survey, slipping wheels, blind spots or an unmodeled obstacle can defeat the comparison. Stop on independent evidence of trouble, even if the display is green.

1. **UNCONFIGURED / SET_LIMITS**, **COURSE_LOCKED** or **CHECK_LAYOUT_HASH**. Return to pages 3-6. Check measured values, all four transforms, actual JSON file bytes and approval. A stationary-only build intentionally cannot run. Never use a dummy obstacle or simulator constants to bypass the lock.
2. **SELECT_ROUTE**, **BLOCKED_PATH**, **KEEP_OUT** or **OFF_COURSE**. Verify the start, robot axes, step, heading, bounds and all rectangles. The plan expands each box by clearance plus corridor. Runtime checks both the wheel and fused centers against the corridor and checks the line between them against obstacles with clearance. Choose a different start or shorter route after review.
3. **CAMERA_OFFLINE**. Inspect each slot's **OnlineAndMounted** and **StreamAgeSeconds**. Check both Pi URLs, cameras, serials, power, USB and NetworkTables. A camera facing away can still deliver empty frames. **MULTITAG_GAP** requires checking age, travel since arrival, clocks, tag visibility and rejections. Single-tag observations alone cannot keep a run active.
4. **RESIDUAL_OR_HISTORY_N** or **ODOMETRY_DISAGREEMENT**. Check timestamps, range, field origin, tag and camera calibration, wheel scale and slipping. **SENSOR_OR_CLOCK** requires reviewing **LocalizationHealth → SensorFault**, **LastSensorFault**, gyro, odometry and Phoenix Tuner X device faults. Isolate power before mechanical checks. Never re-reference to hide drift.
5. **RECOVERING** requires three fresh MultiTag updates on distinct qualifying cycles. **CHECK_SURVEYED_START** requires the fresh MultiTag, wheel and fused estimates to agree with the measured start. **REFERENCE_REQUIRED** means take a new stationary baseline. **DS_XBOX_OR_FMS** means inspect the DS link, Xbox type, port, buttons and FMS state.
6. **OUTPUT_WATCHDOG**, timeout or abnormal movement. Disable. Inspect loop overruns, CAN faults, saturation and log timing before a repeat. **CANCEL_OR_MODE_EXIT**, **RELEASED** or **ROUTE_CHANGED** ends the attempt. Review the cause with a mentor, verify the start again and rearm only after correction. Never extend a timeout to mask a fault.

**Rollback.** Preserve the logs and site changes, then use the saved tested calibration revision and its matching deploy files. Rebuild and redeploy disabled. Require **2026 CALIBRATION ONLY** before following the original calibration procedures again.
