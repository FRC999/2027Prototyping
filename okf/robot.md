---
type: Reference
title: 2026 chassis and static camera calibration
description: Measured drivetrain, survey, provisional camera directions and student inputs.
tags: [swerve, photonvision, calibration]
---

# Robot and field

The 2026 drivetrain update (`c12cca5`) uses 565 mm wheelbase, 567 mm track,
a centered 698.5 mm square frame and the average of two laser-aligned readings.
Joystick deadband is 5%. The original right bumper scales driving to 35%.
The [wheel widget](../MechaRAMS%20vision%20system/WHEEL_CALIBRATION.md) checks
12 devices and freezes 20-sample means in disabled Test.

The [survey expanded December 28](../VisionTestingAndCalibration/src/main/deploy/apriltags/practice-field.json)
covers 7.5 m × 5 m between tag planes. IDs are 17, 18, 19, 20, 21, 24, 25, 26, 27, 28, 29, 30, 31 and 32.
Use the [same field on both Pis](../MechaRAMS%20vision%20system/PHOTONVISION_FIELD_2026.md).

| Camera slot | Mount | Initial yaw | PhotonVision nickname | Operating resolution |
| --- | --- | ---: | --- | --- |
| 0 | Rear left | +162° | `Arducam_OV9281-999-03` | 1280 × 800 |
| 1 | Rear right | −162° | `Arducam_OV9281-999-02` | 1280 × 960 |
| 2 | Middle of left rail | +108° | `Arducam_OV9782_USB_10` | 1280 × 800 |
| 3 | Middle of right rail | −108° | `Arducam_OV9281-999-01` | 1280 × 800 |

The team identified the slots by nickname suffix. The left cameras use
`photonvision-left.local` and the right cameras use `photonvision-right.local`.
The team estimates 185 mm for the rear lens centers and 175 mm for the sides.
Confirm heights on the floor before using them as constraints.

All look about 18° upward (WPILib pitch −18°). These are starting estimates.
The December 27 trial uses provisional transforms for hardware and simulation.
See [deployment notes](../MechaRAMS%20vision%20system/ARCHITECTURE_AND_DEPLOYMENT.md).
Initial trust is equal.

[Static capture](../MechaRAMS%20vision%20system/STATIC_CAMERA_CALIBRATION.md)
uses one bare frame corner X/Y in meters and robot yaw 0°, +90°, −90° or 180°.
Heights and distance uncertainties use millimeters. Each camera independently
records up to 30 frames with any visible subset of the 14 tags. The laptop
solves the mounts and reports uncertainty. The capture path does not apply fits.
