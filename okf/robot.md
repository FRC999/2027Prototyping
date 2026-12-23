---
type: Reference
title: 2026 Worlds calibration and localization state
description: Records the active hardware, accepted design choices and commissioning dependencies.
tags: [swerve, photonvision, localization]
---

# Robot and calibration state

Manual source revision `3fe0ee5` uses direct cubic joystick Teleop with a
2 m/s cap. The mentor changed fault and watchdog behavior. Earlier lockout
descriptions do not apply to the manual snapshot. See [CONTINUE.md](../CONTINUE.md)
and keep hardware disabled during the handoff.

Use only Team 999's 2026 Worlds chassis. The mentor reports no relevant changes
to CAN IDs, modules or marks since Worlds. Verify them physically. Quest was
removed. Four PhotonVision cameras on two Orange Pis replace the earlier setup.
The source baseline is [Worlds-Championship](https://github.com/FRC999/2026Competition/tree/Worlds-Championship/2026Competition).
Team 999 [remeasured this chassis](../MechaRAMS%20vision%20system/CHASSIS_2026.md).
At `f5db4c9`, CTRE and PathPlanner use 567 mm track width and 565 mm wheelbase.
The bare frame is 698.5 mm square. Effective wheel radius still needs a roll test.

Stay on `codex/2026-worlds-measured-chassis`. See the [hardware record](../MechaRAMS%20vision%20system/wheel-checks/2026-12-20/README.md)
for four disabled captures and the unresolved timing issue. The older
[student procedure](../MechaRAMS%20vision%20system/START_HERE_2026.md) covers manual zeroing, disabled
readback and a separate guarded Test steering check. Verify the physical
forward mark to avoid a 180° reversal. Follow the laser label and manual.
Each camera needs its own calibration and transform. There are no verified
site measurements in the shipped profile.

The [team review](https://github.com/FRC999/2027Prototyping/blob/codex/localization-health-trajectories/MechaRAMS%20vision%20system/REVIEW_2026.md) explains the Phoenix estimator and
AdvantageKit design. Keep PhotonVision capture-time conversion, newest solvable
frame per camera and full input draining. Single tags cannot correct heading.
Check all four streams, MultiTag freshness, innovation and parallel wheel/gyro
odometry. Three qualifying update cycles restore health after degradation.
Shared field or calibration errors can pass these checks. Confirm physical
position independently.

The [trial branch](https://github.com/FRC999/2027Prototyping/blob/codex/localization-health-trajectories/CONTINUE.md) adds separate guarded Teleop tests.
Arming is single-use while disabled. Enable Teleop, release both bumpers then
hold both on Xbox port 0. A release, lost input, disable, health fault or
timeout stops a trial. Recovery does not resume motion. Use [plans](plans.md)
and [validation](validation.md) before considering a supervised run.
