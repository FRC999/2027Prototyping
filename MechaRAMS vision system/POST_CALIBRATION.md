# Team 999 | Post-calibration trials

**Measured chassis branch.** [Driver practice](DRIVER_PRACTICE.md) starts by default.
For the trial simulator set `$env:FRC999_TRIAL_SIM = '1'` in the launching
terminal and start `.\gradlew.bat simulateJava` there. Confirm **TRIAL SIM**.
Hardware ignores the environment setting. A separate reviewed trial build is
required for the real trial sections. The default manual build has no vision.

## 1. Keep the calibration build and test build separate

**For the 2026 Worlds robot.** Complete the calibration workbook on `codex/2026-worlds-four-camera` first. Keep its tested commit, four approved camera transforms, offsets, field JSON, both Pi exports and logs. This branch has no measured site or camera data at publication. It cannot start real trajectories as shipped.

1. Ask the mentor for the calibration commit and repository location. Close VS Code. Open File Explorer, open `S:\MechaRAMS\2027Prototyping` or the team checkout, right-click empty space and click **Open in Terminal**. Type `git status -sb`. If edits are listed, stop and have the mentor preserve them first.
2. In PowerShell run `git fetch origin`. Run `git switch codex/2026-worlds-measured-chassis` then `git pull --ff-only`. Run `git rev-parse --short HEAD`. Write down the result. Run **the simulation on the demonstration layout first**, before replacing any files.
3. Launch **WPILib VS Code 2026**. Click **File → Open Folder**, select **VisionTestingAndCalibration** under the repository and click **Select Folder**. Confirm that `build.gradle` and `gradlew.bat` are visible. Open **Terminal → New Terminal**. In PowerShell run these lines separately.
```
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat compileJava test jacocoTestCoverageVerification
```
4. Require **BUILD SUCCESSFUL**. Save any error and stop on a failure. Never use **Deploy** to launch simulation. Keep the robot powered off and disconnected during desktop work.
5. Gather the calibration workbook pages 19-24 and copies of sheets 32-34. Assign a driver, recorder, observer and mentor. Keep **one run ID** for the commit, route, log, video and reference measurements. Use one copy of sheet 33 for every attempt, including aborts.

**Scope.** This branch keeps No Auto. No normal joystick driving, old H routes or SysId are available on hardware. The raised steering check still uses Test. Trajectory checks exclusively use Teleoperated. Do not use Practice.

## 2. Rehearse in desktop simulation

1. Use the original 8 × 4 m demo file and synthetic cameras. Keep the adjacent demo practice-areas.json. Try the blocked-path exercise on page 11 before site setup. Plug an Xbox controller into the laptop. In VS Code press **Ctrl+Shift+P**, type **WPILib: Simulate Robot Code**, select it, select the simulation GUI and confirm. Wait for the simulated robot to start. Do not run the real Driver Station against hardware.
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
5. Press **Ctrl+Shift+F** and search for `REAL_MOTION`. Open **trial → TrialSettings.java**. Leave **REAL_MOTION = null** during stationary measurements. Press **Ctrl+S**, open **Source Control** and inspect each change. Build as on page 1.
6. For stationary work follow page 7, steps 2-6 only. With limits empty, **UNCONFIGURED** is expected when sensor checks pass. Use page 9 to collect stationary and sensor evidence. The **Reference** button starts a new wheel comparison at the current fused pose. On hardware it cannot repair an incorrect starting pose.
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
6. Save, build and redeploy disabled with REAL_MOTION still null. Reference at rest. At several surveyed points require agreement with independent measurements, three consecutive qualifying MultiTag updates and healthy streams. Test each Pi loss with power isolated for wiring changes. Restore both. Repeat after warm-up.

## 5. Map the restricted areas

**Power isolated for measurements.** Tape the layout's origin and field axes on the floor. The same X and Y apply to tags, obstacles and robot positions. The robot cannot see an unmarked obstruction or know that a structure moved.

