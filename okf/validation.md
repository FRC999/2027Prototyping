---
type: Reference
title: Verification and pending hardware work
description: Desktop results, hardware survey verification and remaining calibration steps.
tags: [simulation, calibration, validation]
---

# Verification and open work

Camera-health diagnostics (`7d1fad2`) passed 120 tests and desktop
simulation. Confirm angular references and false alarms on the real robot.
No automatic camera exclusion is implemented.

The [Stage 1 comparison](../MechaRAMS%20vision%20system/VISION_STAGE1.md)
passed desktop validation and 111 tests. It was added after the deployed
trial below. The roboRIO was unavailable. Hardware CPU and timing are pending.

The December 27 trial is deployed. See the [session log](../MechaRAMS%20vision%20system/SESSION_STATE.md)
for the measured position and live readings. The next check needs a different
heading and a measured corner. The 20 mm target remains open.

The [session log](../MechaRAMS%20vision%20system/SESSION_STATE.md) records 102 Java
tests, JaCoCo, five solver tests and wheel/Teleop simulation. A local SmartDashboard
and robot JAR run recovered 16 synthetic placements and four fits from a three-part
WPILOG snapshot. Teleop restored the 5.21 m/s forward request. Desktop startup
reported a joystick warning and a 20 ms overrun. Physical accuracy remains unknown.

## At the robot, after approval

1. On December 23 the running roboRIO and both Pis matched all eight poses in
   the corrected survey. Recheck the [camera assignments](robot.md) if hardware
   changes. Check each printed black square against the assumed 165.1 mm edge.
2. Follow the [calibration guide](../MechaRAMS%20vision%20system/STATIC_CAMERA_CALIBRATION.md).
   Reuse intrinsics only for the same camera, lens, focus and resolution.
   Otherwise calibrate each affected camera with ChArUco first.
3. Collect laser-squared placements in disabled Test. Include independent
   validation-only positions. Save the session to the log and check acknowledgment.
4. Compare fitted heights against measurements, inspect uncertainty, held-out
   errors and results with individual tags omitted. Report discrepancies to
   the owner before proposing production constants.

This handoff includes no deployment, Pi configuration or measured mount results.
