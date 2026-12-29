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
First establish whether the original session is available. For camera 10,
the 180° corner identity remains unresolved. The [restart prompt](../CONTINUE.md#restore-the-tools)
links the original and two working sessions. The last verified hardware has ten
tags. The branch has twelve pending the next coordinated field update.

Review one proposed change at a time with the owner. Keep the existing drive
subsystem structure and controls. Ask before adding steps, changing robot
behavior, applying camera transforms or modifying trust. Keep measured constants
in [Constants.java](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java).
Record evidence and outstanding measurements in the session history.

Read the [robot notes](robot.md) and [validation record](validation.md) before hardware work.
