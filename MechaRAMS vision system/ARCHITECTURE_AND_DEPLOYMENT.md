# Architecture and Deployment

## Default on the measured chassis branch

**[Timing diagnostics](wheel-checks/2026-12-21/DIAGNOSTICS.md)** (`5dc03bc`)

The CANivore worker samples bus status independently about ten times per
second. Two receiver wrappers summarize 50 tables at a time. Only the main
thread publishes diagnostics. No new SmartDashboard controls or writes to
device configuration.

**[Disabled capture update](wheel-checks/2026-12-20/TIMING.md)** - Deployed December 21, disabled checks only.
WheelConfigReader serializes read-only CANcoder configuration requests on
one daemon thread. The scheduler checks disable and the five-second deadline,
polls results and owns validation and review. A pending abandoned read blocks
new requests until it finishes. The deployed December 20 JAR predates this fix.

[REPOSITION](DRIVER_PRACTICE.md#reposition-and-stationary-camera-capture) is the
only real joystick drive option. DRIVER PRACTICE defaults to locked. Choose
REPOSITION while disabled, center Xbox 0 and enable Teleop after preflight.
No arm or bumpers. All REPOSITION axes use a 5% deadband. The first request
is prepared and discarded at startup. Cubic robot-relative controls cap speed at 2.00 m/s and
turn at 45 degrees/s. Wheel requests ramp up at 2 m/s per second. Steering
steps stay within 6 degrees of measured angle. Only confirmed isolated
steering stator limiting can persist briefly (under 250 ms) during a run. A neutralizes output, waits for stillness, then logs
four seconds of [eight-tag](field-surveys/2026-12-21/practice-field.json)
MultiTag observations without fusion. Release A and recenter to resume.
A fault ends the run. FLOOR profiles are simulation only.
On stands, Test offers separate steering and [Drive Motor Check](START_HERE_2026.md#5-drive-motor-check-on-blocks) arms. The trial instructions below are for
the separate vision profile.

## Post-calibration branch for the 2026 Worlds chassis

The [field creator](tools/field-creator.html) previews all 11 trials. Open the exact
`practice-field.json` then `practice-areas.json` from the robot's deploy/apriltags folder.
The v2 plan holds the start X/Y, heading, step, turn, two margins and named boxes.
Only the field goes to both Pis. Older v1 maps must be completed and re-exported.
**Trial Plan** shows the loaded geometry. **Trial Areas** shows the count and revision.
**Trial Blocker** names the first blocked leg and area or boundary. Selecting a preview
does not arm or select a robot route. See [student pages 5-7 and 11-13](POST_CALIBRATION.md).

At startup `RestrictedAreas.load` binds the plan to the exact layout bytes. Real runs
require the SHA-256 of the whole plan in `TrialSettings.REVIEWED_AREAS_SHA256`.
`REAL_MOTION` supplies the enforced margins, rates, accelerations and start tolerances.
Both margin values must match the plan exactly. `REAL_LIMITS` controls health.
A missing motion profile keeps the runner locked. No dashboard setting overrides
the file. Reference resets only the parallel odometry on hardware.

Use [student instructions](POST_CALIBRATION.md) or the [printable guide](POST_CALIBRATION.pdf)
for the vision trial profile. The shipped hardware profile is locked.
The calibration-only branch remains available separately. Earlier fixed courses below are historical.

Each accepted observation is compared to Phoenix history at its converted capture time before
submission. Wheel/gyro odometry is a parallel check referenced to the current fused pose.
All four configured streams, recent MultiTag, valid sensors, consistent residuals and bounded
wheel disagreement are required. Three distinct qualifying update cycles restore health.
Degradation aborts the trial. Recovery never restarts it. See `LocalizationHealth/*`.
TrialCourse checks every straight segment, turn and return against inflated keep-outs and
field edges. Runtime verifies fused and wheel positions. FOLLOW_FORWARD uses PathPlanner
feedback over a trapezoidal line until 40% remains, then the profiled precision stop.
All other routes use profiled precision legs directly. Every stop must qualify within four
seconds. The output lease lasts at most 80 ms. A trial has 20 seconds from the hold.

## Separate calibration branch

Start with [wheel zero and guarded Test](START_HERE_2026.md), then
[custom field and two Pis](FIELD_AND_PHOTONVISION_2026.md) and
[four camera surveys](CAMERA_SURVEY_2026.md). See [review and evidence](REVIEW_2026.md).
Use `codex/2026-worlds-four-camera`. All subsequent work uses this chassis.
The earlier robot, its measurements, controller experiments and deployment instructions
below are historical. The real build offers No Auto and calibration tools only.

A disabled wheel capture verifies CAN configuration and 20 fresh samples.
A successful review permits one Test arm while disabled. Require a fresh two-bumper
hold after enabling Test. Wheel Zero keeps drive neutral. On the measured chassis
branch, Drive Motor Check uses a separate arm, requires stopped wheels
within 3 degrees of forward, and requests +0.65 V. Both hold zero
azimuth for up to two seconds. Release, timeout, fault or leaving Test ends the check. The regular
scheduler and route bindings are inactive in enabled Test.

Four camera slots read the same deployed `practice-field.json`. Empty mounts
supply only raw MultiTag survey data. A configured, connected camera must supply
a distinct newer observation aged 0–250 ms before normal pose gates, reset and
auto suppression, covariance and CTRE time conversion. MultiTag uses distinct
known layout IDs and the solved lens-to-tag distances. The old per-camera weights
are reset to unity. Enabled heading remains gyro-owned. Select jitter participants
with `Jitter Include 0` through `3`. Completion waits for the selected set or
times out at 15 seconds. The old pair comparison applies only to slots 0 and 1.

---


## Optional BLine branch - October 12

Stable BLine-Lib v0.9.2 is a pinned vendordep; JSON Simple is an explicit runtime
dependency. `BLineRouteFactory` builds polylines from the same H1-H4 anchors while
keeping spline tangent angles separate from requested chassis yaw. `FollowPath`
runs on the roboRIO and sends robot-relative ApplyRobotSpeeds requests in the same
OpenLoopVoltage mode as current PathPlanner (Phoenix 26.3.0 default), with
path-force arrays explicitly zeroed. Precision still uses closed-loop Velocity.
PhotonVision/Pi responsibilities,
localization and the PathPlanner baseline do not change.

`GuardedBLineTravelCommand` retains drivetrain requirements and delegates one
follower lifecycle. Invalid state, 8 s travel timeout or native completion without
safe handoff aborts; only a final-segment/line/direction-qualified HANDOFF starts
the existing precision command. Its qualified result, not just command end, sets
BLine/Test/Completed. Last-leg motion gates, timeout and angle hold stay intact.
One trusted start reset only, no BLine auto-reset callback, flip or mechanism events.
BLine1-H4 options are experimental; H5 reversal is not ported. Build/deploy normally
from the robot project; no separate Orange Pi BLine program is needed. Code was
compiled/tested locally but not deployed or GUI/physically qualified.
See [test and deployment sequence](BLINE_VALIDATION_TEST_PLAN.md).

## Relative localization notebook (October 3, diagnostic only)

`RelativeLocalizationCheck`, registered after `Vision`, reads existing IO MultiTag
candidates; it never drains PhotonVision again. Disabled-only reference/point
captures require fresh unique finite frames and low measured motion, with a 15 s
timeout. Selected cameras each collect 100 samples; 3D quaternion means/sample
sets are saved. Undoing the configured mount recovers field-to-camera candidates.
Normal fusion-gate rejections are counted but retained for diagnosis, not submitted
to fusion. Pose resets invalidate the relative reference. Three rear-frame corner
offsets compute center pose under the documented small-turn/rectangular-frame
assumptions. Dashboard updates are event-driven; active progress is 10 Hz.
Existing fusion, seed, trajectories and stop policies are unchanged. See
[operator procedure](RELATIVE_LOCALIZATION_TEST_CARD.md).

## Default-command ownership must preserve a completed precision stop

The scheduler can run the default drive command after autonomous releases the
drivetrain. DriveManuallyCommand now calls stop() outside enabled teleop, and also
when all teleop axes are deadbanded to zero. This retains precisionAngleHold;
nonzero teleop input/new driving commands still clear it normally. Previously a
zero FieldCentric request cleared the hold and restored old steering targets.
6e71/b2ab/b228 show large target jumps and renewed wheel motion after completion.
This corrects the earlier attribution of 6e71 solely to insufficient finish gating:
the later command transition is a separate disturbance. The strict gate stays intact.

Drive/CommandOwner, Drive/PrecisionAngleHoldActive and Drive/ManualDriveAllowed
are recorded in ordinary subsystem periodic with no extra CAN polling. The mode
boolean means enabled teleop, not exclusive ownership. For post-command analysis
use continuously logged Drive gyro/wheels; DriveToPose outputs stop updating at end.
No tuning or route changes. See
[historical evidence and validation plan](H4_HISTORY_AND_CALIBRATION_STATUS_2026-09-28.md).

## Finish-motion gate after measured-angle hold

This is a handoff-state-selected completion policy in DriveToPosePrecisionCommand,
not a route-name special case. It applies to any route or direct command using this
controller, independent of PathPlanner path shape. It does not govern PathPlanner-only
travel or H5's intermediate stop/reversal.

H4 6e71 ended at -19.77° but then drifted to -13.8° while enabled; actual
module speeds and gyro rate were nonzero despite zero drive targets. Keep
hold-entry permissive enough to begin braking (chassis <=.12m/s, yaw <=8°/s),
and select the stricter finish only if handoff heading error exceeds2.5° or
Pigeon yaw rate exceeds8°/s. When selected, successful finish also requires
max absolute measured module speed <=.05m/s and Pigeon yaw rate <=1.5°/s for
uninterrupted50ms alongside existing tight pose/speed checks. Otherwise retain
the former successful finish check. Reuse the same confirmation timer, with new
primed logs/configured limits. If motion recurs, existing escape/requalification
logic remains active until success or the4s safety timeout. No higher-rate
status signals, controller gains, path or camera changes. Pure test added, not run;
manual robot validation is required.

## Precision stop preserves measured module angles

55e2/0d1f show steering toward old targets during zero drive holds with renewed gyro rotation.
PrecisionModuleAngleHoldRequest now snapshots measured ModuleStates angles once per hold,
applies zero Velocity drive and Position steer requests through the supported CTRE ModuleRequest
API. Custom odometry callback uses preallocated requests without refresh/logging/allocation.
Hold recovery resumes normal RobotCentric Velocity control and discards that snapshot.
Finish and escape gates are unchanged; stop/end preserves an existing angle hold so route cleanup
does not restore old steering targets. Teleop, normal precision correction, PathPlanner and generic
request commands discard the snapshot on motion. Track RIO1 loop
time because this request uses Java callbacks. Snapshot regression added, not run; no build/deploy.
Drive/MaxAbsSteeringErrorDegrees is wrapped target-minus-measured error. At hold entry the
periodic drivetrain telemetry can precede command output; examine subsequent samples too.

## Continuous finish qualification, distinct from zero-hold age

The zero-hold latch retains its existing wider escape/200 ms requalification policies.
A separate wall-time confirmation now requires tight current pose AND speed qualification
and no pending speed escape continuously for PRECISION_SETTLE_SECONDS (0.05 s).
Any failure or inactive hold resets this finish window without itself releasing zero hold.
Thus one good sample cannot complete a historical hold after qualification gaps.
SettleSeconds still reports hold age; FinishQualificationSeconds reports the uninterrupted
successful-check window. Primed at startup and reset at command initialize. Existing success
gates, timeout, gains, constraints and route-specific tolerances are unchanged.

## Route-specific translation finish tolerance

DriveToPose accepts an optional positive finite translation tolerance no greater than the wider
escape limit. Existing constructors retain 0.04 m. H5 OUT_AND_RETURN alone selects 0.02 m.
That radius governs pose qualification, 200 ms pose-requalification recovery, and controller
position tolerance. Feedforward fade, gains, speed/heading limits and 0.06 m immediate escape
are unchanged. ConfiguredTranslationToleranceMeters is primed before motion and logged at
initialization. This estimated tolerance is not a physical accuracy guarantee.

## September 27 bounded pose requalification

During zero hold, continuous loss of tight pose tolerance for 0.20 s now releases the hold.
This closes the e707 gap where heading was outside successful-finish tolerance but inside
the wider immediate escape limit. Wall-time confirmation resets on tight pose recovery or
inactive hold; initialize clears it. Wider pose escape remains immediate and speed escape
still requires 80 ms. Successful completion still requires current tight pose/speed checks.
No gain, covariance, path, or speed change. New telemetry is primed before motion.

## September 27 precision stop-hold policy

DriveToPose confirms a continuous speed-escape violation for 80 ms before releasing its zero-velocity
hold. This is a provisional control setting supported by the 20..70 ms excursions in `83fd`, `5a1b`,
and `76a2`; those logs also contain sustained motion, so pose escape still releases immediately
and sustained speed escape still returns to correction. Confirmation uses FPGA wall time and
resets on a clear speed sample or an inactive hold. Pending confirmation keeps zero commanded
and blocks successful completion. `isFinished()` requires the hold duration, current tight
pose/speed qualification, and no pending confirmation, or the existing safety timeout.
Timeout reporting uses that full finish qualification rather than timer age alone.
Telemetry is primed at startup and includes pending/confirmed speed escape, its elapsed time,
the configured confirmation duration, and `FinishQualified`. Unit cases cover short and sustained
excursions, clear-sample reset, inactive-hold reset, and completion gating; no build/test/deploy
was run by Codex per mentor instruction.

Authoritative "how it all works" document for the `VisionTestingAndCalibration` prototype, both at a
high level and in detail. Current as of the 2026-06-30 Claude best-in-breed rebuild.

Companion docs: `CODEX_CODE_REVIEW_AND_GAP_ANALYSIS.md` (why the code is shaped this way),
`DESIGN_DECISIONS_AND_REJECTED_IDEAS.md` (what we chose not to do), `CALIBRATION_AND_TEST_PROCESS.md`
(how to calibrate/test), `ADVANTAGESCOPE_SETUP.md` (visualization), `ROBOT_CONTROLS.md` (bindings).

---

# Part 1 — High Level

## 1.1 What the system is

A testbed for **high-precision localization, precision driving, and chassis aiming** on Team 999's 2026 Worlds
swerve chassis, built so the entire pipeline can be validated **in simulation before hardware**. It
deliberately adopts the measurement discipline of top published teams (6328, 3467, 1768, 6995) without
their custom compute hardware.

It answers:

- Can global-shutter USB cameras on Orange Pi(s) give trustworthy AprilTag pose corrections?
- Can the chassis reach a target pose repeatably (drive precisely)?
- Can the chassis stay aimed at a field point while still or moving?
- Are the logs good enough to debug all of the above by replay?

## 1.2 The three layers (the key mental model)

Everything is organized as three layers with a strict division of labor. This is the single most
important idea in the architecture — it is how we get most of 6328's benefit without their Mac mini.

```
  PERCEPTION  (Orange Pi, PhotonVision)   -> turns camera images into tag detections + pose solves
       |  NetworkTables (timestamped results)
       v
  FUSION      (roboRIO, Java)             -> validates, weights, time-orders, and fuses into one pose
       |  one estimated pose
       v
  CONTROL     (roboRIO, Java)             -> teleop, precision driving, aiming, autonomous use the pose
```

- **Perception is offboard** because image processing is expensive — that is the part worth moving to a
  coprocessor.
- **Fusion and control stay on the roboRIO** because they are cheap, must be deterministic, and are
  safety-relevant. We do **not** move them to the Orange Pi (no Mac-mini-style offboard brain).

## 1.3 Where each piece runs

```mermaid
flowchart LR
  subgraph PiA["Orange Pi A (PhotonVision)"]
    CL["front-left cam"] --> PV["PhotonVision pipelines"]
    CR["front-right cam"] --> PV
  end
  PV -->|"NetworkTables results"| IOREAL["VisionIOPhotonVision"]
  subgraph RIO["roboRIO  (Java robot program, AdvantageKit)"]
    IOREAL --> VIS["Vision subsystem<br/>validate -> weight -> time-order"]
    VIS -->|"VisionConsumer<br/>fpgaToCurrentTime()"| EST["CTRE SwerveDrivetrain<br/>pose estimator"]
    ODO["250 Hz odometry thread<br/>Pigeon2 + drive/steer encoders"] --> EST
    EST --> POSE(["fused robot pose"])
    POSE --> CMD["Commands:<br/>DriveManually · DriveToPose<br/>AimAtGoal · DriveAndAim · PathPlanner"]
    CMD --> EST
    POSE --> LOG["AdvantageKit (WPILOG + NT4)"]
    VIS --> LOG
  end
  LOG --> SCOPE["AdvantageScope (laptop)"]
```

In **simulation** the only change is the perception layer: `VisionIOPhotonVisionSim` replaces the real
camera IO and is fed the true simulated pose, so PhotonVision renders synthetic frames through the same
NetworkTables path. Everything downstream (fusion, control, logging) runs identically.

## 1.4 Hardware baseline

- Two Orange Pis host four PhotonVision cameras. Measure each processing mode and mount.
- **roboRIO + CANivore:** runs the Java program, the 250 Hz odometry thread, fusion, and control.
- **Important:** the 250 Hz figure is the roboRIO/CANivore odometry sampling rate (gyro + encoders over
  CAN FD). It is **not** a camera or Orange Pi rate — cameras run ~30–50 fps and are fused by timestamp
  against the dense odometry history.

---

# Part 2 — Detailed Design

## 2.1 Robot code map

| File | Role |
| --- | --- |
| `Constants.java` | All tunables: swerve hardware (2026 Worlds CAN IDs/offsets), `VisionConstants` (layout, camera names/transforms, gates, covariance, sim-camera model), `AutoConstants` (precision gains/profile/timeout), `AimConstants` (goal, gains, shoot-on-move model) |
| `Robot.java` | `LoggedRobot` lifecycle; starts AdvantageKit (WPILOG + NT4); schedules autonomous |
| `RobotContainer.java` | Builds subsystems, selects real/sim vision IO, wires the `VisionConsumer` (with the timestamp fix), controller bindings, dashboard, auto chooser |
| `subsystems/DriveSubsystem.java` | CTRE Phoenix 6 `SwerveDrivetrain`; 250 Hz odometry; PathPlanner `AutoBuilder`; SysId; 5 ms sim thread; logs the fused pose |
| `subsystems/vision/VisionIO.java` | `@AutoLog` inputs + `PoseObservation`/`TargetObservation` records (the replayable boundary) |
| `subsystems/vision/VisionIOPhotonVision.java` | Real camera: drains all frames, solves multi-tag + single-tag robot poses |
| `subsystems/vision/VisionIOPhotonVisionSim.java` | `VisionSystemSim` + `PhotonCameraSim` (OV9782 model), fed the true sim pose |
| `subsystems/vision/Vision.java` | Validation gates, adaptive covariance, timestamped fusion via `VisionConsumer` (each sample at its own timestamp; CTRE buffer aligns), structured logging |
| `commands/DriveManuallyCommand.java` | Field-relative teleop default command |
| `commands/DriveToPosePrecisionCommand.java` | Profiled final-pose controller (FF + settle + safety timeout + logging) + coarse→precise handoff helper |
| `commands/AimAtGoalCommand.java` | Stationary "square up to the goal" with settle |
| `commands/DriveAndAimCommand.java` | Driver translates while the robot auto-faces the goal (shoot-on-move) |
| `util/AimingCalculator.java` | Pure, unit-tested aiming geometry + shoot-on-move lookahead |
| `util/TimingTracer.java` | Per-subsystem loop timing into `Timing/*` |
| `src/test/...` | Headless JUnit tests (`VisionPolicyTest`, `AimingCalculatorTest`) |

## 2.2 Vision: the IO-layer (why it is split)

The vision code follows the **AdvantageKit IO-layer pattern** (the official PhotonVision template,
6328-authored, shipped by 1768). The camera is hidden behind `VisionIO`, whose inputs are captured into
an `@AutoLog` struct each loop. The benefit is **deterministic replay**: the fusion policy in `Vision`
re-runs identically against recorded inputs, so a bug can be diagnosed from a log without the robot.

- `VisionIO.VisionIOInputs` (`@AutoLog`) holds: `connected`, `latestTargetObservation` (a tag bearing,
  kept for a future boresight loop), `poseObservations[]`, `tagIds[]`.
- `PoseObservation(timestamp, Pose3d pose, ambiguity, tagCount, averageTagDistance)` is one frame's
  field-relative robot-pose solve.
- The `@AutoLog` companion (`VisionIOInputsAutoLogged`) is generated by the AdvantageKit annotation
  processor (wired in `build.gradle`).

### Real vs simulated IO (one swap)

`RobotContainer.createVision()` picks `VisionIOPhotonVisionSim` when `RobotBase.isSimulation()`,
otherwise `VisionIOPhotonVision`. Both speak the same `VisionIO`. The sim version owns a shared
`VisionSystemSim` with the tag layout and a per-camera `PhotonCameraSim` modeled on the OV9782
(resolution, FOV, FPS, latency, pixel noise from `VisionConstants.SIM_CAMERA_*`); each loop it calls
`visionSim.update(truePose)` and then the **real** ingestion code runs unchanged.

## 2.3 Vision: the fusion pipeline (step by step)

`VisionIOPhotonVision.updateInputs()` (per camera, each loop):

1. `getAllUnreadResults()` — drains **every** queued frame (PhotonVision can buffer several between 50 Hz
   loops; dropping them throws away corrections).
2. Multi-tag: uses the coprocessor's combined PnP `field→camera`, composes with the inverse
   robot→camera transform to get the robot pose.
3. Single-tag: reconstructs the robot pose from the known tag pose in the custom layout.
4. Emits `PoseObservation`s + tag IDs into the logged inputs.

`Vision.periodic()` (the fusion policy):

1. `updateInputs` + `Logger.processInputs` for each camera (this is what makes it replayable).
2. **Early-auto guard** — ignore vision for the first `AUTO_VISION_IGNORE_SECONDS` of autonomous so a
   stray frame cannot move the known start pose (idea: 6328).
3. For each observation, run `rejectionReason(...)` — gates, in order: no tags → NaN/Inf → impossible Z
   → off-field → too far → ambiguous single tag. Rejections are logged with a `RejectionReason` **enum**
   (idea: 3467) and the pose is drawn to `Vision/Summary/RejectedPoses`.
4. Accepted observations get **adaptive covariance** from `standardDeviations(...)`:
   `xy = LINEAR_BASELINE · dist² / tagCount² · cameraFactor`, and
   `theta = (tagCount ≥ 2) ? ANGULAR_BASELINE · dist² / tagCount² · cameraFactor : +Infinity`.
   **Single-tag heading is never trusted** (theta = +∞) — the exact 2026 bug this project exists to fix
   (idea: 6328 / 125).
5. The accepted pose, its capture timestamp, and the covariance go to the `VisionConsumer`.

### The timestamp time-base (critical detail)

The `VisionConsumer` is wired in `RobotContainer` as:
`(pose, ts, stdDevs) -> drive.addVisionMeasurement(pose, Utils.fpgaToCurrentTime(ts), stdDevs)`.
PhotonVision timestamps are in the **WPILib FPGA** time base; CTRE's `SwerveDrivetrain` odometry buffer is
on the **Phoenix** time base. They must be converted with `Utils.fpgaToCurrentTime(...)` or every sample
fuses against the wrong odometry sample and latency compensation silently breaks. (This was a real bug in
the first pass.)

## 2.4 Drivetrain and the estimator

`DriveSubsystem extends SwerveDrivetrain<TalonFX, TalonFX, CANcoder>`:

- **Estimator:** CTRE's built-in pose estimator. A background thread samples the Pigeon2 + drive/steer
  encoders at **250 Hz** over CAN FD and maintains an odometry buffer; `addVisionMeasurement(pose, t,
  stdDevs)` fuses a vision sample at its (converted) timestamp against that buffer. We kept CTRE's
  estimator (rather than a custom one) for integration and simplicity — see
  `DESIGN_DECISIONS_AND_REJECTED_IDEAS.md` for when to revisit.
- **Requests:** field-centric teleop, a generic robot-centric request (aiming/stop), a dedicated CTRE
  closed-loop `Velocity` robot-centric request for final precision, `ApplyRobotSpeeds` (PathPlanner),
  and three SysId characterization requests. The dedicated precision request was added after the
  2026-08-19 logs showed measured speed remaining almost twice the requested speed at target crossing
  under CTRE's default `OpenLoopVoltage` mode.
- **PathPlanner:** `AutoBuilder.configure(...)` wires pose/reset/speeds/output once, with CTRE force
  feedforwards passed through.
- [Measured pivot spacing](CHASSIS_2026.md) is 0.565 m along X and 0.567 m along Y
  for both CTRE and PathPlanner. The inherited 0.049724814952 m effective wheel
  radius remains unverified. No old camera calibration is active.
- **Simulation:** a 5 ms `Notifier` runs `updateSimState(...)`.
- **Logging:** `periodic()` logs `Drive/Pose`, `Drive/Speeds`, and module states/targets (this was the
  missing fused-pose logging).

## 2.5 Precision driving

`DriveToPosePrecisionCommand` finishes a precise move that a time-based path should not:

- **Profiled** `ProfiledPIDController` on field x, y, and θ, each with a trapezoid profile that
  decelerates to zero velocity exactly at the goal, plus the profile's velocity as feedforward (idea:
  1768 `driveToPose`; 6328 FF-fade). Output is converted to robot-relative speeds.
- **Settle gate:** success requires pose and measured chassis motion to qualify, then holds a zero
  velocity request for `PRECISION_SETTLE_SECONDS` (idea: 1768 `cmdWithAccuracy`). Pose and motion use
  wider escape hysteresis during that hold: 0.06 m / 2.5 degrees and 0.18 m/s / 12 deg/s. This avoids
  chatter from ordinary noise while preventing renewed physical motion from finishing the command.
  `0b06` demonstrated why both envelopes are necessary: yaw rate rose to 19 deg/s after the initial
  qualification while pose remained inside the old pose-only escape band.
- **Per-command yaw precision:** `PRECISE` is the default 1.5 degree terminal gate; `RELAXED` is a
  deliberate 1.8 degree gate for segments where terminal heading is secondary. Current-position
  straight-distance tests use `RELAXED`; final tag-board and path-handoff alignment remain `PRECISE`.
  This lets multipart command groups loosen intermediate heading without changing the final segment.
- **Angular-rate source:** theta-profile seeding, rotational damping, and the angular stop gate use
  the Pigeon's mount-corrected Z-world angular velocity at an explicit 100 Hz status-signal rate.
  Module-kinematic omega is retained for comparison and as an error fallback, but it is not the normal
  precision heading-rate input. Translation vx/vy remain module-derived. The cached signal is
  refreshed non-blockingly before use; its applied frequency may report 250 Hz because Phoenix uses
  the fastest request among signals sharing a status frame with the 250 Hz odometry configuration.
  Robot validation `0caf` confirmed the choice: integrated Pigeon rate agreed with gyro-owned heading
  within 0.16 degrees, while module-kinematic omega predicted the wrong net direction by more than
  eight degrees. The 2 m command consequently improved from 2.808 s to 1.941 s.
  The later `e974` spatial-handoff run proved that the Pigeon signal was valid but the final yaw mode
  was underdamped: after translation first qualified, heading reached 3.46 degrees and 27.48 deg/s,
  releasing the settling hold. The next isolated A/B setting raises only the gyro-rate damping
  coefficient from 0.35 to 0.70; it does not change theta Kp, yaw tolerance, or the stop/escape gates.
  Validation `107d` reduced post-arrival yaw from `3.46 deg / 27.48 deg/s` to
  `0.45 deg / 3.68 deg/s` and cut DriveToPose active time from `2.219 s` to `0.803 s`; `0.70` is now
  the retained value.
- **Safety timeout:** ends (logging `TimedOut=true`) after `PRECISION_SAFETY_TIMEOUT_SECONDS` so a bad
  target cannot hang it (idea: 1768).
- **Logging:** target, measured, signed field errors, profile setpoint/velocity, pose-feedback velocity,
  unclamped and clamped requests, requested-versus-measured robot velocity, tracking error, clamping,
  settle, selected yaw-precision mode/effective tolerance, and finish/timeout. Direct scalar
  vx/vy/omega channels accompany the structured values so
  the low-level response is easy to graph in AdvantageScope (idea: 6328).
- **Handoff:** `handoffFrom(coarsePath, spatialCondition)` runs a path until a spatial condition, then
  finishes on this controller (idea: 6328 `DriveTrajectory.andThen(DriveToPose)`). Exposed as the
  "VisionTest (spatial handoff)" auto.

## 2.6 Chassis aiming (no turret/mechanism)

The whole chassis points at a configurable virtual goal (`AimConstants.GOAL_POSITION`) — useful for a
future shooting OR placing game; only the goal point changes.

- `AimingCalculator` (pure, unit-tested): heading = `atan2(goal − robot)` + aim-face offset (idea: 6995
  `aimAtFieldPose`, 1768 `ShootingUtil`). `solveMoving` iterates a velocity-led "future pose" with a
  modeled time-of-flight (idea: 6328 `LaunchCalculator` / 1768 `ShootingUtil` shoot-on-move). The lead is
  *opposite* the motion (verified in `AimingCalculatorTest`).
- `AimAtGoalCommand`: stationary square-up with a profiled heading controller + settle + safety timeout.
- `DriveAndAimCommand`: driver keeps field-relative translation; the robot auto-rotates to the aim
  heading and leads its motion (idea: 1768 `joystickDriveAtAngle`).
- Logs `Aim/TargetHeadingDegrees`, `Aim/HeadingErrorDegrees`, `Aim/LeadPose`, `Aim/GoalPose` — including
  the `poseBearing` the strategy doc wants as an independent aim check. No shooter/hood/turret/GPM.

## 2.7 Logging and replay

AdvantageKit (`LoggedRobot`) writes WPILOG (`logs/sim` in sim, `/home/lvuser/logs` on the robot) and
publishes NT4 live. Vision **inputs** are captured via `Logger.processInputs` (replayable); fusion
verdicts, the fused pose, precision errors, and aiming are recorded as outputs. The result is one set of
channels that works identically live and in replay, and that `ADVANTAGESCOPE_SETUP.md` turns into a
robot-on-field view.

`SystemStats/BatteryVoltage` is the authoritative supply-voltage channel for the current test program.
Do not poll a guessed PDH ID: explicit REV ID 1 reads produced `CAN: Message not found` and robot-loop
overruns on 2026-08-24. Restore PDH current telemetry only after the installed module ID/bus is verified
from hardware configuration.

### Static per-camera jitter calibration

`Vision` owns a disabled-only, fixed 100-sample MultiTag capture backed by the pure
`PoseJitterAccumulator`. It freezes per-camera mean robot pose, population standard deviations in X/Y
and unwrapped yaw, and peak-to-peak ranges. Camera0-minus-Camera1 signed X/Y, translation magnitude,
and yaw separate systematic extrinsic disagreement from random scatter. Captures stop automatically
when all connected cameras reach 100 samples or immediately when the robot leaves disabled mode.

Measurement validity has separate explicit controls: `CAMERA_STD_DEV_FACTORS` scales XY,
`CAMERA_ANGULAR_STD_DEV_FACTORS` adds camera-specific theta weighting, and
`CAMERA_ROTATION_TRUST_ENABLED` can make one camera's theta infinite-uncertainty without discarding its
XY. These are configuration outputs in every log. They are not adapted automatically from moving data;
changes require a stationary capture and one-variable validation.

**Retired hardware example only.** The old front-right yaw was +15.74
degrees after the measured 2026-08-24 two-camera correction; its measured XYZ and pitch are unchanged.

The 2026-08-31 two-distance validation established the first non-neutral front-camera policy.
Front-left XY and theta factors are `2.15` and `2.10` because its translation/yaw sigma ratios versus
front-right repeated at `2.38/2.35` (far) and `1.93/1.87` (close). Front-right remains the lower-noise
XY source, but its vision theta is disabled: its mean yaw shifted `0.47 degrees` across the roughly
1 m X move versus only `0.05 degrees` for front-left. This preserves front-right XY, keeps front-left
as the only MultiTag vision-heading source, and leaves gyro heading primary through estimator
covariance. Camera transforms were not changed in the same step.

After the first deployed 1 m validation (`657ac75a`), enabled fusion became explicitly XY-only for all
cameras. The fused pose accumulated `2.71 degrees` more yaw change than integrated measured chassis
omega, primarily during final deceleration, and this delayed the 1.8-degree completion gate until
1.746 s. `FUSE_VISION_ROTATION_WHILE_ENABLED=false` makes gyro heading authoritative while enabled.
Front-left remains rotation-eligible while disabled and still supplies the fresh accepted MultiTag
pose used by the operator's manual seed; front-right remains ineligible. This separates manual absolute
heading initialization from low-jitter heading propagation during motion.

The `a0331c79` follow-up exposed a separate control-loop issue: two scheduler gaps reached roughly
`0.20 s` when the next iteration handled 18 and 16 queued camera observations. A first attempt retained
every pose in a cross-loop FIFO, but `716d7881` proved that unsafe: auto ended with 119/52 pending poses,
almost every delivered observation was pre-reset, fused distance underreported physical travel by
17.65 cm, and the chassis overshot 1 m by 14.25 cm. The corrected real-camera IO drains every unread
NetworkTables result each loop, selects the newest solvable pose by PhotonVision timestamp, and fuses
only that pose. Older solvable poses in the same burst are counted as superseded. Nothing persists into
the next loop, so current localization cannot be trapped behind stale frames. Unread/superseded counts,
per-camera IO/fusion time, and total Vision periodic time are logged for validation.

Relative-forward ruler calibration autos also normalize only the captured start heading to zero while
preserving fused X/Y. This is deliberate because the physical setup is squared to the board and the
camera-seeded `+1.55 degree` start in `a0331c79` commanded a clockwise correction that appeared as
`2.36 degrees` of physical yaw. Other autonomous paths and precision targets retain their ordinary
pose/heading semantics.

The final-pose controller retains profiled X/Y/theta control, CTRE velocity requests, and full pose
feedback. Translation profile velocity feedforward is multiplied by a measured-distance fade: 1.0 at
or beyond 0.35 m, linear inside that radius, and 0.0 at the 0.04 m tolerance. This prevents an internal
profile that is behind the measured robot from continuing to push forward through the target while
leaving feedback free to brake and correct.

The profile clock is synchronized to measured scheduler wall time. WPILib's profiled controller moves
its internal trapezoid by one configured period per `calculate()` call; `7b6d` showed the robot loop
averaging 34.5 ms even though the controller period is 20 ms. The command accumulates elapsed time and
performs the corresponding number of identical X/Y/theta 20 ms profile advances, capped at five steps
per execute. This keeps profile position/velocity aligned with physical time without adding a second
roboRIO control thread. This mechanism relies on the currently configured zero I and D gains and must
be revisited before either term is enabled.

The 2026-08-24 follow-up adds state damping rather than increasing pose P gains: translation damping
ramps in as profile feedforward fades, and theta damping opposes Pigeon-measured angular velocity.
The `4844` 2 m log showed why the source matters: module-kinematic omega integrated to `+8.09 degrees`
while gyro-owned heading changed `-0.67 degrees`. Using that kinematic value could make damping oppose
the correction required by actual heading. Completion
requires pose plus low-speed tolerances; once qualified, a closed-loop zero request is latched for
0.05 s. The latch releases only if pose exits a wider 0.06 m/2.5 degree safety envelope, preventing
one noisy speed or pose sample from restarting active correction.
The controller logs raw/profile/feedback/damping/controller-request/applied-request separately, plus
pose-only and velocity-qualified entry counts, so a long finish can be assigned to braking, heading,
vision movement, or the intentional hold.

There is no user-code PDH allocation or direct PDH poll. A second WPILib `PowerDistribution` handle
throws allocation error -1029, while reads through the guessed ID 1 handle cause CAN timeouts. Neither
is permitted until the device configuration is known.

The drivetrain also publishes graph-friendly measured and target module-speed summaries. Mean and max
absolute values preserve the existing structured module states while making physical stop time directly
measurable in AdvantageScope. `Drive/WheelsStopped` uses a strict 0.02 m/s maximum measured-module
threshold and is telemetry only; precision-control completion remains governed by its independent pose,
chassis-speed, latch, and timeout logic.

The drive motor velocity slot exposes its configured `kP/kI/kD/kS/kV/kA` values in the log. A
one-variable real-robot experiment raised `kP` from 0.10 to 0.20 V/rps, but `20011a08` showed greater
overshoot, longer command time, and more velocity reversals. `kP` is restored to 0.10; the feedforward
terms remain unchanged until translation SysId characterization.

## 2.8 Controls and autonomous

Single Xbox controller (see `ROBOT_CONTROLS.md`): left stick translate, right stick rotate, slow mode,
pose reset, precision drive, stationary aim (right-stick press), drive-and-aim (right trigger), and SysId
selection/execution. The auto chooser offers `No Auto`, `Precision To Tag Board`, `PathPlanner Auto:
VisionTest`, `VisionTest then Precision (sequential)`, and `VisionTest (spatial handoff)`. The three
straight VisionTest entries are generated lazily from a fresh trusted MultiTag robot-center pose rather
than resetting to the legacy fixed x=`1.5 m` start. Only yaw is normalized to zero. A bounded start
policy (x=`1.2..2.6 m`, y=`1.5..2.5 m`, |yaw| <=`15 degrees`) converts a missing, stale, or implausible
start into a stopped command with an explicit logged reason. The runtime path proceeds to `(3.6, 2.0)`;
the spatial variant hands off after x=`3.3 m` and finishes at `(4.25, 2.0)`. This leaves the camera
lenses about `1.60 m` in X from the x=`6.0 m` tag plane, preserving a two-tag view. The fixed curved
files remain editing references but are not selectable on the current practice field. PhotonVision's
dashboard reports field-to-camera pose;
the runtime builder receives robot pose after applying the measured robot-to-camera transform.
Because the straight spatial path is intentionally interrupted, its generated `GoalEndState` carries
`1.4 m/s`; otherwise PathPlanner brakes for the unused x=`3.6 m` endpoint before handoff and the
precision controller accelerates again. Coarse-only and sequential modes retain a zero-speed end
state, and all modes retain the same `1.6 m/s` maximum constraint.
All DriveToPose output keys are primed once during `RobotContainer` construction after the logger has
started. This is a real-time safety measure: `0586` showed that first-use registration of 22 outputs
inside precision `initialize()` blocked the handoff scheduler cycle for `468 ms`, and first-use
registration of 69 execution outputs caused additional long cycles. Startup priming publishes only
zero/safe placeholder values and does not command the drivetrain.
Startup initializes the deferred auto's result channels to `StartAccepted=false` and
`AbortReason=NOT_RUN`. A continuously logged `PathPlanner/VisionTest/Preflight/*` group evaluates the
same fresh-pose/start-area rule while disabled, allowing the operator to require
`ReadyToEnable=true` before autonomous initialization.
It also offers current-pose-relative 1 m and 2 m field-+X precision motions under all four selectable
vision configurations (PnP/TrigSolve crossed with isotropic/anisotropic covariance). Their targets are
constructed lazily at autonomous start, so they neither depend on nor reset to a predefined start pose;
each preserves the captured field Y and finishes at 0-degree yaw.

The same container exposes a conservative current-start holonomic test ladder. A fresh trusted
MultiTag translation produces an entry target `1.50 m` forward, a left target `0.75 m` in +Y, and a
diagonal target another `0.75 m` forward. Generated targets must remain within the configured field
side margins and at least `1.10 m` robot-center distance from the x=`6.0 m` tag plane. One-way tests
use a single continuous PathPlanner path with a `0.30 m` rounded corner. After that geometry passed
its slow baseline, its main-route limits were raised to `1.2 m/s`, `1.2 m/s²`; the separate planned
handoff speed remains `0.80 m/s`. PathPlanner normally hands drivetrain ownership to DriveToPose at
`0.55 m` from the final target. H2 uses a route-specific `0.30 m` threshold so PathPlanner can finish
unwinding its rounded-corner X error before precision control. A generic final-approach gate also
requires the measured pose to be on the final segment, within `0.05 m` cross-track, with measured
velocity aligned within 30 degrees unless translational speed is below `0.10 m/s`. Out-and-return uses one continuous
outbound path and one continuous return path because the far-point reversal must reach zero speed. Only the final
straight of that return path has a `0.70 m/s` constraint zone and matching `0.70 m/s` planned
handoff speed; outbound travel and all one-way routes retain the `1.2 m/s` limit. Chooser routes
isolate forward, strafe, diagonal, independent -20-degree yaw, and return-to-start behavior.
`PathPlanner/HolonomicTest/*` logs the route, continuous-path count, expected unavoidable stops,
handoff state/distance, final controller phase, completion, and final pose.

At robot startup, PathPlanner's official no-output follower warmup runs while disabled and owns no
subsystem. Both straight and holonomic PathPlanner starts reject motion until
`PathPlanner/Warmup/Complete=true`, moving first-use class/JIT work away from an enabled drive on the
roboRIO 1. Disabled-only SmartDashboard commands select PnP+isotropic or TrigSolve+isotropic for
stationary localization captures; every autonomous option still sets its own vision mode explicitly.
The numbered `NEXT 1A/1B` buttons wrap the existing 100-sample jitter accumulator for a two-position
Y calibration. They label each log, record the fused and fresh trusted pose at the request, and force
the baseline PnP/isotropic mode. SmartDashboard strings publish the current H3/H4/H5 order and
relative endpoints; the moving commands remain the existing autonomous chooser entries.

For real-robot frame alignment, Xbox left-stick press (or the `Seed Pose From Vision` dashboard
command) resets the drivetrain estimator to the freshest accepted MultiTag robot pose. The seed must
be no older than 0.25 seconds; single-tag estimates are ineligible because their heading remains
untrusted. The command runs while disabled but is blocked during enabled autonomous.

---

# Part 3 — Team Ideas Adapted (where each came from)

| Source | Idea | Where it lives now |
| --- | --- | --- |
| 6328 + AdvantageKit PhotonVision template (1768) | IO-layer vision for replay; consume all frames; accepted/rejected logging | `subsystems/vision/*` |
| 6328 `Vision.java` | Single-tag heading = +∞; per-camera std-dev factor; ignore vision early in auto | `Vision.standardDeviations`, `AUTO_VISION_IGNORE_SECONDS` |
| 6328/Northstar | `dist²/tagCount` adaptive covariance; reject physically impossible poses | `Vision` covariance + gates |
| 3467 `PoseEstimator` | Structured rejection-reason enums; innovation logging (pragmatic n-σ) | `Vision.RejectionReason`, `LastInnovationMeters` |
| 1768 `VisionIOPhotonVisionSim` + 3467 sim properties | PhotonVision simulation with a realistic camera model | `VisionIOPhotonVisionSim` |
| CTRE Phoenix 6 + vision integration note | `SwerveDrivetrain` estimator; **`fpgaToCurrentTime` timestamp conversion** | `DriveSubsystem`, `RobotContainer.createVision` |
| 1768 `driveToPose` / 6328 `DriveToPose` | Profiled x/y/θ + FF fade; full logging | `DriveToPosePrecisionCommand` |
| 1768 `cmdWithAccuracy` | Settle gate + safety timeout | `DriveToPosePrecisionCommand` |
| 6328 `AutoCommands` | Coarse→precise spatial handoff | `handoffFrom`, handoff auto |
| 6995 `TurretS` / 1768 `ShootingUtil` / 6328 `LaunchCalculator` | Chassis aim to a field goal; shoot-on-move lookahead | `AimingCalculator`, aim commands |
| 2910/254/1678 lineage | Coarse trajectory + dedicated final controller | precision + handoff |
| Team 999 2026 Worlds robot code | Real CAN IDs, bus name, Pigeon ID, module offsets | `Constants.SwerveConstants` |
| 360/1868/6238/4050 AI templates | Repo AI contracts, skills, prompt templates, session-state discipline | `AGENTS.md`, `.codex/skills`, `.claude/commands`, `AI_REGENERATION_PROMPTS.md` |

What we did **not** adopt (custom estimator, skid/tilt logic, turret, Choreo-as-active, Mac-mini offboard)
and why is in `DESIGN_DECISIONS_AND_REJECTED_IDEAS.md`.

---

# Part 4 — Deployment

## 4.1 roboRIO (robot code)

1. Java 17+ / WPILib 2026.
2. `./gradlew.bat compileJava` and `./gradlew.bat test` must pass.
3. Connect to the robot network; deploy via VS Code `WPILib: Deploy Robot Code` or `./gradlew.bat
   deploy`. Do not deploy until compile succeeds.

AdvantageKit logs are written to `/home/lvuser/logs` through `RotatingWPILOGWriter`. A disabled-only
SmartDashboard command can finalize the current file and start another without restarting the global
logger. Filesystem open/close operations run on background threads; the receiver only swaps an
already-open writer between complete tables. Explicit unique `akit_rotated_*` names plus
`Logging/ActiveLogPath`, `RotationPending`, `RotationCount`, and `LastRotationError` expose the outcome.
A second disabled-only command performs a safe purge: the receiver detaches file logging between
complete tables, then a background thread closes the former writer, recursively deletes all contents
under the guarded log-folder path, and opens a fresh explicit file. This ordering recovers even from a
100%-full filesystem; live NT4 continues while a few file-log tables may be intentionally dropped.
`PurgePending`, `PurgeCount`, and `LastPurgeTimestampSeconds` expose its state. Directly unlinking an
active writer is forbidden because its open file would continue consuming space invisibly.

## 4.2 Orange Pi(s) (PhotonVision)

Use [the field and Pi setup](FIELD_AND_PHOTONVISION_2026.md) for both Pis and
the [mount survey](CAMERA_SURVEY_2026.md) for all four slots. Start with all
four cameras in survey-only mode. The deployed JSON is authoritative.

## 4.3 Driver/programming laptop

Driver Station, AdvantageScope (live + replay — see `ADVANTAGESCOPE_SETUP.md`), PathPlanner (editing
paths), and the PhotonVision web UI.

## 4.4 Configuration that must match (robot code ↔ physical setup)

| Item | Robot code | Physical / PhotonVision |
| --- | --- | --- |
| Camera names | `front-left`, `front-right`, `back-left`, `back-right` | Must match globally |
| Tag IDs and poses | `apriltags/practice-field.json` | Same on both Pis, measured 36h11 tags at 6.5 in |
| Camera transforms | `VisionConstants.REAL_MOUNTS` | Individually verified after installation |
| CAN bus and Pigeon | `can`, ID 40 | 2026 Worlds wiring |

---

# Part 5 — Known Technical Debt / Next Steps

- Camera intrinsics + extrinsics are provisional until calibrated/measured (Stages 2–3).
- Drivetrain characterization (SysId) still provisional (Stage 5).
- Custom estimator features (skid rejection, tilt distrust, true n-σ gate) are documented hooks, not
  implemented — would require replacing CTRE's estimator.
- Choreo is documented as the upgrade path but PathPlanner is the active tool.
- Drivetrain inputs are not behind an AdvantageKit IO layer (vision is); full drivetrain replay would be
  a larger change.

Recommended order: verify in sim (Stage 1) → calibrate (2–3) → localization accuracy (4) → characterize
(5) → precision (6) → aiming (7).
