---
type: Reference
title: Field creator and guarded trial contract
description: Explains how the browser and Java evaluate trial geometry and how a mentor approves the export.
tags: [field, trajectories, preflight]
---

# Field plans

Open [the offline creator](https://github.com/FRC999/2027Prototyping/blob/codex/localization-health-trajectories/MechaRAMS%20vision%20system/tools/field-creator.html) from the local checkout.
Use the files in `VisionTestingAndCalibration/src/main/deploy/apriltags`.
`practice-field.json` is the standard tag layout shared by both Pis and the robot.
`practice-areas.json` is robot-only. It contains version 2, the SHA-256 of the
exact field bytes, named closed rectangles and a course. Open field first, then
areas. A legacy v1 import keeps rectangles and requires all seven course inputs.

Measure X and Y at the rotation center in meters. Heading 0° faces +X and
+90° faces +Y. The forward, reverse, left, right, turn, return, square,
diagonal and follower targets all use the starting axes. Step applies per
axis. Turn is a positive magnitude in degrees. The app overlays all 11 routes
and lets the operator zoom and select one. The combined clearance and corridor
inset the field and expand each rectangle. Even tangency blocks a leg. The
full swept radius is required for turns. No automatic rerouting or obstacle
detection occurs.

`RestrictedAreas` checks the entire export at startup. The real mentor digest
`TrialSettings.REVIEWED_AREAS_SHA256` covers the plan and indirectly the layout.
Java owns `REAL_MOTION` including rates, accelerations, tolerances and both margins.
A mismatch fails closed. `REAL_LIMITS` controls localization health. Only the
simulator skips the digest approval. Compare **Trial Plan** and **Trial Areas**
while disabled and select **Trial Route** separately. The real Reference action
never sets the fused pose from this file.

Read [student steps](https://github.com/FRC999/2027Prototyping/blob/codex/localization-health-trajectories/MechaRAMS%20vision%20system/POST_CALIBRATION.md) pages 5–7 and 11–13, then
[validation](validation.md). Keep all measured values with their site revision.
