# How the robot navigates a trajectory

## Default on the measured chassis branch

**[Disabled capture update](wheel-checks/2026-12-20/TIMING.md)** - Deployed December 21, disabled checks only.
Wheel Zero submits one configuration read while disabled. A later tick
validates its result. After four matching configurations, 20 fresh samples
per wheel can produce REVIEW. Timeout or interruption invalidates the result
and no background callback can grant a review.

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

When changing a route, update `TrialCourse.targets`, `routesFor` in the HTML and
`src/test/resources/preview.json` together. The browser and JUnit consume the same
rotated example. Include every leg, heading and first conflict. Check a stationary
turn, return leg, just-touching limit and the independent live corridor check.

Use [student instructions](POST_CALIBRATION.md) or the [printable guide](POST_CALIBRATION.pdf)
for the vision trial profile. The shipped hardware profile is locked.
The calibration-only branch remains available separately. Earlier fixed courses below are historical.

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


### Optional position-driven main route - October 12

IF a BLine1-H4 option is selected, require the same fresh trusted/safe start,
reset once to its normalized heading, then follow polyline targets from live pose.
PathPlanner warmup is not a prerequisite for this branch. IF pose/speeds become
invalid or travel reaches 8 s, abort and hold measured wheel angles. IF BLine
finishes from pose alone before our transfer geometry qualifies, also abort.
Only IF the final translation target is active AND the handoff is armed AND
distance, final-line/cross-track and travel-direction checks pass, transfer to
the existing DriveToPose controller. Its motion/pose/continuous-finish checks,
recovery, timeout and post-stop ownership rules below remain the final authority.
The BLine native pose-only finish is not the last-leg finish in these options.
H5 retains its PathPlanner reversal; no BLine H5 is installed. Exact options,
constraints and validation: [BLine test plan](BLINE_VALIDATION_TEST_PLAN.md).

For tested methodology, evidence and current-versus-proposed status, see
[the research handoff](RESEARCH_HANDOFF.md). A0 aiming is a separate control branch:
the recommended stationary closed-loop change is still pending, not part of the
driving logic below. Good controller timing does not certify physical localization.

### Measurement buttons are not driving algorithms

The [relative localization notebook](RELATIVE_LOCALIZATION_TEST_CARD.md) records
a start and numbered stationary points. IF disabled and still, collect fresh
samples; IF all selected cameras reach 100, freeze; IF enabled, motion is detected,
pose is reset or capture times out, abort. It takes no drivetrain control, resets
no estimator, and leaves every path/final-controller handoff unchanged. Rear-frame
tape inputs only compute diagnostic differences.

### After finishing, keep the wheels stopped when control changes hands

If the final controller finishes, the scheduler may give the drivetrain back to its
default joystick command even while autonomous is still enabled. That is normal.
If the robot is not in enabled teleop, that default command must keep the existing
wheel-angle hold, not send a different steering request. If teleop is enabled but
the sticks are neutral, keep the hold too. If the driver deliberately moves a stick,
resume normal driving. A new autonomous driving command can also take over normally.

This does not keep DriveToPose running or keep correcting field position forever.
It simply preserves the zero-drive/measured-steering-angle request already selected.
September 28 logs show that replacing it after success can restart wheel motion.
This shared fix leaves the path, PID gains and completion rules unchanged.
See [the historical audit and remaining calibration work](H4_HISTORY_AND_CALIBRATION_STATUS_2026-09-28.md).

### A stop is not complete just because it briefly reaches the right angle

Whenever the precision controller takes over a final leg or runs directly, it
looks at how much turning remains **at that moment**. If the heading is more than
2.5° from target or the robot is turning faster than 8°/s, it selects a stricter
finish check. Otherwise it keeps the existing finish check. The decision does
not depend on the auto name, a curved path, or whether this is an out-and-return
route. PathPlanner-only motion and H5's middle reversal are not changed.
H5's final precision approach is straight; its earlier out-and-back path is not
what selects the finish check.

If the robot first reaches the target position and slows enough, hold each wheel
at its measured angle and ask the drive motors for zero speed. Then check whether
*every* wheel is nearly stopped (at most .05 m/s) and whether the gyro says the
robot is barely turning (at most 1.5°/s) **when the stricter check was selected**.
If the applicable checks stay good for 50 ms, finish. If the robot
starts turning again, keep the command alive; the existing rules can resume a
correction. H4 6e71 looked accurate at command end but rotated another ~6°
afterward. Later analysis found that the default command also changed steering
targets after completion: stricter finish checks alone cannot prevent that later
disturbance. Keep the finish gate and preserve the hold across the command transition.
The stricter gate may take longer. H3 and H5's logged calm
handoffs select the old finish check; future routes that turn late select the
strict check automatically.

