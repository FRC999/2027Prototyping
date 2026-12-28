---
type: Reference
title: Optional vision research backlog
description: Unscheduled questions about camera outliers and measurement uncertainty.
tags: [vision, localization, backlog]
---

# Optional vision research backlog

**Unscheduled, unranked and awaiting review.** These questions do not change
the [current test plan](validation.md). Each would need separate approval
before implementation. None calls for stopping or limiting the drivetrain.

## Sudden position errors

[Stage 1](../MechaRAMS%20vision%20system/VISION_STAGE1.md) now displays
peer disagreement and logs a comparison estimate. Changing camera participation,
weights or driving remains outside this diagnostic work.

At `d91cf31`, a plausible in-field pose can pass the existing quality checks
even if it is meters away from the robot. The code logs the distance from the
current estimate after submitting the observation. It does not use that
distance to reject the observation or reduce its weight.

| Idea | Question to investigate |
| --- | --- |
| Innovation gating | How far is the camera pose from the estimated pose **at image capture time**? Could uncertainty help distinguish a bad frame from a valid correction of odometry drift? |
| Camera consensus | After accounting for different capture times, does one camera disagree with the others? How reliable is agreement when cameras share a mislocated tag or only one camera sees tags? |
| Temporal consistency | Is a jump between successive observations consistent with wheel and gyro motion over that interval? Does the next frame confirm it or return to the previous track? |
| Fast rotation | Does error increase with absolute gyro yaw rate at capture? Compare unchanged weights, reduced weight and skipping the affected observation. No cutoff has been selected. |

## Camera trust

| Idea | Question to investigate |
| --- | --- |
| Viewing angle | At the same distance, how much does an oblique view of a tag change position accuracy? |
| Per-camera calibration | Across independently measured placements, which errors are repeatable mount or lens biases and which are random scatter? Would individual camera factors improve held-out results? |
| Tag geometry | Does a wide spread of tags in the image give a better estimate than a tight group with the same count and distance? |
| Directional uncertainty | Does the existing experimental model with separate range and cross-range errors outperform the active equal-X/Y model? |

If revisited, a useful comparison would replay the same observations against
independent reference positions and count both large errors that slipped
through and useful corrections that each approach would have discarded.

See [VisionPolicy.java](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/VisionPolicy.java)
and [Vision.java](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/Vision.java).