1. Walk the perimeter of every structure with a partner. Drop a plumb line from the outermost edges of feet, supports, tilted faces and overhangs. Include anything the robot can strike. For an angled or irregular shape, enclose the entire projection with one rectangle or a set of overlapping rectangles.
2. Measure perpendicular from X = 0 to each drop for X and from Y = 0 for Y. Convert millimeters to meters by dividing by 1000. Record the smallest X and Y and largest X and Y for each box on page 13. Give each box a unique name. Include any intentional extra no-go space. Leave the robot's own safety margin for page 6.
3. In File Explorer open **2027Prototyping → MechaRAMS vision system → tools**. Double-click **field-creator.html** or right-click **Open with → Microsoft Edge**. Use the trial branch copy. For a new field use workbook pages 8-9 first. Keep that tab open after downloading the tag file.
4. For an existing layout click **Open practice-field.json**. Navigate to **VisionTestingAndCalibration → src → main → deploy → apriltags**. Select the approved **practice-field.json → Open → OK**. Confirm **locked layout**, dimensions and tag IDs. Opening a field clears old areas and preserves the original layout bytes. To revise an existing map, click **Open practice-areas.json** and select its matching file.
5. Under **Define restricted areas**, click **+ Add restricted area**. Type its name, then press Tab between **Min X m**, **Min Y m**, **Max X m** and **Max Y m**. Both minima must be below their maxima. Use **Remove** for a wrong row. Repeat for every footprint. Correct validation messages and check the final count.
6. In the plan, +X points right and +Y up. Match every red A-number to its row. Keep green arrows pointing away from printed faces. Have a second student check all four corners. Go to **page 12** to survey the start, preview routes and download the plan. An older v1 map imports only the boxes. Fill all seven inputs to export v2. The robot rejects v1.

**File destinations.** Both Pis and the robot use the same practice-field.json. Only the robot receives practice-areas.json. Changing a tag or the layout requires a fresh pair and both Pi imports. A start, route geometry or areas-only change leaves the camera file untouched.

## 6. Review clearances and configure motion

1. Press **Ctrl+J** in the browser. Click the folder icon beside the latest areas download. In File Explorer turn on **View → Show → File name extensions**. Back up the previous pair. Copy the new file into **VisionTestingAndCalibration → src → main → deploy → apriltags** beside the matching field. Remove any browser-added (1) suffix. Confirm the name is exactly **practice-areas.json**.
2. Measure the largest radius from O to any robot part at any heading. Add worst stopping distance including detection delay, slip, localization error, survey uncertainty and mentor reserve. This total is **CLEARANCE**. **CORRIDOR** is the allowed center deviation from each leg or turning point. Missing braking data means stay locked.
3. Complete page 12 first. Recheck both numbers against the Java settings below. Each must match exactly. Do not add either to the measured rectangles. A changed plan requires a new download and approval.
4. In VS Code press **Ctrl+P**, open **TrialSettings.java** and replace `null` after **REAL_MOTION =** with the expression below. Substitute the actual numbers and keep the terminating semicolon. Start, step, turn and obstacles come from the plan. Speeds, tolerances and enforced margins stay in Java.
```
new Motion(SPEED, ACCEL, YAW_RATE, YAW_ACCEL,
    CLEARANCE, CORRIDOR, START_M, START_DEG)
```
5. Measure the start center and heading as on workbook page 16. STEP is meters along each selected axis. TURN is a positive angle under 180°. Use positive speed and acceleration in m/s and m/s², and yaw rate and acceleration in degrees/s and degrees/s². Software ceilings are 1, 1, 90 and 180 respectively. They cannot establish a safe speed.
6. Set START_M at most CORRIDOR and START_DEG in degrees. STEP and TURN must exceed twice their respective start tolerances. Choose displacements beyond the 4 cm and 1.5° finish tolerances. Each precision leg has four seconds. Shorten an infeasible trial.
7. Walk the entire planned route with power isolated. Check signs, measurements, margins and every obstacle with the mentor. Record the approved plan. After any change, repeat review, redeploy and verify the new revision before enabling.