### When stopping, do not finish an old wheel-turn command

If position, heading and speed qualify for the final hold, remember where each wheel is
pointing right now. Ask each drive motor for zero speed and each steering motor to keep
that remembered angle. Do not keep turning wheels toward the previous driving angles, and
do not turn them into an X. If the existing escape rules require another correction, resume
normal driving; remember a fresh set of angles at the next hold. Completion still requires
50 ms of uninterrupted good checks. This steering-stop experiment needs robot confirmation.

### Finish time must represent uninterrupted good checks

If tight position, heading and speed checks all pass while holding zero, start counting the
successful-finish window. If any check fails or a speed-escape confirmation is pending, reset
that window. Keep zero unless a separate hold-release rule calls for correction. Finish only
after a whole configured window of good checks, not merely because an old hold is old enough.

### Per-route endpoint accuracy

The selected routine can request a tighter translation finish radius without changing how fast
the main route drives. If estimated distance to the endpoint exceeds that route's radius,
continue correction; if position, heading and speed all qualify, enter zero hold. Sustained loss
of that same route-specific pose qualification can restart correction. Existing routines retain
their default radius unless explicitly configured otherwise. Estimated and physical accuracy differ.

### Stop-hold recovery update

If the robot is holding zero but position or heading stays outside the tight finish limits
for the configured requalification window, resume final correction. A good pose sample resets
the window, so brief camera fluctuations do not immediately restart the wheels. Wider pose
escape still restarts immediately; sustained speed escape still restarts after its separate
confirmation window. The robot must satisfy the original tight limits to finish successfully.

**Generic functional guide · Team 999 MechaRAMS**

[Visual decision trees](ALGORITHM_DECISION_MAP.md) · [Interactive map](algorithm-decision-map.html) · [Separate test configuration](VISIONTEST_CONFIGURATION_EXAMPLE.md)

This explains the reusable control mechanism, not a particular route across the practice field.
Targets, handoff conditions, speeds, distance bands, tolerances, and timeout come from the selected
routine or shared configuration. They are not universal distances or a fixed percentage of a trip.

Update this guide and both visual maps whenever a decision, algorithm, fallback, tolerance policy,
or chooser behavior changes. Robot source remains authoritative.

## What is reusable — and what is not automatic yet?

The reusable pattern is **follow the main route, transfer control, then finish at a requested pose**.
A pose means position plus heading. DriveToPose can also handle an entire direct move without a
PathPlanner stage.

The existing handoff helper accepts a route-specific condition. It does not automatically calculate
a safe handoff point for arbitrary routes. Many tuning values are shared constants today, not
independent settings exposed for every trajectory.

This guide describes destinations where the robot must **stop**. The current one-way holonomic
practice routes use one rounded, continuous PathPlanner path through their intermediate geometry.
They do not stop at the forward-to-left or forward-to-diagonal transition. Near the final target,
PathPlanner is interrupted while still moving and DriveToPose normally owns the last `0.55 m`.
H2 delays that transfer until `0.30 m` remains so PathPlanner can finish correcting the rounded
forward-to-left corner. **IF** a changing-direction route is still turning, more than `0.05 m` away
from its last straight, or moving more than 30 degrees away from that straight, **THEN** PathPlanner
keeps control even if the robot is inside the distance band. Near-zero speed is allowed because its
direction is not meaningful. Out-and-return
uses two continuous paths because it must stop and reverse at the far endpoint, but neither path
stops at its rounded internal corner. Automatic braking-distance handoff selection and route-wide
obstacle avoidance are not supplied by this mechanism alone.

The current holonomic test's main route is limited to `1.2 m/s` and `1.2 m/s²`. Its PathPlanner goal
speed is still `0.80 m/s`, so increasing cruise speed does not independently change the proven final
handoff. **IF** H2 enters its `0.30 m` final band, or another route enters its `0.55 m` final band,
**THEN** PathPlanner is interrupted and DriveToPose becomes the only drivetrain owner.

There is no intentional overlap or waiting period between the two commands. The command composition
ends PathPlanner and initializes DriveToPose at the scheduler boundary. DriveToPose inherits the
measured field velocity, so the robot's momentum continues smoothly instead of being reset to zero.

**IF** the selected route is the out-and-return test and it reaches the final straight toward the
saved start, **THEN** PathPlanner limits that straight to `0.70 m/s`. This is controlled braking, not
an intermediate stop. **IF** it then reaches the same `0.55 m` handoff band, **THEN** DriveToPose
takes over from the lower approach speed. One-way routes do not use this return-only speed zone.

