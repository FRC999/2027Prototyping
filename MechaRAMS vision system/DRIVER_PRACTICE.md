# Team 999 | Driver practice and straight checks

Use **Teleoperated** on Driver Station. Choose one **Drive Mode** on
SmartDashboard while disabled. [Driver Station Practice](https://docs.wpilib.org/en/stable/docs/software/driverstation/driver-station.html)
runs a timed match sequence. **Test** offers separate [steering and motor checks on stands](START_HERE_2026.md#5-drive-motor-check-on-blocks). Straight Check commands drive motors and belongs on a
cleared floor after separate review. Keep the robot disconnected for simulation.

| Drive Mode | Xbox port 0 | Full stick request | Duration |
|---|---|---|---|
| **DRIVER PRACTICE** (default) | Left stick forward/back and strafe, right X turn | 5.85 m/s translation, 270°/s turn | While both bumpers and all guards remain valid |
| **STRAIGHT CHECK** | Forward/back only. Ignores strafe and turn while running | 0.45 m/s in simulation. Real speed unset | Up to 20 seconds |

Both choices are robot-relative and use cubic response. Driver practice has
no slow modifier. The [team controller](https://github.com/FRC999/2026Competition/blob/a19f756f180eb846b9c6e708308f5f58a817ac58/2026Competition/src/main/java/frc/robot/Controller.java)
supports cubing. The Worlds configuration disabled it. This branch enables it
on all three axes. The independent raw deadbands in
[DriverControls.XBOX](../VisionTestingAndCalibration/src/main/java/frc/robot/trial/DriverControls.java)
are 5% forward, 3% strafe and 3% turn. For magnitude a above deadband d,
the output magnitude is (a³ − d³) / (1 − d³). Half forward requests about
0.73 m/s. Diagonal translation is normalized and combined wheel requests are
scaled together. Actual speeds depend on the drivetrain, battery and floor.
No automatic heading correction masks drift.

## Desktop walkthrough

1. Start the desktop simulation with both simulation overrides unset. Confirm
   **Robot Profile** says **DRIVE SIM**. Use an Xbox controller on port 0.
2. While disabled in Teleoperated, choose **Drive Mode**. Verify **Drive Selected**,
   **Drive Permission** and **Drive Preflight**. Center both sticks and release
   LB and RB. A previous dashboard selection may persist.
3. In simulation with preflight **OK**, press **Drive - Arm (Disabled Only)**.
   Require **Drive Status** to show **ARMED**. Within 30 seconds enable simulated
   Teleop, release both bumpers, wait for **READY**, then hold both. Move the
   sticks only after **RUNNING**.
4. Release either bumper or use **Drive - Cancel**. Verify **ABORTED** and
   disable the simulator. Holding the buttons again cannot restart the run.
   Disable and rearm for every new attempt. Changing modes cancels an
   armed or running attempt. Invalid input, FMS, controller loss, sensor
   faults or an expired 80 ms output watchdog also prevent continued drive.
5. In AdvantageScope review Practice/Sticks, RequestedRobot, Status and
   YawChangeDeg alongside Drive/Speeds, ModuleStates, ModuleTargets and
   MaxAbsSteeringErrorDegrees. Review LocalizationHealth/LastSensorFault
   after a sensor stop. Wheel odometry alone cannot prove a straight physical path.

## Hardware status and later work

On December 20 the team deployed `63a8056` and completed four disabled
captures on blocks. Review [the measured angles and timing](wheel-checks/2026-12-20/README.md)
before proceeding. See the [later hardware results](wheel-checks/2026-12-21/DIAGNOSTICS.md) before any powered check.

Both real drive options are locked in [PracticeStation](../VisionTestingAndCalibration/src/main/java/frc/robot/trial/PracticeStation.java).
**LOCKED** is expected. Selection cannot grant approval. REAL_PRACTICE_APPROVED
is false, REAL_CHECK_SPEED_MPS is zero and REAL_TRIAL_PROFILE is false.
Each requires its own review. The software ceiling of 1 m/s for Straight
Check establishes neither a safe speed nor a stopping distance.

Preserve the competition program and device settings. Inventory firmware,
finish the [wheel checks](START_HERE_2026.md) and confirm module direction.
Record an independent starting line, actual stop, lateral miss, yaw change
and stopping distance under mentor supervision before assessing practice
readiness. Do not derive clearance from the bare frame.

After the drive checks, preserve both Pi card images and settings, verify
distinct identities and camera assignments, review all four intrinsic calibrations
at operating resolution with the available ChArUco board, and remeasure all four
mount positions and angles at running weight. See [Pi setup](FIELD_AND_PHOTONVISION_2026.md)
and [camera survey](CAMERA_SURVEY_2026.md). The manual build starts no vision pipeline.
