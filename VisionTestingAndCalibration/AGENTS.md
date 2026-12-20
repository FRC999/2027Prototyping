# Agent Contract

On a new machine read [the restart checklist](../CONTINUE.md) and [OKF](../okf/index.md).
Keep them aligned with Markdown session state and evidence. The v2 robot-only plan
supplies start pose, step and turn. Keep speeds, start tolerances and mandatory
safety margins in Java. Test geometry changes in both JUnit and the offline creator.

This repository is a Team 999 MechaRAMS FRC vision, localization, trajectory, and calibration prototype.

## Current Architecture

- The [driver practice profile](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md)
  is the site default. Preserve independent hardware locks and the steering-only Test.
  Use FRC999_TRIAL_SIM=1 for guarded vision simulation on this branch.

- Robot code: Java WPILib 2026 command robot.
- Active branch `codex/2026-worlds-measured-chassis`. Read `../MechaRAMS vision system/POST_CALIBRATION.md` before trials. Keep hardware locked until the mentor enters approved site data. The original calibration branch is `codex/2026-worlds-four-camera`. All hardware work uses Team 999's 2026 Worlds chassis.
  CTRE Phoenix 6, bus `can`, Pigeon 40, 250 Hz. Use [measured geometry](../MechaRAMS%20vision%20system/CHASSIS_2026.md) for this chassis. The a19f756 pivot spacing is historical.
- Four PhotonVision slots on two Orange Pis. No Quest or Limelight. Use the same
  `practice-field.json` on both Pis and the roboRIO. Real mounts stay empty until verified.
- Read `../MechaRAMS vision system/START_HERE_2026.md` first. Real calibration mode
  isolates motion to guarded steering. Keep archived routes, settings and measured mounts historical.
- A **working PhotonVision simulation** (`VisionIOPhotonVisionSim`) means the whole pipeline is desktop-
  testable; validate in sim first.
- Final fusion and drivetrain control stay on the roboRIO (no Mac-mini-style offboard brain).
- Precision driving (`DriveToPosePrecisionCommand`) and chassis aiming (`AimingCalculator` + aim commands,
  no turret/GPM) build on the fused pose.
- Logging/replay: AdvantageKit plus concise NetworkTables/dashboard outputs.
- Authoritative design doc: `MechaRAMS vision system/ARCHITECTURE_AND_DEPLOYMENT.md`.

## Required Development Rules

- Paths here are relative to the robot project root. Historical S:/C: paths in
  older guides/skills identify previous PCs; resolve against the actual checkout.
- Read `../MechaRAMS vision system/RESEARCH_HANDOFF.md` and
  `../MechaRAMS vision system/SESSION_STATE.md` before changing behavior.
- For optional BLine continuation, read `../MechaRAMS vision system/BLINE_LAPTOP_HANDOFF.md`.
- Update that session-state file before and after every substantial task.
- Put mentor prompts and meaningful follow-up prompts in `AI_PROMPTS.md`.
- Keep hardware changes explicit. Do not guess CAN IDs, module order, camera transforms, gear ratios, tag coordinates, or controller bindings.
- Keep final drivetrain control on the roboRIO unless a later timing audit proves otherwise.
- Prefer measured constants and replayable logs over tuning by impression.
- Do not add high-frequency SmartDashboard spam. Use AdvantageKit logs for high-rate data.

## Vision Rules

- Keep the AdvantageKit IO-layer shape; capture inputs with `Logger.processInputs` so logs replay.
- Drain every unread frame from every camera (`getAllUnreadResults`). Fuse only the newest solvable pose
  per camera from each robot-loop burst, at its original PhotonVision timestamp, and log how many older
  poses were superseded. `716d7881` proved that a persistent every-frame FIFO can starve current
  localization and cause dangerous physical overshoot; never carry a camera-pose backlog across loops.
- **Convert PhotonVision (FPGA) timestamps to the CTRE time base with `Utils.fpgaToCurrentTime` before
  `addVisionMeasurement`.** This is a correctness requirement, not a nicety.
- Reject NaN/Inf, impossible Z, off-field, too far, high single-tag ambiguity — log a `RejectionReason`
  enum, not just a string.
