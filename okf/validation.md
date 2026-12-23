---
type: Reference
title: Verification and pending hardware work
description: Desktop evidence through c83f056 and the first physical calibration steps.
tags: [simulation, calibration, validation]
---

# Verification and open work

The [session log](../MechaRAMS%20vision%20system/SESSION_STATE.md) records 102 Java
tests, JaCoCo, five solver tests and wheel/Teleop simulation. A local SmartDashboard
and robot JAR run recovered 16 synthetic placements and four fits from a three-part
WPILOG snapshot. Teleop restored the 5.21 m/s forward request. Desktop startup
reported a joystick warning and a 20 ms overrun. Physical accuracy remains unknown.

## At the robot, after approval

1. Identify both Pis and four unique camera names, slots, models, lenses, focus
   and resolutions. Check each printed black square against the assumed 165.1 mm edge.
2. Follow the [field import](../MechaRAMS%20vision%20system/PHOTONVISION_FIELD_2026.md)
   and [calibration guide](../MechaRAMS%20vision%20system/STATIC_CAMERA_CALIBRATION.md).
   Reuse intrinsics only for the same camera, lens, focus and resolution.
   Otherwise calibrate each affected camera with ChArUco first.
3. Collect laser-squared placements in disabled Test. Include independent
   validation-only positions. Save the session to the log and check acknowledgment.
4. Compare fitted heights against measurements, inspect uncertainty, held-out
   errors and results with individual tags omitted. Report discrepancies to
   the owner before proposing production constants.

This handoff includes no deployment, Pi configuration or measured mount results.
