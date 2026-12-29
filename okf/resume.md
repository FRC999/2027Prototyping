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
The owner restarted from `67d4dfb`. Keep other branches separate.

Read the [discussion record](discussion.md) and [placement review](../MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md).
The [restart prompt](../CONTINUE.md#restore-the-tools) links the original
14 records and three working sessions. Camera 10's original 180° corner
remains unresolved. The latest verified hardware has ten tags. The branch
has 14 ready for coordinated installation after approval. Use the [14-tag
working copy](../MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-14-tags.json)
only after all devices match, then repeat validation row 4. Read the
[placement plan and camera predictions](../MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.md)
before collecting the four shared fit stops.

Review one proposed change at a time with the owner. Keep the existing drive
subsystem structure and controls. Ask before adding steps, changing robot
behavior, applying camera transforms or modifying trust. Keep measured constants
in [Constants.java](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java).
Record evidence and outstanding measurements in the session history.

Read the [robot notes](robot.md) and [validation record](validation.md) before hardware work.