## What each route must define

| Route information | What it changes |
|---|---|
| Starting requirements | Whether localization and starting conditions are sufficient to begin |
| Main path and coarse endpoint | Where the main trajectory goes |
| Final destination and heading | What the final controller tries to reach |
| Handoff condition | When the main controller gives up drivetrain ownership |
| Speed and acceleration limits | How quickly the robot may travel and change speed |
| Approach bands and damping gains | How planned motion fades and measured motion is damped |
| Finish policy | Required position, heading, and speed accuracy; hold and escape limits |
| Timeout | How long the final controller may try before reporting failure |

These are configuration responsibilities, not a claim that every item already has a per-route
dashboard selector. Some routines currently share the same values.

## Who owns what?

| Layer | Responsibility | Relationship to the other layers |
|---|---|---|
| Wheel sensors and gyro | Continuously track robot motion | Supply localization |
| PhotonVision and vision policy | Supply accepted camera-based corrections | Improve localization, never command motors |
| Fused pose estimate | Combine the available motion and camera information | Read by the driving controllers |
| PathPlanner | Follow the planned main route | Owns the drivetrain during the coarse phase |
| DriveToPose | Approach and finish at the target pose | Takes ownership after handoff, or handles a direct move |
| CTRE motor control | Make each wheel follow its request | Operates underneath the active driving controller |

Only one scheduled driving command owns the drivetrain at a time. Localization keeps running
through the handoff; switching driving controllers does not switch localization off.

## Start and main-route decisions

- **IF** the selected routine's localization requirements are not met, **THEN** its start gate blocks
  the move. Requiring fresh MultiTag vision is a test-specific policy, not a rule for all navigation.
- **IF** the official PathPlanner no-output warmup has not completed, **THEN** current-start
  PathPlanner tests do not move. The roboRIO performs first-use path-follower work while disabled.
- **IF** its allowed starting conditions fail, **THEN** do not begin that route.
- **IF** the start qualifies, **THEN** use the routine's intended starting state. A current-start
  routine uses the measured robot pose, not a made-up coordinate.
- **IF** the route begins with PathPlanner, **THEN** it owns the main drive until the handoff.
- **IF** the supplied handoff condition becomes true, **THEN** interrupt the coarse command and
  initialize DriveToPose using the current pose and chassis speed.
- **IF** the coarse command finishes first, **THEN** the current command composition also starts
  DriveToPose. This is an alternate transfer path, not an automatic safe-handoff calculation.
- **IF** the routine is a direct final-pose move, **THEN** skip PathPlanner.

Do not generally reset heading to zero: that convention only makes sense for a physically aligned
test. A route may begin at another heading and must use a consistent coordinate frame.

## Small mechanisms inside the final controller

These cooperate during active correction; they do not take turns owning the wheels.

### Sensor validity

**IF** the gyro turning-rate signal is valid, **THEN** use it. **ELSE** use the wheel-kinematic
turning-rate fallback. This affects damping, speed qualification, and profile initialization.
The fallback is not a guarantee of equally good measurements.

### Profile timing

A motion profile supplies a controlled progression of position and speed.

**IF** a profile step is due, **THEN** advance the profile with bounded catch-up work.
**ELSE** keep the profile state while recalculating feedback. This limits the effect of irregular
robot-loop timing; it does not make the control loop infinitely fast.

### Translation approach bands

| Distance from final target | Planned translation contribution | Added translation damping |
|---|---|---|
| Outside the outer boundary | Full contribution | None |
| Between the boundaries | Fade smoothly | Increase smoothly |
| Inside the inner boundary | Zero contribution | Full configured strength |

The boundaries are distances **remaining to the destination**, not absolute field coordinates.
Position feedback continues correcting error through all three bands.

### Rotational damping

**IF** measured turning is nonzero, **THEN** add a contribution opposing it.
**IF** measured turning is zero, **THEN** the angular damping contribution is zero.

This is continuous damping during active correction, not a separate controller activated only after
a turn-rate threshold is crossed. The settle gate uses its own turn-rate threshold.
Damping does not disable heading feedback by itself.

### Combine and limit the requests

Combine planned motion, position/heading feedback, and damping.

- **IF** translation exceeds its speed limit, **THEN** scale the X and Y requests together,
  preserving their direction.
- **IF** turning exceeds its angular-speed limit, **THEN** cap that request separately.
- **IF** zero hold is active, **THEN** the hold overrides the candidate request with zero motion.

