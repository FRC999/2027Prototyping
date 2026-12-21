# Team 999 | Driver practice and straight checks

Use **Teleoperated** on Driver Station. Choose one **Drive Mode** on
SmartDashboard while disabled. [Driver Station Practice](https://docs.wpilib.org/en/stable/docs/software/driverstation/driver-station.html)
runs a timed match sequence. **Test** offers separate [steering and motor checks on stands](START_HERE_2026.md#5-drive-motor-check-on-blocks). Keep the robot disconnected for simulation.

## REPOSITION and stationary camera capture

The December 21 build starts in **DRIVER PRACTICE**, locked. The floor
card belongs to the previous build. The front-left [rotor fault](wheel-checks/2026-12-21/DIAGNOSTICS.md)
cleared but its cause remains unresolved. Inspect with power disconnected
and confirm steering and stop on stable stands before driving on the floor.

1. With one driver in control, select Teleoperated while disabled, then
   **SmartDashboard > Drive Mode > REPOSITION**. Center Xbox 0 and release A.
   Look for **Drive Selected = REPOSITION 2.00 m/s**, **DISABLED / READY**
   and **Drive Preflight = OK**. This checks fresh steering signals,
   encoders, gyro, drive, DS and controller before enable.
2. Keep everyone clear. Enable Teleop and expect **RUNNING / STICKS**.
   No arm or bumpers. All three REPOSITION axes treat the center 5% as zero.
   Left stick drives forward and sideways relative to
   the robot, right X turns. Cubic axes cap translation and each module
   at 2.00 m/s and yaw at 45 degrees/s. Half forward requests about
   0.25 m/s. Wheel magnitudes rise by up to 2 m/s each second. The ramp
   never delays neutral. Center to
   neutralize. Check a short half-stick command and stop, then disable.
   Disconnect all laptop tethers before moving on the floor and verify radio.
3. Cancel, disable, mode change, invalid sensors, disconnect or stale DS
   packets end drive. The output watchdog expires within 80 ms. Investigate
   any abort before starting again with a fresh disabled selection and enable.
4. For a measurement, stop and tap **A** in REPOSITION. Output goes neutral.
   **Capture Status** changes from SETTLING to COLLECTING after 0.4 s with
   centered sticks, each wheel under 0.03 m/s and gyro under 1 degree/s.
   Settle timeout is 3 s. Movement or stick deflection during the 4 s window
   aborts it. Keep everyone clear. Wait for RECORDED or NO MULTITAG, release
   A and recenter before moving again. Disable before anyone approaches.
5. Record the **Capture Number** within this log, **Capture Counts**, camera
   names, bare frame corner (FL, FR, BL, BR), field X/Y in meters, aligned
   rail and forward heading. Take at least two different poses and reserve
   another to verify the fit. The corner conversion assumes the 0.6985 m
   square frame and pivot rectangle share a center. Verify that assumption.
   Robot +X is forward and +Y left. Subtract the rotated corner vector
   from the measured point. Compute the transform from this independent
   robot pose to each raw field camera pose.

Use the [eight-tag layout](field-surveys/2026-12-21/practice-field.json)
on each Pi. Keep the clone offline until identities differ. Confirm names,
lens calibration at operating resolution and MultiTag on the original Pi.
The JAR packages this survey separately from the old demo trial layout.
Each published feed drains its unread results during capture. Only the
newest valid MultiTag solve per loop with a fresh, increasing timestamp
inside the window and age at most 250 ms can enter the log (100 per camera).
Check StaticSurvey in WPILOG, including input tags, status and final samples.
RECORDED means at least one sample across all cameras. Verify individual counts,
layout, spread and held-out accuracy before using any mount. No pose fusion,
camera configuration, offset changes or mount writes occur during capture.

### Steering protection during REPOSITION

Ignore module demands below 0.001 m/s. Choose the shorter steering turn
and cap each target at 6 degrees from the measured angle. Hold all drive
speed requests at zero until every moving wheel is within 20 degrees.
Measured wheel speed above 2.30 m/s or rotation above 65 degrees/s aborts.
The motor's 40 A stator limit stays active. Only during a running reposition
may a connected steering controller with fresh isolated bit 512 and a
confirmed stator-limit signal continue for less than 250 ms. Check
Practice/SteerLimitId. Sustained limiting, another fault bit, loss of data
or failure to pass preflight still blocks motion. Check the mechanism
with power isolated if the same module repeatedly limits or fails to turn.

## Historical wireless straight-line checks and desktop simulation

Use the [offline PDF](Team999-Floor-Check.pdf) or [HTML](Team999-Floor-Check.html).
DRIVER PRACTICE remains the locked default. The original stick-controlled
STRAIGHT CHECK is simulation only. The five FLOOR choices use the Xbox 0
bumpers with sticks centered throughout. No autonomous start, steering
correction, reverse, camera input or automatic next run.

| Mode | Peak m/s | Ramp each way | Nominal full profile | Condition |
| --- | ---: | ---: | ---: | --- |
| FLOOR 1 | 0.25 | 0.4 s | 0.4 m | Release after about 1 s to verify stopping early |
| FLOOR 2 | 0.50 | 0.4 s | 0.8 m | First run RELEASED after at least 0.35 s and 4 cm per wheel |
| FLOOR 3 | 0.75 | 0.4 s | 1.2 m | Second run for at least 1 s with travel and release or completion |
| FLOOR 4 | 2.00 | 0.8 s | 2.4 m | Third completed with at least 0.8 m per wheel. Confirm 7 m clear |
| FLOOR 5 | 4.00 | 0.9 s | 4.4 m | Fourth qualifies below. Confirm 10 m clear |

These are commanded speeds and ideal distances. Neither is a measured stop.
Recheck remaining clear lane from the front bumper and physical results
before each run. Confirmation is a mentor action, valid 30 s including
the run. Power cycles reset the sequence. A sprint consumes its qualification.
Never reposition under power to recover clearance. Skip any uncertain run.

The 2 m/s qualification requires a complete profile, measured forward speed
at least 1.75 m/s, absolute yaw change at most 2 degrees, lateral speed
at most 0.06 m/s, each module between 2 and 2.5 m, spread at most 0.10 m.
Within the post-stop window check healthy data, absolute yaw at most
2 degrees, coast within 0.15 m on each encoder and wheel speeds below
0.03 m/s at the first sample at or after 0.30 s, no later than 0.60 s.
Separately observe the physical stop and require lateral miss within 10 cm
and adequate runout. Encoder travel cannot rule out slip.

Output stops on release, disable, mode change, stale DS data, stick motion,
link or sensor fault. The output deadline is the earliest of the two-second
end, 80 ms from the tick or 80 ms from the last observed HAL packet event.
Avoid issuing a final command in the last 20 ms. Normal finish reports
COMPLETE / VERIFY_PHYSICAL_STOP. Release reports ABORTED / RELEASED.
These limits end the request, not physical motion. Also abort for more than
5 degrees wheel or yaw error (3 at 4 m/s), 30 deg/s yaw rate, 0.12 m/s
strafe, reverse wheel speed below -0.08 m/s, speed above peak + 0.20,
or encoder travel outside -0.025 m through nominal + 0.10 m.

Compare Practice/Status, RequestedRobot, YawChangeDeg, Floor/PacketAgeMs,
TargetMps, TravelM and CoastM with measured Drive/Speeds and ModuleStates.
Use the observer notes to assess true drift. Preserve roboRIO and DS logs.

## Desktop stick profiles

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

Both original stick-controlled options remain locked on hardware in [PracticeStation](../VisionTestingAndCalibration/src/main/java/frc/robot/trial/PracticeStation.java).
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
and [camera survey](CAMERA_SURVEY_2026.md). REPOSITION reads camera data only for the stationary survey.
