---
type: Playbook
title: Resume four-camera development
description: Start on the correct branch and preserve the agreed review process.
tags: [handoff, git, frc999]
---

# Resume development

Follow the [restart prompt](../CONTINUE.md) on `codex/vision-two-orange-pis-four-cameras`.
Check the [latest session](../MechaRAMS%20vision%20system/SESSION_STATE.md) and
[project instructions](../VisionTestingAndCalibration/AGENTS.md).
Start from the [18-row working session](../MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-14-tags-20261229.json).
The 14-tag field was verified on both Pis and the robot. Keep the original
180° corner ambiguity separate. V and the subsequent static placements
have already been collected.

Replay the [turn sweep](../MechaRAMS%20vision%20system/evidence/turn-sweep-20261229/README.md).
The physical robot stopped at sweep B on leg 21. A camera-dependent Y
difference remains unresolved. Confirm current placement before using
any new measurement. Read the [discussion](discussion.md) and
[placement review](../MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md).
The mentor prefers finishing rotation early where practical. No additional
camera-based rotation cap was approved.

Review one proposed change at a time with the owner. Keep the existing drive
subsystem structure and controls. Ask before adding steps, changing robot
behavior, applying camera transforms or modifying trust. Keep measured constants
in [Constants.java](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java).
Record evidence and outstanding measurements in the session history.

Read the [robot notes](robot.md) and [validation record](validation.md) before hardware work.