## 7. Deploy and check the starting mark

1. After mentor review, run this command in the **VisionTestingAndCalibration** terminal. Match all 64 characters to the creator’s checksum, ignoring letter case. Copy the result between the quotes of `REVIEWED_AREAS_SHA256` in `TrialSettings.java`. The plan pins the exact camera layout and includes the start, step, turn, margins and boxes. This one approval covers both files. Check both Pis separately.
```
(Get-FileHash .\src\main\deploy\apriltags\practice-areas.json).Hash
```
2. Save all files. In **Source Control** inspect every change with the mentor. Build and run tests as on page 1. For stationary-only testing keep REAL_MOTION null. Log the exact revision and any local changes. Keep a known-good backup.
3. Power isolated, place the robot on its wheels at the surveyed start. Remeasure F, B and O as on workbook page 16. Confirm the full route, stopping area and turning envelope are clear. Remove tools and all laser equipment. Assign a mentor to the power cutoff and a driver ready to disable. Clear people before applying power.
4. Close simulation. Connect to the robot network. In **FRC Driver Station → Setup** confirm team **999** and **SmartDashboard**. In SmartDashboard click **File → Preferences**, double-click **Team Number**, replace localhost with **999** and click outside the box. Confirm the Xbox shows on **USB Devices → 0** and both bumper indicators work separately. Release both.
5. Select **Operation → Disable → Teleoperated**. Leave disabled. In VS Code press **Ctrl+Shift+P → WPILib: Deploy Robot Code**. Verify the target, wait for deploy success and green Communications and Robot Code. Require **Robot Profile = 2026 GUARDED TRIALS**, the correct **Survey Field**, and cameras 0-3 **CONFIGURED**. Confirm no FMS connection.
6. Verify fresh frames from both Pis in AdvantageScope. Compare **Drive → Pose** and individual MultiTag positions to the independent start, including heading. If wrong, stop and revisit calibration. While stationary and disabled click **Trial - Reference (Disabled Only)** once. Check **Multi Age s**, **Wheel Difference m** and **Localization Health**. Reference clears comparison history.
7. For monitoring only, remain disabled. Before motion require **Trial Areas = LOADED** with the correct count and first 12 checksum characters. Match **Trial Plan** X, Y, heading, step and turn to page 13. If anything differs, stop. Under **Trial Route** select only the reviewed clear route. Wait for **HEALTHY / OK** and **Trial Preflight = OK**. Confirm the selected route with the observer. Do not enable on a failed preflight.

## 8. Run one supervised trial

**Emergency procedure.** Release either bumper and click **Disable** immediately on danger, unexpected movement, noise or lost clearance. Use Driver Station emergency stop and the team's power cutoff procedure if needed. Allow stopping distance. Do not approach until power is isolated.

1. Stay disabled in **Teleoperated**. With the route verified, the area clear and both bumpers released, click **Trial - Arm (Disabled Only)** once. Require **Trial Status = ARMED / ENABLE_TELEOP**. Do not change routes after arming. Click **Trial - Cancel** to discard the arm.
2. Within 30 seconds click **Enable**. Wait for **READY / HOLD_BOTH**. If **WAIT_RELEASE** appears, release both. No powered drive motion is expected yet. If it occurs, disable immediately. The 30-second window includes the wait for the new hold.
3. Only on the mentor's signal, hold **LB + RB** together. Watch for **RUNNING**. Keep both pressed only while safe. Both bumpers are the motion permission. The joystick sticks do not steer. On the first short run deliberately release one bumper early to verify **ABORTED / RELEASED**. Disable immediately.
4. Release both and click **Disable** at any finish or abort. Record the exact reason. Re-pressing cannot restart a run. The whole run is limited to 20 s, each precision phase and forward follower phase to 4 s. A missed 80 ms output refresh stops requests on the Phoenix control thread while it is running. This is not a physical stopping guarantee.
5. Save the log before isolating power for measurement. Measure the actual final O and heading. Record physical miss and uncertainty on worksheet 33. **COMPLETE** means all controller stops qualified. Only independent evidence can establish actual placement.
6. With power isolated, return to the original surveyed mark, check every obstacle, repeat page 7 start checks and take a fresh Reference for each motion. If no configuration changed, skip rebuild and deployment. Never use an old arm or an automatic pose reset.

