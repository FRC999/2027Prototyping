---
type: Reference
title: Camera trust, disagreement and mount accuracy
description: Camera evidence and decisions through the December 29 physical turn sweep.
tags: [vision, calibration, handoff, localization]
---

# What we decided and why

The next question is how accurately we know **each camera's position and orientation
on the chassis**. Start with the [placement review](../MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md).
The [session history](../MechaRAMS%20vision%20system/SESSION_STATE.md) separates desktop
results from robot deployments. The 14-tag map was verified on all three devices December 29.
The [first physical sweep](../MechaRAMS%20vision%20system/CAMERA_TURN_SWEEP.md)
showed camera-dependent Y disagreement at the far end. The owner prefers
early turns where practical and no additional vision-based rotation cap.
Camera health remains diagnostic only. Review any changes to camera acceptance,
fusion, driving or the survey with the owner.

## How much does each camera count?

```text
Wheels + Pigeon ────────────────────────────► CTRE ─► Robot center
                                              ▲
PhotonVision ─► existing per-camera checks ────┘  individual submissions
                         │
                         └─► copies + wheel/gyro history ─► Stage 1 logs and health
```

For the trial's distance model, let d be average tag distance in meters, N the
number of tags used and C the camera multiplier. The [policy](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/VisionPolicy.java)
supplies **standard deviations** to CTRE. Smaller values give stronger corrections.

- XY uses σ = 0.06 × (d/N)² × C meters. All four C values are 1. Equal settings
  still allow different weights as distance and visible tags change.
- Eligible MultiTag heading uses 0.08 × (d/N)² × angular factor radians.
  Single-tag heading gets infinite uncertainty. The [current settings](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java)
  leave heading to the Pigeon while enabled. Disabled MultiTag and manual seeding
  remain available.
- Existing checks cover invalid data, field bounds, height, distance and
  single-tag ambiguity. A plausible wrong pose can still pass. High rotation
  speed and disagreement with other cameras do not automatically reject it.
  See the [research backlog](vision-backlog.md).

The robot submits at most one newest accepted pose from each camera in slot
order **03, 02, 10, 01**, preserving capture time and converting to CTRE's clock.
There is no global timestamp sort. The earlier **Vision center** readout averages
recent camera positions without compensating for motion between exposures.

### Why submission order came up

In the Phoenix 6 26.3.0 desktop experiment, a stationary one-axis correction
behaved like `x ← x + K × (cameraX − x)` with `K ≈ 0.10 / (0.10 + σ)` in meters.
The 0.10 is an empirical model parameter for this setup. It gives no measured
wheel accuracy or guarantee about other Phoenix configurations.

At 2 m with two tags, σ = 0.06 m and K = 0.625. With four sequential equal-time
corrections, the original estimate retains (1 − K)⁴ ≈ 1.98%. Each subsequent
correction multiplies the earlier contributions by another (1 − K). Starting at
3 m, observations of 2.7, 2.9, 3.1 and 3.3 m give 3.1923 m. Reversing them gives
2.8077 m. This illustrates why equal trust can still give the last observation
more influence. Late, older frames involve estimator history. The example
cannot predict their effect on a moving robot.

## What Stage 1 measures

The [comparison](../MechaRAMS%20vision%20system/VISION_STAGE1.md) runs on the robot
after the scheduler. For each new batch, it advances the camera positions to
the newest eligible exposure using the displacement from private wheel and
gyro history. It never feeds this result back to CTRE.

1. Normalize 1/σ² across contributors to obtain weights a.
2. Average aligned XY using those weights. **Option B** reports Σ(a × σ).
   Equal σ stays unchanged even with four cameras. Shared survey and tag errors
   make an independence assumption risky. The comparison does not estimate
   interpolation error.
3. For the separate dashboard comparison, recent peers can be reused for
   250 ms. Each camera gets fresh votes only for distinct observations.
   An isolated camera is omitted from the shared deviation reference only.
   A 400 mm shift of 01 with three identical peers gives **0, 0, 0, 400 mm**.
   The earlier 133 mm was the shifted reading divided among three peers when
   evaluating a good camera. Two cameras can establish only a pair distance.

One bad reading cannot establish mount damage. The [health windows](../MechaRAMS%20vision%20system/VISION_STAGE1.md#experimental-thresholds)
track persistence and recovery separately for XY and each angular axis.
Even **INSPECT** leaves live fusion unchanged. Check other viewpoints and
tag groups to distinguish a displaced camera from shared survey or gyro error.

The [desktop results](validation.md) leave roboRIO timing and CPU cost open.
Measure the full loop and Stage 1 on hardware before deciding whether to
offload work. Replacing individual corrections with one combined submission
would need a separate decision on timing, late arrivals and uncertainty.

## What would establish better mounting accuracy?

The single surveyed stop gave 60 mm fused and 67 mm camera-only position
errors. Neither result identifies an individual mount error. The 20 mm goal
remains unverified. Keep three measurements separate.

| Question | Evidence needed |
| --- | --- |
| Are image rays calibrated? | Lens intrinsics at the actual resolution, focus and camera settings. |
| Where is each camera on the chassis? | Surveyed bare-frame corners and headings, varied views, fitted XYZ and roll/pitch/yaw, then independent validation. |
| Has a camera shifted since a known-good setup? | Fresh MultiTag angles and synchronized Pigeon history. Health currently displays RAW differences. The old static records lack this history. |

A well-spaced third tag can add four corners and elevation diversity. All tags
in one image still share the same robot placement error. See the
[proposed counts, tag heights and healthy reference procedure](../MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md).
The 14-tag layout adds two low tags on the +X boundary. A distant camera
may frame several pairs, though the projected edges shrink. Check the
[predicted views](../MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md#two-visibility-predictions-for-the-next-visit)
against the actual feed. Count distinct placements per camera. No reduction
in required placements has been demonstrated. Preserve the original session
and keep baselines and provisional transforms unchanged.