Opposing damping does not necessarily make the robot reverse: the combined request determines motion.
Too much damping can slow the approach.

## Four separate decisions to enter zero hold

Each asks about the measured state, not just what we requested from the wheels.

| Question | IF yes | IF no |
|---|---|---|
| Position error acceptable? | Position qualifies | Keep correcting |
| Heading error acceptable for the selected precision policy? | Heading qualifies | Keep correcting |
| Translation speed low enough? | Translation speed qualifies | Keep correcting |
| Turning speed low enough? | Turning speed qualifies | Keep correcting |

**IF all four qualify together, THEN** command zero motion and begin the hold timer.
A robot may pass through the correct position while still moving too fast, so position alone is
not sufficient.

## Holding, resuming correction, and finishing

- **IF** already holding zero and no release condition is confirmed, **THEN** keep commanding zero.
  A brief failure of the tight pose check does not restart correction; a continuous failure lasting
  the configured pose-requalification window does release hold and reset its timer.
- **IF** a wider position or heading escape limit is crossed, **THEN** immediately release the
  hold, reset its timer, and resume correction.
- **IF** a wider speed escape limit is crossed, **THEN** keep commanding zero while checking
  whether the speed violation persists. A clear speed sample resets that confirmation window.
  Resume correction only after continuously excessive speed lasts for the configured confirmation
  time. Brief speed excursions block finishing but do not restart wheel corrections.
- **IF** tight position/heading/speed checks pass continuously through the finish window while
  holding zero, with no pending speed escape, **THEN** finish successfully. Any failed check resets
  that finish window; it does not by itself release zero hold.
- **IF** the final-controller timeout expires first, **THEN** stop and report timeout, not success.
- **IF** the command is interrupted, **THEN** end with a zero-motion request.

Different entry and escape limits are called **hysteresis**. Their job is to prevent noisy
measurements from repeatedly switching between stopping and correcting.

## Choosing the pattern

| Pattern | Functional behavior |
|---|---|
| Coarse trajectory only | Follow the main trajectory; no DriveToPose finish is added |
| Sequential coarse plus final | Let the coarse command finish, then run DriveToPose |
| Spatial/condition handoff | Transfer when the route's condition is reached, or coarse completion occurs first |
| Direct final-pose move | Use DriveToPose for the whole move |
| Precise versus relaxed heading | Change heading qualification according to the selected finish policy |
| Continuous multipart route | Follow one rounded PathPlanner path through internal geometry, then spatially hand off near the final endpoint |
| Out and return | Save the measured start, follow one continuous outbound path, stop/reverse once, follow one continuous return path, and hand off near the saved start |

The concrete dashboard chooser names and test coordinates live in the
[separate configuration reference](VISIONTEST_CONFIGURATION_EXAMPLE.md). These patterns do not
mean that every possible combination is already exposed in the chooser.

For the current holonomic practice sequence, **IF** a target would enter the configured field-edge or
tag-board clearance margin, **THEN** the complete route is rejected before any wheel is commanded.
**IF** the route changes only translation, **THEN** robot yaw stays at zero while the wheels create
forward, sideways, or diagonal motion. **IF** the camera-facing yaw route is selected, **THEN** the
robot rotates gradually to the configured negative yaw during the final portion of the continuous
path. **IF** the out-and-return route is selected, **THEN** it keeps zero yaw, reaches the outward
diagonal point, makes its one required zero-speed reversal, and retraces to the original measured
start. **IF** the final target is within that route's configured handoff distance after the handoff
has armed, **THEN** PathPlanner is interrupted and DriveToPose completes the route. H2 currently uses
`0.30 m`; the other holonomic tests use `0.55 m`.

An X-wheel or “ski-pizza” stance is not part of moving trajectory braking in this stage. It is useful
as a stationary parking stance, but inserting it into a moving baseline would mix a braking experiment
with the first holonomic geometry test. Test that separately only after the baseline passes.

## Small dictionary

- **Localization:** estimating where the robot is.
- **Pose:** position and heading together.
- **Feedforward:** a contribution based on the planned motion.
- **Feedback:** a correction based on measured error.
- **Damping:** a contribution opposing measured velocity, like a shock absorber.
- **Handoff:** changing which command owns the drivetrain.
- **Tolerance:** the allowed error or speed for a particular check.
- **Hysteresis:** tighter limits to enter a hold and wider limits to leave it.
- **Timeout:** stop trying after the allowed time; this is not proof of success.

Documentation scope: the reusable drive-to-stop structure reviewed September 4, 2026.
Changes to documentation do not change robot behavior or make a new route safe automatically.