**In order of difficulty.** Run FORWARD and REVERSE, LEFT and RIGHT, CCW and CW, OUT_BACK, SQUARE_LEFT and SQUARE_RIGHT, then DIAGONAL_TURN. All offsets follow the original chassis axes. Squares travel forward, sideways, backward and home with constant heading. Diagonal moves one step forward and left while turning CCW. Each waypoint stops. FOLLOW_FORWARD tests the PathPlanner controller on a straight trapezoid and transfers to precision inside 40% remaining.

## 9. Read the health and motion logs

1. Open **AdvantageScope → File → Connect to Robot → NetworkTables**. For simulation use **Connect to Simulator**. Expand **AdvantageKit → RealOutputs** live or **RealOutputs** in a saved file. Click **+ → Line Graph**. Drag **LocalizationHealth → State**, **Reason** and **Trial → Phase**, **Reason** to Discrete Fields. Drag **MultiAgeSeconds** and **TravelSinceMultiArrivalM** to Left Axis.
2. Expand **LocalizationHealth → Camera0**. Graph **StreamAgeSeconds**, **AgeSeconds**, **TagCount**, **ResidualX**, **ResidualY** and **ResidualYawDeg** on appropriate separate axes. Repeat for slots 1-3. Stream age measures arrival of any frame. AgeSeconds measures time since the last accepted capture. Minus one means unavailable. Residual is camera minus estimated pose at capture before that update. Missing history produces NaN.
3. Click **+ → 2D Field**. Drag **Drive → Pose**, **LocalizationHealth → WheelGyroPose**, **Trial → Reference** and **Trial → Target** into Poses with different colors. Reference is the moving setpoint. Target is the leg endpoint. If the field graphic differs from the room, use **+ → Table** and numeric X/Y/heading. These poses share sensors. None gives independent truth.
4. Click **+ → Line Graph**. Compare **Trial → AppliedRobot** with **Drive → Speeds** in robot coordinates. AppliedRobot is the limited request. Plot **DriveToPose → FinishQualified**, **TimedOut** and **SettleSeconds**. Scrub each leg while **Trial → Stage** is FOLLOW or PRECISION. Ignore retained targets during IDLE.
5. Click **Disable**, then SmartDashboard **Close Current Log And Start New (Disabled Only)**. Wait for **Logging → RotationPending** false, **RotationCount** up one and **LastRotationError** empty. In **File → Download Logs...** choose the just-closed file, click download and select your run folder. Open via **File → Open Log(s)...**. Verify the final event. Do not purge.
6. Repeat each safe condition at least three times. Align external tracking to robot time. Compare estimate minus reference measurement, target minus estimate and target minus actual as on workbook pages 19 and 33. Compare FORWARD with FOLLOW_FORWARD before editing gains. Keep one parameter change per test and restore baseline for comparison. Validate on an unused course.

