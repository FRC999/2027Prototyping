# VisionTestingAndCalibration prototype

[Cross-laptop prompt](../CONTINUE.md) · [OKF bundle](../okf/index.md)
· [Field creator and all 11 test routes](../MechaRAMS%20vision%20system/tools/field-creator.html)

Java WPILib 2026, Phoenix 6 and four PhotonVision cameras on two Orange Pis.
The only current hardware target is the **2026 Team 999 Worlds chassis**.
Start with [driver practice and straight checks](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md).
Use the separate calibration-only profile for initial camera work, then
`codex/2026-worlds-measured-chassis` for [guarded post-calibration trials](../MechaRAMS%20vision%20system/POST_CALIBRATION.md).
The new profile has no legacy drive bindings. Hardware motion defaults to locked.

**Calibration day** — [Wheels and Test](../MechaRAMS%20vision%20system/START_HERE_2026.md)
→ [Field creator and both Pis](../MechaRAMS%20vision%20system/FIELD_AND_PHOTONVISION_2026.md)
→ [Four camera mounts](../MechaRAMS%20vision%20system/CAMERA_SURVEY_2026.md).
[Review and verification](../MechaRAMS%20vision%20system/REVIEW_2026.md).

The deploy field is `src/main/deploy/apriltags/practice-field.json`.
Replace its example with a surveyed layout. Real mounts in `Constants.VisionConstants.REAL_MOUNTS`
start empty. The manual profile excludes camera fusion, aim, SysId and autos.
Real drive approval and straight-check speed are unset. Test is steering only.
Competition mechanisms, Quest and Limelights are absent.

## Prior experiments and desktop comparisons

For the new optional follower, read the
[BLine laptop handoff](../MechaRAMS%20vision%20system/BLINE_LAPTOP_HANDOFF.md) and
[validation plan](../MechaRAMS%20vision%20system/BLINE_VALIDATION_TEST_PLAN.md).
Four BLine + Precision entries coexist with the original routes. The source is
compiled/tested/packaged; GUI and physical qualification remain pending.

- [Commissioning playbook](../MechaRAMS%20vision%20system/COMPETITION_CHASSIS_CALIBRATION_PLAYBOOK.md): what to calibrate and how to test it on a new chassis.
- [Functional algorithm handoffs](../MechaRAMS%20vision%20system/FUNCTIONAL_ALGORITHM_HANDOFFS.md): current IF/THEN driving rules.
- [Relative localization test card](../MechaRAMS%20vision%20system/RELATIVE_LOCALIZATION_TEST_CARD.md): reference capture, rear-frame measurements and evidence.
- [Camera mount manual](../MechaRAMS%20vision%20system/CAMERA_MOUNT_CALIBRATION_MANUAL.md): intrinsics versus mounting, six-axis measurements and validation.
- [Latest aiming baseline](../MechaRAMS%20vision%20system/AIMING_BASELINE_2026-10-05.md): dc76/dd6b, timeout versus success, next isolated experiment.
- [Session state](../MechaRAMS%20vision%20system/SESSION_STATE.md): detailed history and pending work.
- [Portable AdvantageScope layouts](../MechaRAMS%20vision%20system/advantage-scope-layouts/README.md): live/saved viewer configurations.

Current code still uses open-loop stationary aiming. The recommended closed-loop
aim change has not been implemented. Lens recalibration was planned but no result
was supplied. Do not assume a documented proposal is deployed, or copy prototype
geometry/gains onto another chassis without measurement.

The original October12 portability audit changed documentation/assets only.
The subsequent authorized BLine implementation includes locally verified code,
95 passing tests, coverage and packaging. The team performs simulator/physical
qualification and manual hardware deployment; no BLine deployment is claimed.
