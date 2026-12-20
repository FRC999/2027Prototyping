# 2027Prototyping | Team 999 MechaRAMS

[Team 999 chassis measurements](MechaRAMS%20vision%20system/CHASSIS_2026.md) supersede the original square pivot spacing in the workbook.

[Driver practice and straight checks](MechaRAMS%20vision%20system/DRIVER_PRACTICE.md)
are the default on this site branch. Both real drive modes remain locked.

**New laptop** · [Continuation prompt and open questions](CONTINUE.md) ·
[Google Open Knowledge Format bundle](okf/index.md) ·
[Initial calibration workbook](MechaRAMS%20vision%20system/CALIBRATION_WORKBOOK_2026.pdf)

On `codex/2026-worlds-measured-chassis`, open the local
[field creator](MechaRAMS%20vision%20system/tools/field-creator.html) to survey the start,
preview all 11 routes and export the reviewed robot plan. See page 12 of the trial packet.

**After calibration**, use `codex/2026-worlds-measured-chassis` for guarded
Teleop evaluations. [Student steps](MechaRAMS%20vision%20system/POST_CALIBRATION.md)
· [Printable packet](MechaRAMS%20vision%20system/POST_CALIBRATION.pdf)
· [Validation and limits](MechaRAMS%20vision%20system/TRIAL_EVIDENCE.md).
Real motion requires an approved course, calibrated robot and measured limits.

All new vision work uses the **2026 Worlds robot**, four PhotonVision cameras
and two Orange Pis. The calibration build has no Quest or Limelight dependency.
For initial calibration use `codex/2026-worlds-four-camera`. Do not deploy the historical example field
as a measured layout or enter camera values from a previous robot.

## Start here on calibration day

1. [Prepare the robot, straighten the wheels and check steering](MechaRAMS%20vision%20system/START_HERE_2026.md)
2. [Survey the field, export the JSON and configure both Pis](MechaRAMS%20vision%20system/FIELD_AND_PHOTONVISION_2026.md)
   with the offline [field creator](MechaRAMS%20vision%20system/tools/field-creator.html). Open the local file in a browser.
3. [Measure each camera and verify all six mount coordinates](MechaRAMS%20vision%20system/CAMERA_SURVEY_2026.md)
4. [Record sheet](MechaRAMS%20vision%20system/CALIBRATION_SHEET_2026.md) · [Team comparison and code review](MechaRAMS%20vision%20system/REVIEW_2026.md)

The real robot starts in **calibration only**. Unmeasured cameras can collect
survey data but cannot affect the robot estimate. Normal driving, SysId, aiming
and legacy autos remain available in desktop simulation. Requalify the field,
limits, gains and camera transforms before enabling motion beyond the steering check.

## Project and prior evidence

- [Robot project](VisionTestingAndCalibration/README.md)
- [Research and algorithms](MechaRAMS%20vision%20system/README.md)
- [6328 vision and power study](6328-2026-Conceptual-Research/README.md)
- [Earlier BLine experiments](MechaRAMS%20vision%20system/BLINE_LAPTOP_HANDOFF.md)

The earlier chassis is retired. Its logs, measurements and experiments remain as
historical evidence. Raw robot logs are stored separately from source control.
