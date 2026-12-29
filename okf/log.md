# Directory Update Log

## 2026-12-29

- Included the latest 18-row camera session and the separate pre-reload capture.
- Preserved the first physical sweep and offline analysis with the
  [next-PC handover](../CONTINUE.md). The robot stopped at B on leg 21.
  The team chose no new camera-based speed limit.

## 2026-12-28

- Added the [printable field sheet](../MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.pdf)
  with eight stops, camera predictions and a capture log.

- Added the [14-tag placement plan and sketch](../MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.md).
  The solver recovered the synthetic inputs. Awaiting actual camera views.

- Prepared the [14-tag import](../MechaRAMS%20vision%20system/PHOTONVISION_FIELD_2026.md)
  and portable calibration session after pulling the 12-tag survey. Added
  17 and 28. Ten tags remain the last verified hardware state. See the
  [next-PC handoff](../CONTINUE.md#where-to-pick-up) and predicted views.

- Deployed Stage 1 with raw Pigeon yaw, pitch and roll. Recorded the live
  readings and the calibration session selection in the session history.

- Synced all 12 lessons to the [GitHub Markdown guide](../MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.md).
  The Word copy covers the first six.

- Expanded the [student PDF](../MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.pdf)
  with a proposed match policy on pages 7–12. No automatic exclusion or return
  was implemented or approved.

- Added [Four-camera fusion worked examples](../MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.md) covering CTRE update order,
  timing, evidence requirements and the proposed one-call alternative.

- Added the [discussion record](discussion.md) and clarified the latest recorded
  deployment, desktop results and missing raw session in the laptop handoff.

- Recorded the [camera calibration proposals](../MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md)
  and updated the [continuation prompt](../CONTINUE.md). The survey still had eight tags at that point.

## 2026-12-27

- Added [camera health](../MechaRAMS%20vision%20system/VISION_STAGE1.md#camera-health)
  for display and logging only. The angle baseline remains unmeasured.

- Updated the [Stage 1 deviations](../MechaRAMS%20vision%20system/VISION_STAGE1.md)
  to share a reference excluding the isolated camera. The two-camera view
  still reports the full pair distance.

- Added [Stage 1 diagnostics](../MechaRAMS%20vision%20system/VISION_STAGE1.md).
  Comparison only. No changes to the live estimate or driving.

- Saved [optional vision research questions](vision-backlog.md) for later review.

- Added a [Teleop move panel](../MechaRAMS%20vision%20system/ROBOT_CONTROLS.md)
  with a single speed percentage for translation and yaw.

- Recorded provisional mounts, current resolutions and the live Teleop
  localization trial in the [session history](../MechaRAMS%20vision%20system/SESSION_STATE.md).

## 2026-12-23

- Corrected tags 19, 20 and 29. Verified the [field and camera assignments](robot.md)
  against the live systems and recorded the [remaining work](validation.md).

- Created the [branch handoff](../CONTINUE.md) and [bundle](index.md) for
  `codex/vision-two-orange-pis-four-cameras` through guide commit `c83f056`.
- Recorded the surveyed field (`da3acba`), camera slots (`a1074de`), capture
  (`b5c56a7`), solver (`630464a`), widget (`f88b6b8`) and log and validation
  refinements (`cd90784`). Physical calibration remains open.
