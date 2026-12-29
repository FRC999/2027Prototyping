# VisionTestingAndCalibration Robot Controls

The localization trial exposes only **No Auto** (default) and **Camera turn sweep** on the Autonomous Mode chooser. See the [operator checklist](CAMERA_TURN_SWEEP.md) before using this long practice routine. No widget install is needed.

**Frame FL, FR, RL and RR** show the front-left, front-right, rear-left
and rear-right outer bare-frame corners in field meters. Use the robot's
own front and left to identify each corner. Compare the readout with the
same corner measured on the floor after stopping. The displayed positions
are calculated from Robot center and its heading.

The three **Pigeon raw** numeric fields show the device angles in degrees.
Use **Robot center** for the estimated field heading. See [camera health](VISION_STAGE1.md#camera-health).

[Stage 1 camera comparison](VISION_STAGE1.md) runs after the scheduler.
It logs Option B and shows [camera health](VISION_STAGE1.md#camera-health)
using peer deviations and MultiTag angles relative to the Pigeon. The warnings
do not change CTRE submissions, trust or drive commands.

## Team 999 Teleop Move

Install the [widget](../VisionTestingAndCalibration/tools/teleop-goal/Install-TeleopGoal.ps1),
restart SmartDashboard and add **View → Add… → Team 999 Teleop Move** once.
The panel is visible with Teleop selected and the start button is available
only when enabled. Confirm the displayed center, heading and clear travel
space. Enter field X and Y in meters for the chassis center, yaw in degrees
with positive counterclockwise from +X, and a whole percentage from 0 to 100.
At 25% the limits are 1.3025 m/s and 90°/s. At 100% they are 5.21 m/s and
360°/s. Zero requests no motion. The panel locks edits during the move.

Click **Move to position** once. Use **Stop**, joystick input, Y or Driver
Station Disable to interrupt. The command ends on a qualified settle or
timeout. The display shows estimated remaining distance and signed yaw error.
The straight route assumes clear space. A successful stop is relative to the
fused pose and can differ from the physical measurement.

The widget hides until it receives the new robot program's live Teleop data.
Repeated Add clicks create duplicate panels. Keep a single copy in the layout.

## Localization trial

In disabled mode and Teleop, **Robot center** shows the field X and Y in meters
and the chassis yaw in degrees from the drivetrain estimator. **Vision center**
shows the weighted camera-only XY and the number of contributing cameras.
Use this comparison while stationary. Camera 03, 02, 10 and 01 show individual
poses and whether each observation passed the vision checks.

The trial uses manual driving, right bumper scaling, the existing A and B
controls, Y stop and the left-stick vision seed. Wheel calibration, trajectory
experiments, aiming, SysId and autonomous selections are inactive in this build.

For [static camera calibration](STATIC_CAMERA_CALIBRATION.md), select **Test** and stay **disabled**.
Use **Team 999 Static Camera Calibration** in SmartDashboard. Enter bare corner
X/Y in meters, one cardinal heading, and optional lens heights in mm. No
controller binding, drive requirement or automatic pose application is involved.
Use the matching working copy in [CONTINUE.md](../CONTINUE.md) for the active survey.
Use ten tags on the last verified hardware and 14 after the coordinated update.

**2026 vision setup.** Unmeasured cameras supply no poses. Normal manual
Teleop has no dependency on the camera roster. Existing tests that seed from
MultiTag still require a fresh pose. The legacy two-camera jitter control
compares slots 0 and 1 only. [Field setup](PHOTONVISION_FIELD_2026.md).

## Wheel calibration on the 2026 chassis

Select **Test** on Driver Station and leave it disabled. In SmartDashboard use
**Calibrate Angles** to freeze the four offsets and **Recalibrate** to clear them.
In enabled Test the drive stays neutral and both buttons are inactive. See the
[wheel calibration guide](WHEEL_CALIBRATION.md) for widget installation and the MOD 0–3 mapping.

## Optional BLine travel plus precision - October 12

Four new chooser entries: `BLine 1 - Forward Entry + Precision`,
`BLine 2 - Forward Then Strafe Left + Precision`,
`BLine 3 - Forward Then Diagonal Left + Precision`, and
`BLine 4 - Diagonal With Camera-Facing Yaw + Precision`.
They share H1-H4 starts/destinations and the existing final-pose controller;
BLine owns polyline travel before a guarded spatial handoff. No controller button
changed, No Auto remains default, and H5 remains a PathPlanner regression.
Source implemented; manual GUI/hardware validation and deployment are pending.
Follow [BLine validation](BLINE_VALIDATION_TEST_PLAN.md), including exact run order,
logs, start reset distinction, failure checks and acceptance criteria.

## New next test: relative localization notebook — October 3

Follow [the relative test card](RELATIVE_LOCALIZATION_TEST_CARD.md), superseding
older next-test instructions below. Four disabled-only SmartDashboard commands:
**Localization Check - Record Start**, **Capture Point**, **Save Tape Measurements**,
and **Cancel Capture** (each full name ends in `(Disabled Only)`). No Xbox binding.
The reference is NOT a pose reset; no motion is commanded. Measure rear-left frame
X, rear-right frame X and rear-right frame Y from ORIGINAL marks. The notebook
calculates center X/Y/yaw and compares cameras/fused pose. Team build/deployment
required; no compile/build/sim/deploy performed here. Controller settings unchanged.
New layout: `C:\MechaRAMS\temp\AdvantageScope 10-03-2026 - Relative Localization Check.json`.
Absolute mounting calibration remains a later surveyed/new-chassis task.

## Current classroom sequence — 2026-10-03

Update: baseline COMPLETE in H5 78cd/7461 and H4 deb8. Do not repeat the sequence
below automatically. See [H4 summary](H4_DEB8_CLASSROOM_BASELINE_2026-10-03.md)
and [H5 comparison](H5_CLASSROOM_BASELINE_2026-10-03.md). No new code/deployment.
All manual readings use rear frame corners and are approximate sanity checks;
camera-based robot pose is the primary prototype-tuning reference. Remaining
investigation: late H5 yaw escape/recovery, not an inferred ruler-based gain change.

The objective is a reusable calibration method, not perfection on this prototype.
Use the [October 3 test card](CLASSROOM_TEST_CARD_2026-10-03.md): H5 twice with
physical measurements and paired disabled captures, then H4 once for angular
response; H3 optional. Existing 4a06 deployment and Auto Finish Ownership layout,
both cameras open, no speed/gain/focus changes. Today's sequence needs no new logs
or layout fields. Keep normal logging >=3 s after completion while supervised,
disable/measure/capture, then finalize one log per driving run.

Left-camera absolute calibration is provisional after refocus; this does not block
today's process/control exercise or certify competition accuracy. The
[new-chassis playbook](COMPETITION_CHASSIS_CALIBRATION_PLAYBOOK.md) defines the
full calibration program. This section supersedes all older "current/next" test
instructions below and the unchanged dashboard NEXT TESTS reminder.

## Historical prerequisite after left-camera refocus

4a06 is faster with preserved stop hold, but optical settings changed. Mentor confirms
no recalibration after focusing. Keep the focus and redo the left camera's ChArUco
calibration at its actual pipeline resolution before centimeter-level accuracy/PID
tuning. Robot code and layout stay unchanged.
Then disabled start capture -> H5 (capture OFF in motion) -> >=3 s supervised enabled
post-finish logging -> disable/measure frame corners -> endpoint capture -> finalize.
[Results and exact next steps](H5_4A06_FOCUS_CHANGE_2026-09-28.md).
This supersedes the unchanged-camera repeat instructions below.

## Current next test: measured endpoint repeatability (no new deployment)

Update: dd3c completed the first H5 and its valid disabled 100-sample capture.
One more measured H5 remains on unchanged settings. Identify frame vs bumper
measuring points and which point supplies Y; keep >=3 s enabled post-finish logging.
[First measured repeat](H5_DD3C_MEASURED_REPEAT_2026-09-28.md).

68e2/4792/bc61/86c1 verify the stop-ownership fix. Keep the deployed code and
Auto Finish Ownership layout. H5 twice from normal marks, both cameras open,
capture OFF while driving. Normal logging >=3s enabled after success, supervised,
then disable without moving. Measure corner X/Y and independent yaw if possible.
At the stationary disabled endpoint, press Start Camera Jitter Capture (Disabled Only);
wait for Vision/JitterCapture/ComparisonReady=true, then rotate/finalize that run's log.
Capture automatically stops after 100 accepted MultiTag samples from each camera.
One optional measured H4; no immediate H3 retune. These instructions supersede
the pre-deployment retest below. [Analysis and plan](DEPLOYED_STOP_VALIDATION_2026-09-28.md).

## Current prerequisite: verify the deployed stop fix before rerunning

3a29/be40/e73d/14c2 and the local built JAR lack d06e5b4's three new Drive fields.
Manually build/deploy current source, then while disabled verify live
AdvantageKit/RealOutputs/Drive/CommandOwner, PrecisionAngleHoldActive and ManualDriveAllowed
exist. Presence is required; hold may initially be false, mode should be false in auto.
Same Auto Finish Ownership layout. H5 once first, then H4 twice/H3 once if the stop
hold survives completion. Both cameras open, jitter capture OFF, normal marks;
supervised >=3s enabled/untouched after completion, then disable/rotate each log.
Measure physical X/Y/yaw after rest. No robot settings were changed in this analysis.
See [results and deployment check](STOP_OWNERSHIP_VALIDATION_2026-09-28.md).

## Current test: preserve the stop after auto (supersedes older next-test entries)

Default joystick driving now acts only during enabled teleop with nonzero deadbanded
input. In auto, or with neutral teleop sticks, it preserves any precision wheel-angle
hold using stop(). No controller/path/finish settings changed. Manual deploy, H4 twice,
H3 once, H5 once from normal marks; both cameras open, jitter capture OFF. Leave enabled
and controls untouched for >=3 s after each successful finish while supervised, then
disable/rotate a separate log. Disable immediately for unsafe motion.
Measure final physical X/Y/yaw after rest. New layout:
C:\MechaRAMS\temp\AdvantageScope 9-28-2026 - Auto Finish Ownership.json.
After success PrecisionAngleHoldActive should remain true; ManualDriveAllowed should
remain false in auto. CommandOwner can become DriveManuallyCommand without changing
held angles. Separately verify small teleop input still drives and release stops.
Full findings, exact targets and next calibration stages:
[H4 history and calibration status](H4_HISTORY_AND_CALIBRATION_STATUS_2026-09-28.md).

## Current next test: post-finish H4 heading

Manually deploy the handoff-state-selected final-motion gate, then H4 twice, H3 once and H5 once from normal
marks, both cameras open, camera jitter capture OFF. Remain enabled and stationary
at least 3 s after the auto ends; only then disable and rotate each log. Measure X/Y
and independent final yaw *after wheels stop*. H4's rotated front bumper corners
alone do not determine center X. Use C:\MechaRAMS\temp\AdvantageScope 9-28-2026 - Post-Finish Motion.json.
For H4, StrictFinishMotionRequired should be true; FinishMotionQualifiedThisLoop
should then be true continuously for 50 ms before FinishQualified, with module
speed <=.05 m/s and gyro yaw <=1.5 deg/s. For H3/H5, the strict flag should be
false at their observed calm handoffs, preserving the prior finish check. The
hold-entry and 4 s safety timeout remain unchanged. If TimedOut becomes true, stop
the sequence and share that log rather than treating the run as a successful placement.

## Prior test: H3/H4 generality check

H5 2bc5/c34b validated that measured-angle final holds stayed latched without releases;
do not retune the final controller yet. Manually run H3 once and H4 once from the normal
marks, both cameras open, jitter capture OFF. Measure X/Y and yaw independently; H4's
rotated front-corner X values are not robot-center X. Keep ordinary logging at least
3 seconds after each finish, then disable and rotate into separate finalized logs.
Use C:\MechaRAMS\temp\AdvantageScope 9-27-2026 - Steering Stop Hold.json.
No new build/deploy is required for this check if commit f89bd50 is already deployed.

## Current next test: measured-angle steering stop hold

Manually deploy this change, then H5 twice from original marks with both cameras open,
clear floor and camera jitter capture OFF. Measure both front-corner X and Y. Keep normal
logging >=3 s after wheels stop, then disable and rotate; one finalized log per run.
Use C:\MechaRAMS\temp\AdvantageScope 9-27-2026 - Steering Stop Hold.json.
During hold DriveRequestType should be VelocityAngleHold; MaxAbsSteeringErrorDegrees helps
check old steering targets no longer continue. No PID/speed/tolerance changes. Earlier test
instructions below describe previous experiments, not additional steps for this retest.

## Current next test: continuous finish qualification

Manually deploy, then H5 twice from original marks, both cameras open and clear floor.
Measure both front-corner X and Y after the wheels stop. Keep logging at least 3 seconds
after completion while stationary before finalizing each log. FinishQualificationSeconds must
reach 0.05 continuously; brief pose/speed failures reset it while zero hold can remain active.
H5 remains 2 cm estimated translation tolerance. New layout:
C:\MechaRAMS\temp\AdvantageScope 9-27-2026 - Continuous Finish.json.

## Current next test: H5 tighter return accuracy

After manual deployment, H5 twice from the original marks with both cameras open and clear floor.
Each run has a separate finalized log. Measure both front-corner X displacements and Y; note jitter.
Verify DriveToPose/Controller/ConfiguredTranslationToleranceMeters=0.02 for H5.
Other routes remain 0.04. Same chooser entry, no new controller button. The new layout is
C:\MechaRAMS\temp\AdvantageScope 9-27-2026 - Return Accuracy.json.

## September 27 sustained pose requalification retest

Manually build/deploy the new code, then H5 twice and H3 once from original start marks,
both cameras open and floor clear. One finalized log per run; measure both front-corner X,
Y displacement, and final heading if possible. Zero hold now resumes correction after
200 ms continuously outside tight pose tolerance, even inside wider escape limits.
Brief camera fluctuations reset that window. Finish accuracy and speed limits are unchanged.

Controller: one Xbox controller on port 0.

## September 27 stop-hold comparison

After manually building/deploying, repeat H4 twice, then H3 once and H5 once from the original
1A floor marks. Keep both cameras open. Use a separate finalized log per run and measure both
front-corner X displacements, Y displacement, and final yaw if practical. The new controller
keeps zero commanded during brief speed excursions; excessive speed must persist for 80 ms
before correction resumes. Position/heading escape remains immediate. Current tight pose/speed
checks must pass when the command finishes. The confirmation time is provisional until tested.

New layout: `C:\MechaRAMS\temp\AdvantageScope 9-27-2026 - Stop Hold Confirmation.json`.
New logged fields are `DriveToPose/VelocityEscapePending`, `VelocityEscapeConfirmed`,
`VelocityEscapeSeconds`, `FinishQualified`, and
`DriveToPose/Controller/ConfiguredVelocityEscapeConfirmSeconds`. Existing controller/pose/speed
signals remain available. All are automatically captured in WPILOG; layout selection affects display.

## Driving

The 2026 chassis uses the original linear field-relative controls with a 5%
joystick deadband. Full stick requests 5.21 m/s or 360°/s. Holding the right
bumper scales driver inputs to 35%. Releasing it restores the full range.
During drive-and-aim the bumper scales translation only.

| Control | Action |
| --- | --- |
| Left stick Y | Field-relative forward/back drive |
| Left stick X | Field-relative left/right strafe |
| Right stick X | Rotate |
| Right bumper held | Slow mode, 35 percent speed |
| Y held | Stop drivetrain |

## Pose and Precision Testing

| Control | Action |
| --- | --- |
| A press | Reset pose to test start: `(1.5 m, 2.0 m, 0 deg)` — **teleop/disabled only** (ignored during enabled autonomous so it can't corrupt a running auto) |
| B press | Seed operator perspective as blue-forward — **teleop/disabled only** |
| Left-stick press | Seed drivetrain X/Y/yaw from the freshest accepted MultiTag camera pose; works while disabled and is blocked during enabled autonomous |
| X press | Run precision drive to tag-board test pose: `(4.25 m, 2.0 m, 0 deg)` |

## Aiming (chassis only — no turret/mechanism)

Aims the whole chassis at the configurable virtual goal (`AimConstants.GOAL_POSITION`).

| Control | Action |
| --- | --- |
| Right trigger held | Drive normally (left stick) while the robot auto-faces the goal and leads its motion (shoot-on-move) |
| Right stick press | Stationary "square up to the goal" until settled |

## SysId Selection

| Control | Action |
| --- | --- |
| D-pad up | Select translation SysId |
| D-pad right | Select steer SysId |
| D-pad down | Select rotation SysId |

## SysId Run Commands

Use only with the robot safely lifted or in a clear test area as appropriate for the selected routine.

| Control | Action |
| --- | --- |
| Left bumper + Back held | Quasistatic reverse |
| Left bumper + Start held | Quasistatic forward |
| Left trigger + Back held | Dynamic reverse |
| Left trigger + Start held | Dynamic forward |

## Dashboard Commands

SmartDashboard also exposes:

- `Reset Pose - Test Start`
- `Seed Pose From Vision`
- `Precision Drive To Tag Board`
- `Aim At Goal - Stationary`
- `Static Localization - PnP + Iso (Disabled Only)`
- `Static Localization - TrigSolve + Iso (Disabled Only)`
- `NEXT 1A - Capture Static Y Start (Disabled Only)`
- `NEXT 1B - Capture Static Y +0.75m End (Disabled Only)`
- `SysId Select Translation`
- `SysId Select Steer`
- `SysId Select Rotation`
- `Close Current Log And Start New (Disabled Only)`
- `Delete Stored Logs And Start Fresh (Disabled Only)`
- `Autonomous Mode`

`NEXT TESTS - Order` shows the current sequence. The neighboring `NEXT H3/H4/H5 - Expected`
strings show each expected relative endpoint. Steps H3, H4, and H5 are selected through the existing
`Autonomous Mode` chooser; they still generate their routes from the fresh measured start.

For the static Y buttons, keep the robot disabled and motionless. Each button selects PnP/isotropic,
labels the log under `Vision/StaticYTest/*`, and starts a fresh 100-sample camera capture. Wait for
`Vision/JitterCapture/ComparisonReady=true` before closing the log or moving the robot.

### Finalizing a test log

After all intended runs, disable the robot and press `Close Current Log And Start New (Disabled Only)`
once. The command is rejected while enabled. In AdvantageScope, wait for
`RealOutputs/Logging/RotationPending` to return to `false` and confirm
`RealOutputs/Logging/RotationCount` increased by one. The previous file in `/home/lvuser/logs` is then
closed and safe to download; a new file is already recording subsequent data. Confirm
`RealOutputs/Logging/LastRotationError` is empty and use `RealOutputs/Logging/ActiveLogPath` to identify
the new `akit_rotated_*` file.

### Deleting stored logs

After downloading every log you want to keep, disable the robot and press
`Delete Stored Logs And Start Fresh (Disabled Only)`. This is irreversible on the roboRIO. The command
briefly detaches file logging, closes the former writer, recursively deletes every file and subdirectory
under `/home/lvuser/logs`, then opens one fresh active WPILOG in the background. This ordering allows
recovery even when the filesystem is already full. It is rejected while enabled; live NT4 remains active.
Wait for `RealOutputs/Logging/PurgePending = false`, verify `PurgeCount` incremented, and confirm
`LastRotationError` is empty. The folder will contain only the new active log.

## Autonomous Mode Options (2026-09-06)

The `Autonomous Mode` chooser now includes vision A/B experiment autos. Every option (baseline or AB)
sets the vision configuration explicitly at start, and the active configuration is logged at
`Vision/Modes/*`, so each log names the setup that produced it.

Current-pose forward tests (added 2026-08-09):

- `Forward 1m - PnP + Iso`
- `Forward 1m - TrigSolve + Iso`
- `Forward 1m - PnP + Aniso`
- `Forward 1m - TrigSolve + Aniso`
- `Forward 2m - PnP + Iso`
- `Forward 2m - TrigSolve + Iso`
- `Forward 2m - PnP + Aniso`
- `Forward 2m - TrigSolve + Aniso`

These commands do not reset to a predefined position. At autonomous start they capture the current
fused `Drive/Pose`, keep its X/Y as the start while normalizing yaw to zero, hold its Y coordinate,
add the selected distance to field X, and target a final heading of 0 degrees.
Place the robot facing field +X before enabling and leave clear travel space beyond the target.

Baselines (PnP single-tag + isotropic covariance — the validated 2026-06-30 behavior):

- `No Auto`, `Precision To Tag Board`, `PathPlanner Auto: VisionTest`,
  `VisionTest then Precision (sequential)`, `VisionTest (spatial handoff)`

The three straight `VisionTest` entries no longer reset to the legacy `(1.5, 2.0)` start. At auto
initialization they require a fresh accepted MultiTag **robot-center** pose, normalize only yaw to
zero, and generate the straight PathPlanner segment from that measured X/Y. `VisionTest (spatial
handoff)` hands off at field x > 3.3 m and finishes at robot-center pose `(4.25, 2.0, 0 degrees)`.
With the front cameras 0.152 m forward, their X distance from the tag plane at the finish is about
1.60 m, where both tags remain visible. PhotonVision's "field-to-camera" X is not robot X; for example,
camera X `2.399 m` implies robot-center X near `2.247 m` in this squared starting configuration.
The spatial-handoff path requests a `1.4 m/s` coarse goal-end velocity so PathPlanner does not brake
for the unused x=`3.6 m` endpoint before the x=`3.3 m` interruption. The coarse-only and sequential
variants still request `0 m/s` at the coarse endpoint. This does not raise the `1.6 m/s` path limit.
DriveToPose's AdvantageKit output schemas are registered during robot startup, before motion. Check
`DriveToPose/Controller/TelemetrySchemaPrimed=true` while disabled; this prevents first-use publisher
creation from blocking the scheduler during the high-speed handoff.
PathPlanner's official no-output warmup also runs once at startup. Do not enable a PathPlanner test
until `PathPlanner/Warmup/Complete=true`; the preflight `ReadyToEnable` values include this check.

Before enabling, both tags must be visible. The start is accepted only in x=`1.2..2.6 m`,
y=`1.5..2.5 m`, and |yaw| <=`15 degrees`. Check
`PathPlanner/VisionTest/Preflight/ReadyToEnable=true` and `Preflight/Status=READY` while disabled.
`StartAccepted` is initialized to false with `AbortReason=NOT_RUN`, then records the decision made when
the auto actually starts. Any missing/stale MultiTag pose or out-of-area pose leaves the drivetrain
stopped and sets an explicit abort reason.

A/B experiments (see VISION_AND_TRAJECTORY_TEST_PLAN.md, "2026-07-16 A/B validation plan"):

- `AB: Precision To Tag Board (TrigSolve)` — single-tag trig solve, isotropic covariance
- `AB: VisionTest spatial handoff (TrigSolve)` — trig solve during the primary handoff pattern
- `AB: VisionTest spatial handoff (AnisoCov)` — PnP + anisotropic (ray-aligned) covariance
- `AB: VisionTest spatial handoff (TrigSolve+AnisoCov)` — both experiments together

Current-start holonomic tests (PnP + isotropic; robot-left is field +Y):

- `Holonomic 1 - Forward Entry` — 1.50 m forward.
- `Holonomic 2 - Forward Then Strafe Left` — 1.50 m forward, then 0.75 m left.
- `Holonomic 3 - Forward Then Diagonal Left` — 1.50 m forward, then 0.75 m forward and
  0.75 m left at the same time.
- `Holonomic 4 - Diagonal With Camera-Facing Yaw` — the same diagonal route, ending at -20° yaw.
- `Holonomic 5 - Out And Return To Start` — forward, diagonal out, diagonal back, and reverse to the
  original measured starting pose.

One-way tests use one continuous PathPlanner path with a `0.30 m` rounded corner, so the robot does
not stop at the forward-to-left or forward-to-diagonal transition. After the continuous geometry
passed at the original slow baseline, PathPlanner now uses `1.2 m/s`, `1.2 m/s²` main-route limits
while retaining the proven `0.80 m/s` planned handoff speed. It hands off while moving when it comes
within `0.55 m` of the final target; DriveToPose then performs final X/Y/yaw qualification. H2 is
the exception: after log `4df4` showed PathPlanner handing off 9.4 cm beyond final X while still
11.7 cm short of final Y, H2 keeps PathPlanner in control until `0.30 m` remains. Every holonomic
handoff also requires the robot to have crossed onto the route's final straight, stay within `0.05 m`
of that line, and either move within 30 degrees of its direction or already be nearly stopped.
Out-and-return uses two continuous paths and has one intentional stop at its far-point reversal. Its
final straight return segment alone is capped at `0.70 m/s`, with a matching `0.70 m/s` planned
handoff speed, to prevent a high-energy arrival from repeatedly releasing the final zero hold. Every
route is generated from a fresh
trusted MultiTag robot pose and is blocked unless all generated targets stay inside the measured
practice-space envelope. Before enabling require
`PathPlanner/HolonomicTest/Preflight/ReadyToEnable=true`. The old fixed-start `VisionTestCurved`
files remain in deploy as editing examples but are removed from the chooser because they move toward
the unavailable -Y side of this test area.

For a stationary PnP-versus-TrigSolve comparison, keep the robot disabled and press the matching
`Static Localization ...` button. The command refuses to change modes while enabled and logs the
selection at `Vision/StaticTest/*`.

Exact run order for the new holonomic series: VISION_AND_TRAJECTORY_TEST_PLAN.md,
"2026-09-06 Next Test: Current-Start Holonomic Ladder".

## Closed-loop precision validation (2026-08-19)

The 1 m/2 m precision command now uses a dedicated CTRE closed-loop `Velocity` request. The generic
robot-relative request used by other commands is unchanged. For the first comparison, keep using the
same `Forward 1m - PnP + Iso` and `Forward 2m - PnP + Iso` selections and do not change speed,
acceleration, pose PID gains, wheel radius, or vision settings.

Before each run, confirm `DriveToPose/Controller/DriveRequestType = Velocity`. During the run,
`DriveToPose/Controller/Active` is true. The exact AdvantageScope line-graph and measurement checklist
is in `VISION_AND_TRAJECTORY_TEST_PLAN.md`, section "2026-08-19 closed-loop velocity validation."

Use `SystemStats/BatteryVoltage` for supply voltage. PDH ID 1 was only a documented default, not a
verified hardware measurement; direct polling caused CAN errors and loop overruns. Do not use or restore
PDH current channels until the installed module ID/bus is verified.

## Measured-distance feedforward validation (2026-08-20)

The translation profile feedforward now fades linearly from full strength at 0.35 m remaining to zero
at the 0.04 m tolerance. Pose feedback is not faded. Use the same `Forward 1m - PnP + Iso` and
`Forward 2m - PnP + Iso` chooser entries; constraints, gains, and wheel radius remain unchanged.

New log checks are `DriveToPose/Controller/TranslationFeedforwardScale` (1 far away, 0 at the target),
`RawProfileVxFieldMetersPerSecond` (before fade), and `ProfileVxFieldMetersPerSecond` (after fade and
actually added to feedback). Follow the ordered gate in `VISION_AND_TRAJECTORY_TEST_PLAN.md` before
running any SysId or increasing speed.

## Damped stop and velocity-qualified settle (2026-08-24)

The first fade run reduced fused X overshoot to 3.6 cm but still visibly crossed, returned, and spent
too long correcting. Near-target translation commands now include measured-velocity damping; rotation
has its own rate damping. `AtGoal` now requires both pose tolerance and chassis speed below 0.12 m/s and
8 deg/s. Once qualified, the command latches closed-loop zero velocity during a 0.05 s confirmation instead of
chasing pose noise inside the tolerance window. Ordinary velocity/vision noise cannot release the hold;
active correction resumes outside either the wider 0.06 m / 2.5 degree pose envelope or the wider
0.18 m/s / 12 deg/s measured-motion envelope. The velocity escape is required because `0b06` initially
qualified below 8 deg/s, then accelerated to 19 deg/s during the hold and incorrectly finished.

For the velocity-escape validation, graph `OutsideSettlingEscapePoseTolerance`,
`OutsideSettlingEscapeVelocityTolerance`, `MeasuredTranslationSpeedMetersPerSecond`,
`MeasuredRotationSpeedDegreesPerSecond`, `SettlingHoldActive`, and `SettlingHoldExitCount`. A hold exit
is expected if speed crosses the wider envelope; command completion while either speed remains above
the entry limit is not a pass.

The `e974` spatial-handoff run showed a different tail: forward distance was accurate, but after the
translation error first entered 4 cm, yaw reached 3.46 degrees and 27.48 deg/s. The zero hold released
once on its angular-speed escape gate. For the next one-variable comparison, gyro-rate rotation
damping is `0.70` instead of `0.35`; theta Kp, yaw tolerances, angular constraints, translation
control, and handoff settings are unchanged. This term opposes measured turning and is the intended
place to reduce angular ringing without weakening position accuracy.

Validation `107d` passed that comparison: both physical frame corners traveled `2.045 m`, post-arrival
yaw stayed within `0.45 deg` and `3.68 deg/s`, and DriveToPose time fell from `2.219 s` to `0.803 s`.
Retain rotation damping `0.70`. A single settling-hold exit came from a one-cycle `0.204 m/s`
translation reading crossing the existing `0.18 m/s` escape gate; do not widen that safety gate from
this successful run.

Unchanged confirmation `89ad` also passed: the frame corners traveled `2.015/2.000 m`, post-arrival
yaw stayed within `0.60 deg / 6.01 deg/s`, the hold entered once with zero exits, and strict wheel stop
followed command finish by `0.050 s`. Retain the current controller constants. A simultaneous
`207.1 ms` main-loop overrun extended the logged hold-to-finish interval while zero velocity was
already commanded; investigate that runtime stall separately rather than retuning the drivetrain.

No direct PDH polling is active. `SystemStats/BatteryVoltage` remains available without adding CAN
traffic or another HAL allocation.

## Wheel-defined settling telemetry (2026-08-24)

The 4 cm translation tolerance is the **radial X/Y error**, not X error by itself, and the robot must
also be within 1.5 degrees of the target heading. It can therefore be inside the X band while lateral
or heading error still commands wheel motion.

Use `Drive/MeanAbsModuleSpeedMetersPerSecond` and `Drive/MaxAbsModuleSpeedMetersPerSecond` to measure
physical settling. Their matching `MeanAbsModuleTargetSpeedMetersPerSecond` and
`MaxAbsModuleTargetSpeedMetersPerSecond` fields distinguish commanded correction from a module that is
still coasting. `Drive/WheelsStopped` becomes true only when every measured module speed is at or below
0.02 m/s. This is diagnostic telemetry only; it does not alter drivetrain control.

The 2026-08-24 `kP=0.20` braking comparison increased overshoot, command time, and velocity reversals,
so drive velocity `kP` is restored to 0.10 V/rps. The remaining gains stay `kI=0`, `kD=0`, `kS=0`,
`kV=0.124`, `kA=0`. The shortened 0.05 s post-qualification confirmation remains for a separate
one-variable validation.

## Selectable terminal yaw precision (2026-08-24)

`DriveToPosePrecisionCommand` has two explicit terminal-heading modes. `PRECISE` is the default and
requires 1.5 degrees; `RELAXED` requires 1.8 degrees. The current-position `Forward 1m` and `Forward
2m` chooser options use `RELAXED`, because their primary measurement is straight-line distance.
Tag-board commands and the final precision portion of sequential/spatial-handoff autos remain
`PRECISE`, because their terminal orientation matters.

For multipart command construction, pass `YawPrecision.RELAXED` only to an intermediate
`DriveToPosePrecisionCommand` whose heading is not an end requirement. Return to `PRECISE` for the
final placement or aiming segment. The selected value is recorded as
`DriveToPose/Controller/YawPrecisionMode`; the numeric gate is
`DriveToPose/Controller/ConfiguredRotationToleranceDegrees`.

## Camera jitter calibration controls (2026-08-31)

SmartDashboard now exposes:

- `Start Camera Jitter Capture (Disabled Only)`
- `Stop Camera Jitter Capture (Disabled Only)`

Square the robot to the surveyed board, disable it, keep both tags visible in both cameras, and press
Start once. Do not touch the robot or board. Each camera freezes after 100 accepted MultiTag robot-pose
samples. `Vision/Camera0` is physical front-left; `Vision/Camera1` is physical front-right. Watch
`Vision/Camera*/Jitter/SampleCount` and wait for both `Ready` values plus
`Vision/JitterCapture/ComparisonReady` to become true. Starting while enabled is rejected; enabling the
robot during a capture stops it so samples from different physical positions cannot mix.

The new layout is
`C:\MechaRAMS\Temp\AdvantageScope 8-31-2026 - Camera Jitter Calibration.json`. It includes per-camera
mean pose, X/Y/combined translation and yaw standard deviation, peak-to-peak ranges, the signed
Camera0-minus-Camera1 mean X/Y/translation/yaw differences, and the configured XY/angular trust
controls.

Current measured validity configuration (2026-08-31): Camera0/front-left XY factor `2.15`, angular
factor `2.10`, rotation enabled; Camera1/front-right XY/angular factors `1.0`, rotation disabled.
Front-right observations are still accepted for XY. The disabled rotation applies only to its theta
component.

After the `c75a` moving validation, camera theta is fused only while disabled. During enabled teleop or
auto, both cameras continue contributing XY but gyro heading is authoritative. Camera0 remains eligible
to update `Seed Pose From Vision` / the driver's left-stick manual seed while disabled; Camera1 does
not. Verify the runtime mode at `Vision/Modes/FuseRotationWhileEnabled`.

## Relative-forward heading and camera backlog behavior (2026-08-31)

The `Forward 1m - ...` and `Forward 2m - ...` entries are ruler calibration autos. Place the chassis
physically square to the tag-board plane before running them. At auto start they now preserve the
current fused X/Y but reset the estimator heading to `0 degrees`, then construct the +X target from
that normalized pose. This prevents a camera-seed yaw bias from commanding an artificial turn. The
pre-normalization and normalized poses are logged at `DriveToPose/Calibration/MeasuredStartPose` and
`NormalizedStartPose`; `HeadingNormalized` must be true. This behavior is specific to the relative
forward calibration options, not general PathPlanner or tag-board autos.

Every unread PhotonVision NetworkTables result is drained each loop. To prevent a burst of old poses
from blocking one 20 ms scheduler cycle—or starving the estimator behind a persistent queue—each camera
fuses only the newest solvable pose in that loop's burst. Older poses from the same burst are counted,
not silently hidden. In file replay, watch input fields `/Vision/Camera*/UnreadResultCount` and
`/Vision/Camera*/SupersededPoseObservationCount`. A superseded count above zero identifies a camera or
CPU burst; there must never be a cross-loop pose backlog. Timing outputs are
`/RealOutputs/Vision/Timing/Camera*IoUpdateMs`, `Camera*FusionMs`, and `PeriodicMs`.

Use the separate layout
`C:\MechaRAMS\Temp\AdvantageScope 8-31-2026 - Vision Backlog Timing.json`. It includes saved-log and
live tables plus a saved-log line graph; the existing camera-jitter layout is unchanged.

## Precision profile clock synchronization (2026-08-31)

The precision command still runs from the normal robot scheduler; it does not create a second motor
control thread. However, each `ProfiledPIDController` now advances by the number of nominal 20 ms
profile steps represented by actual elapsed scheduler time, capped at five steps (100 ms) in one
execute. This prevents a slow/irregular robot loop from leaving the motion profile behind the physical
robot and then commanding a reverse/forward correction near the target.

The next one-run validation uses
`C:\MechaRAMS\Temp\AdvantageScope 8-31-2026 - Profile Clock Sync.json`. Confirm
`DriveToPose/Controller/ConfiguredProfilePeriodSeconds = 0.020`; graph
`LoopDtMilliseconds`, `ProfileStepsThisExecute`, raw profile velocity, feedback velocity, requested vx,
measured vx, and translation error. Gains, feedforward fade, damping, and tolerances are unchanged.

## Gyro-rate precision validation (2026-09-02)

The precision controller now uses the Pigeon's mount-corrected Z-world angular velocity for theta
damping and the angular velocity finish gate. Module-kinematic omega remains logged, but the `4844`
2 m run showed it integrating in the opposite net direction from the gyro-owned pose. Translation
vx/vy still come from CTRE's module-derived chassis speeds. The Pigeon status signal is explicitly
requested at 100 Hz; an unhealthy signal falls back to the prior kinematic rate.

After manual deployment, load
`C:\MechaRAMS\Temp\AdvantageScope 9-2-2026 - Gyro Rate Validation.json`. Before enabling, confirm
`Drive/GyroYawRateSignalOK=true` and `Drive/GyroYawRateAppliedUpdateFrequencyHz` is approximately
`100` or higher. The observed `250 Hz` applied value is valid because Phoenix applies the fastest
request among signals that share a status frame; this drivetrain's odometry also runs at 250 Hz. Run
`Forward 2m - PnP + Iso` once with both cameras open. Record left/right endpoint distance,
visible settling, and the log suffix. Do not change yaw tolerance, gains, damping, speed, acceleration,
or vision modes for this A/B run. Stop if heading visibly diverges or the Pigeon signal is unhealthy.

The ordinary relative-distance tests still use `RELAXED` at 1.8 degrees. Commands that require final
tag-board/placement alignment still use the separate `PRECISE` 1.5-degree mode.

Validation status: `0caf` completed the 2 m test in `1.941 s`, traveled `2.005 m` center, and spent
only `0.104 s` (`5.36%`) after first combined pose-tolerance entry. The Pigeon rate tracked pose
heading while module-kinematic omega remained directionally wrong. Keep these settings unchanged for
one 1 m regression; no new layout or control binding is required.