- Single-tag heading std dev = `Double.POSITIVE_INFINITY` (trust XY only). Trust theta only from multi-tag.
- Covariance = `baseline * dist^2 / tagCount^2 * cameraFactor` (per-camera factors; tag count squared, per 6328/6995).
  Since 2026-07-16 an anisotropic model (5940-style, ray-aligned power laws) is selectable via
  `CovarianceModel`; its `ANISO_*` coefficients are provisional until fitted from logs (test plan R2).
- Single-tag strategy is selectable via `SingleTagStrategy`: `PNP` (default) or `TRIG_SOLVE`
  (gyro-heading trig solve, 6328/PhotonVision `PNP_DISTANCE_TRIG_SOLVE`). Every auto must set modes
  explicitly (`RobotContainer.withVisionModes`); modes are logged at `Vision/Modes/*`.
- All pure fusion decisions live in `VisionPolicy` (stateless) — put new gates/weights THERE, not in
  `Vision`, so they stay unit-coverable.
- Record accepted/rejected counts, accepted/rejected poses, tag poses, and innovation distance.
- Keep `VisionPolicyTest` + `SingleTagTrigSolverTest` passing.

## Aiming Rules (chassis only — no turret/GPM)

- Aim the whole chassis at the configurable `AimConstants.GOAL_POSITION`; keep `AimingCalculator` pure and
  unit-tested (`AimingCalculatorTest`).
- Shoot-on-move lookahead is a teaching artifact; no shooter/hood/turret/mechanism code.
- Log target heading, heading error, distance, and lead/goal poses.

## Trajectory Rules

- Optional BLine v0.9.2 travel coexists with PathPlanner for one-way H1-H4 comparisons.
  Preserve its guarded failure/handoff lifecycle and the shared precise final stop.
  Native pose-only completion/timeout must not count as qualified placement.
  Test sequence: `../MechaRAMS vision system/BLINE_VALIDATION_TEST_PLAN.md`.

- PathPlanner/Choreo trajectories are coarse motion tools.
- Final precision uses `DriveToPosePrecisionCommand`: profiled x/y/theta + velocity FF, settle gate, and
  a safety timeout; a time-based path must never *finish* a precise move.
- Coarse->precise handoff via `handoffFrom(path, spatialCondition)`.
- Every precision test must log target pose, measured final pose, translation error, rotation error, and
  settle time.

## Verification Expectations

- Run `.\gradlew.bat compileJava` AND `.\gradlew.bat test` with Java 17+ (`JAVA_HOME` =
  `C:\Users\Public\wpilib\2026\jdk`). Keep the unit tests green.
- Keep the JaCoCo gate green: `.\gradlew.bat jacocoTestCoverageVerification` (>= 90% line coverage on
  the pure-logic classes; report at `build/reports/jacoco/test/html/index.html`). Add every new
  pure/decision class to the `includes` list in build.gradle.
- Validate behavior in simulation first (`CALIBRATION_AND_TEST_PROCESS.md` Stage 1).
- For robot-affecting changes, update `ROBOT_CONTROLS.md`, `VISION_AND_TRAJECTORY_TEST_PLAN.md`, and
  `ARCHITECTURE_AND_DEPLOYMENT.md`.
- When an algorithm, handoff condition, tolerance, fallback, or chooser option changes, also update
  `../MechaRAMS vision system/FUNCTIONAL_ALGORITHM_HANDOFFS.md`,
  `../MechaRAMS vision system/ALGORITHM_DECISION_MAP.md`, and
  `../MechaRAMS vision system/algorithm-decision-map.html` so the written, GitHub, and interactive
  build-team explanations stay synchronized with the code.
  Keep fixed practice-field examples in `../MechaRAMS vision system/VISIONTEST_CONFIGURATION_EXAMPLE.md`,
  separate from the generic guides; update that reference when its test configuration changes.
  Localization IO, quality gates, suppression, weighting, fusion, seed, or jitter changes must also
  update `../MechaRAMS vision system/LOCALIZATION_DECISION_MAP.md` and
  `../MechaRAMS vision system/localization-decision-map.html`.