See [AdvantageScope logging](https://docs.advantagescope.org/overview/log-files/) and [WPILib pose estimation](https://docs.wpilib.org/en/stable/docs/software/advanced-controls/state-space/state-space-pose-estimators.html).

## 10. Stop reasons and recovery

**HEALTHY** means the checks currently agree within the configured limits. It cannot certify every instant of motion. A shared tag-layout error, bad survey, slipping wheels, blind spots or an unmodeled obstacle can defeat the comparison. Stop on independent evidence of trouble, even if the display is green.

1. **SET_LIMITS** or **COURSE_LOCKED**. Review pages 3-7. **READ_AREA_FILES** means check filenames and JSON. **FIELD_MISMATCH** requires reopening the exact field and exporting areas again. **INVALID_AREAS**, **INVALID_AREA_N** or **INVALID_PLAN** means check v2 files, rows and inputs. **MARGIN_MISMATCH** means compare both margins with Java. **REVIEW_AREAS** means verify the pair and the mentor approval. Redeploy and restart. No file is reloaded while moving.
2. **SELECT_ROUTE**, **BLOCKED_PATH**, **KEEP_OUT** or **OFF_COURSE**. Read **Trial Blocker** for the planned leg and obstacle. Check start, axes, step, angles and bounds. The plan expands each box by clearance plus corridor. Runtime checks both the wheel and fused centers against the corridor and checks the line between them against obstacles with clearance. Choose a different start or shorter route after review.
3. **CAMERA_OFFLINE**. Inspect each slot's **OnlineAndMounted** and **StreamAgeSeconds**. Check both Pi URLs, cameras, serials, power, USB and NetworkTables. A camera facing away can still deliver empty frames. **MULTITAG_GAP** requires checking age, travel since arrival, clocks, tag visibility and rejections. Single-tag observations alone cannot keep a run active.
4. **RESIDUAL_OR_HISTORY_N** or **ODOMETRY_DISAGREEMENT**. Check timestamps, range, field origin, tag and camera calibration, wheel scale and slipping. **SENSOR_OR_CLOCK** requires reviewing **LocalizationHealth → SensorFault**, **LastSensorFault**, gyro, odometry and Phoenix Tuner X device faults. Isolate power before mechanical checks. Never re-reference to hide drift.
5. **RECOVERING** requires three fresh MultiTag updates on distinct qualifying cycles. **CHECK_SURVEYED_START** requires the fresh MultiTag, wheel and fused estimates to agree with the measured start. **REFERENCE_REQUIRED** means take a new stationary baseline. **DS_XBOX_OR_FMS** means inspect the DS link, Xbox type, port, buttons and FMS state.
6. **OUTPUT_WATCHDOG**, timeout or abnormal movement. Disable. Inspect loop overruns, CAN faults, saturation and log timing before a repeat. **MODE_OR_DISABLE**, **CANCEL_OR_MODE_EXIT**, **RELEASED** or **ROUTE_CHANGED** ends the attempt. Review the cause with a mentor, verify the start again and rearm only after correction. Never extend a timeout to mask a fault.

**Rollback.** Preserve the logs and site changes, then use the saved tested calibration revision and its matching deploy files. Rebuild and redeploy disabled. Require **2026 CALIBRATION ONLY** before following the original calibration procedures again.

## 11. Prove the route is blocked in simulation

**Desktop exercise only.** Use a clean copy of the trial branch with its two demo files. Disconnect the real robot. Keep demonstration data separate from the team's measured field and approved files. Perform this exercise before transferring site measurements.

1. Close any running simulation. In File Explorer open **VisionTestingAndCalibration → src → main → deploy → apriltags**. Copy both practice JSON files into a new backup folder outside the project. Leave the originals in place.
2. Open the creator on page 5. Click **Open practice-field.json** and choose the demo layout in the deploy folder. Confirm the replacement. Click **Open practice-areas.json** and open the adjacent demo map. Confirm the single **Demo tag board** row. The board stays in the file.
3. Click **+ Add restricted area**. Enter **Crossbar** as the area name. For this desktop exercise only, enter **3.95**, **1.90**, **4.10**, **2.10** in Min X, Min Y, Max X, Max Y order. Click **Use simulation values → OK**. Confirm X 2.5, Y 2, heading 0°, step 0.6, turn 15°, clearance 0.65 and corridor 0.25. Click **Zoom to routes**. Expect **5 clear / 6 blocked**. Click **FORWARD** and check **Leg 1 / Crossbar**. Set heading to 90°. RIGHT now hits Crossbar. Restore 0° before saving.
4. Click **Download practice-areas.json** and replace only the demo areas file in the deploy folder with that download. Check exact names. Start simulation as on page 2. Require **Trial Areas = LOADED / 2** followed by the first 12 checksum characters. The simulator checks the file pair but does not require a hardware approval.
5. Still disabled, select **Trial Route → FORWARD**. Require **Trial Preflight = BLOCKED_PATH** and **Trial Blocker = Leg 1 / Crossbar**. The demonstration route ends at X = 3.10 m. The protected edge begins at 3.95 - 0.90 = 3.05 m. That overlap blocks the route even though the center never reaches the physical box.
6. In the simulator only, click **Trial - Arm (Disabled Only)** with bumpers released. Require **ABORTED / BLOCKED_PATH**. Remain disabled. Select **REVERSE**, take a stationary **Reference** and wait for fresh frames. This route should pass preflight with the same two rectangles. No motion is required.
7. Stop simulation. Restore both backed-up files. Restart and confirm **LOADED / 1** for the demo. Stop again. Never deploy these example values. If the obstacle or label differs from these results, check the branch, field pair, browser filename, restart and dashboard connection before proceeding.

## 12. Survey the start and preview every route

**Complete between pages 5 and 6.** Keep power isolated. Use the same +X and +Y baselines as the tags. The robot takes its planned start and geometry from this export. It still checks its actual location separately.

1. Mark the desired rotation center **O** on the floor. Measure perpendicularly from the X = 0 line to O for **Start X m**, then from Y = 0 to O for **Start Y m**. Record both in meters on page 13. Mark a second point **F** directly ahead on the intended robot centerline. Measure its X and Y the same way.
2. Compute **Heading °** in degrees with atan2(Fy − Oy, Fx − Ox). In Excel put Ox, Oy, Fx and Fy in A2 through D2. In E2 type `=DEGREES(ATAN2(C2-A2,D2-B2))` and press Enter. [Excel takes X first](https://support.microsoft.com/en-us/excel/functions/atan2-function). Ensure O and F differ. Check the arrow against the floor. +X is 0°, +Y is +90°, −Y is −90° and −X is ±180°.
3. In **Set the trial start**, click **Start X m**. Enter X and press Tab through **Start Y m**, **Heading °**, **Step m** and **Turn °**. Step is the distance on each selected robot axis. The diagonal travels about 1.414 steps. Enter a positive turn below 180°. Use simulation values only in the desktop exercise.
4. Using page 6 step 2, enter **Clearance m** and **Corridor m** separately. Confirm the displayed sum. Under **Inspect trajectories**, click **All routes**, check the blue arrow, then click **Zoom to routes**. Compare the 11 rows. Red dashes mark blocked legs. A single blocked leg rejects that entire route. Orange includes both margins.
5. Click a route name. Follow numbered endpoints, arrowheads and the coordinates below the map. The first conflict names the leg and area or field boundary. Touching counts. Inspect both squares and the return on OUT_BACK. FORWARD and FOLLOW_FORWARD overlap. CCW and CW rotate in place. Their arcs indicate direction only.
6. Click **Full field** if zoomed. Check the full room and every A-number. Choose a clear route or change the physical start or step and repeat. Keep every real restriction and safety allowance. A clear drawing cannot verify braking, sensor health, controller accuracy or unmeasured hazards.
7. Click **Download practice-areas.json** under **Save the field files**. Record the displayed SHA-256 before editing. Reopen the matching field first and then the new plan. Confirm the seven inputs, names, route and expected result. Continue on page 6. Select the route separately on SmartDashboard.
