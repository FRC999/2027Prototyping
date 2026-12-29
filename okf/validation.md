---
type: Reference
title: Verification and pending hardware work
description: Desktop results, hardware survey verification and remaining calibration steps.
tags: [simulation, calibration, validation]
---

# Verification and open work

The [December 29 sweep](../MechaRAMS%20vision%20system/CAMERA_TURN_SWEEP.md)
used the verified 14-tag layout on both Pis and robot build `fb90ab4`.
124 Java tests and JaCoCo passed. Desktop simulation finished all legs.
The physical test stopped on leg 21. The [replay extract](../MechaRAMS%20vision%20system/evidence/turn-sweep-20261229/README.md)
and [18-record camera session](../MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-14-tags-20261229.json)
are portable. Review leg 21 and verify a measured corner near the endpoint
before proposing changes. No production accuracy claim has been established.

## Earlier results

The earlier 14-tag build passed 122 Java tests, JaCoCo and five solver tests.
The saved session matched the desktop panel. Replaying the eight placements
gave identical results with the 12- and 14-tag maps. Hardware validation was still pending at that stage.

December 28 deployed Stage 1 and the raw Pigeon display. The live dashboard
showed all three values. See the [latest session](../MechaRAMS%20vision%20system/SESSION_STATE.md)
for the field reference discrepancy. The 20 mm goal and healthy baselines remain open.

Camera-health diagnostics (`7d1fad2`) passed 120 tests and desktop
simulation. Confirm angular references and false alarms on the real robot.
No automatic camera exclusion is implemented.

The [Stage 1 comparison](../MechaRAMS%20vision%20system/VISION_STAGE1.md)
passed desktop validation and 111 tests. It was added after the deployed
trial below. The roboRIO was unavailable. Hardware CPU and timing are pending.

The preceding hardware deployment was the December 27 Teleop Move build
(`d91cf31`) including the provisional localization trial (`df438de`). The team
verified the deployed JAR and disabled panel. A physical dashboard move remains
untested. Check subsequent [session entries](../MechaRAMS%20vision%20system/SESSION_STATE.md)
before inferring what is running now.

The full desktop health run logged Stage 1 TotalMs of 0.1896 ms median,
0.5289 ms p95 and 7.7396 ms peak. Simulated CAN warnings and loop overruns
also occurred. A synthetic 400 mm and 6° camera error triggered warnings and
recovery. The test checked X, timestamp and XY uncertainty for 920 forwarded
measurements. Hardware CPU, timing, healthy angle references and the 20 mm
accuracy goal remain open.

The earlier [static calibration work](../MechaRAMS%20vision%20system/SESSION_STATE.md) recorded 102 Java
tests, JaCoCo, five solver tests and wheel/Teleop simulation. A local SmartDashboard
and robot JAR run recovered 16 synthetic placements and four fits from a three-part
WPILOG snapshot. Teleop restored the 5.21 m/s forward request. Desktop startup
reported a joystick warning and a 20 ms overrun. Physical accuracy remains unknown.

## At the robot, after approval

1. On December 28 the robot and both Pis matched ten poses. After approval
   follow the [14-tag import procedure](../MechaRAMS%20vision%20system/PHOTONVISION_FIELD_2026.md).
   Recheck the [camera assignments](robot.md) if hardware
   changes. Check each printed black square against the assumed 165.1 mm edge.
2. Follow the [calibration guide](../MechaRAMS%20vision%20system/STATIC_CAMERA_CALIBRATION.md).
   Reuse intrinsics only for the same camera, lens, focus and resolution.
   Otherwise calibrate each affected camera with ChArUco first.
3. Use the [14-tag field card](../MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.md)
   for the proposed stops in disabled Test. Include independent
   validation-only positions. Save the session to the log and check acknowledgment.
4. Compare fitted heights against measurements, inspect uncertainty, held-out
   errors and results with individual tags omitted. Report discrepancies to
   the owner before proposing production constants.

The [placement review](../MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md)
explains the provisional fits and the unresolved 180° corner. The [session files](../CONTINUE.md#restore-the-tools)
are available in the repository. Repeat validation row 4 before comparing new fits.
