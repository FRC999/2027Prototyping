# Continue Team 999 vision testing on another laptop

## December 29 — camera turn sweep

Read the [one-run test plan](MechaRAMS%20vision%20system/CAMERA_TURN_SWEEP.md)
and the latest session state before continuing. The student worksheet and the
earlier instruction to start at V below are historical for this experiment.
The first physical run stopped at B on leg 21. The measured outcome
is in the test plan. Check camera-dependent Y disagreement before another
run and use the measured rate data to plan rotation on long moves. Keep manual
driving, pivots and normal Teleop Move unchanged. Do not assume a 25 deg/s cap.
The active trial chooser defaults to No Auto. Never enable remotely.

Active branch **`codex/vision-two-orange-pis-four-cameras`**. Open the repository root
in Codex so the robot project and research notes are both visible.

## Paste this into the next chat

> Resume Team 999's 2026 two-Orange-Pi, four-camera vision work. Check Git status,
> branch and remote first. On a clean checkout of codex/vision-two-orange-pis-four-cameras
> pull with --ff-only. If the branch differs or local edits conflict, report that
> before changing anything. Read CONTINUE.md, VisionTestingAndCalibration/AGENTS.md,
> okf/index.md, okf/discussion.md and okf/validation.md. In MechaRAMS vision system,
> read the newest SESSION_STATE.md entries, CAMERA_CALIBRATION_PROPOSALS.md,
> VISION_STAGE1.md, STATIC_CAMERA_CALIBRATION.md and PHOTONVISION_FIELD_2026.md.
> Check for newer commits. Our priority is reducing physical camera offset errors.
> The original 14 records and the 14-tag working session are different files.
> The 14-tag map was verified on all three devices December 29.
> Check the latest state before capture. In MechaRAMS vision system, open CAMERA_PLACEMENTS_14.md and
> CAMERA_PLACEMENTS_14.pdf. Point me to the printable student sheet first.
> Review V and A–D before capture. The tag lists are predictions. Keep the
> unresolved 180° corner on original rows 1–6 separate from the working session.
> Tell me what was implemented, what was tested only in simulation and what remains
> to measure. Start by proposing one next step for my review. Do not change code,
> deploy or configure hardware until I approve that step. Preserve driving behavior,
> live localization, camera trust and participation. Stage 1 is diagnostic only.
> Never infer approval for stops, interlocks, speed limits, extra checks or changes
> to control behavior. Ask about unknown measurements. Keep hardcoded robot values
> in Constants.java. Keep approved work in regular commits on this branch and update
> the handoff when the state changes.

## Get the correct branch

From a parent directory on a new Windows laptop, run in PowerShell.

```powershell
git clone --single-branch --branch codex/vision-two-orange-pis-four-cameras https://github.com/FRC999/2027Prototyping.git
Set-Location .\2027Prototyping
git status -sb
git log -1 --oneline
```

For an existing copy, check `git status -sb` first. On the correct, clean branch
use `git pull --ff-only`. A default checkout of `main` has different history.
The [October handoff](MechaRAMS%20vision%20system/RESEARCH_HANDOFF.md) and
BLine notes are historical. The measured-chassis and trajectory branches are separate.
This branch starts from `67d4dfbfd324eac7b93896b434facbb64842bac1`.

## Restore the tools

Install WPILib 2026 and 64-bit Python 3.13. Close SmartDashboard. From the repository
root, run once per Windows account with internet available for Python dependencies.

```powershell
Set-Location .\VisionTestingAndCalibration
.\tools\teleop-goal\Install-TeleopGoal.ps1
.\tools\wheel-calibration\Install-WheelCalibration.ps1
.\tools\camera-calibration\Install-StaticCamera.ps1
```

Open this project folder in WPILib VS Code. For offline review, run
`.\tools\camera-calibration\Open-StaticCamera.ps1` from this same folder.
For live setup, follow the [wheel widget guide](MechaRAMS%20vision%20system/WHEEL_CALIBRATION.md)
and [static camera guide](MechaRAMS%20vision%20system/STATIC_CAMERA_CALIBRATION.md).
Reinstall after widget or solver updates.

Git carries the source, installers, survey, guides, tests and four calibration
sessions. Windows extensions and Python environments are installed per account.
Use **Session log → Open session or WPILOG…** to open the matching file from
`MechaRAMS vision system/evidence/camera-calibration`. The widget creates a local
working copy. Keep the tracked files as reference snapshots.

- [Ten-tag session](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-10-tags.json)
  archives the earlier ten-tag setup.
- [Twelve-tag session](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-12-tags.json)
  archives the intermediate setup from the other laptop.
- [Fourteen-tag session](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-14-tags.json)
  matches the verified hardware. Open it for the next capture.
  The capture laptop solver includes the 17/28 pair check.
- [Original 14 records](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Original-14-records.json)
  preserve the raw entries. Use these to review the corner and heading history.

All three working sessions retain eight placements with rows 3–5 reserved
for validation. Extending the map left the solver results unchanged. Keep
the originals intact. Each session needs a consistent field definition.

## Where to pick up

**December 28 handover.** Commit `aff9d00` adds 17 and 28 to the 12-tag checkout.
All 14 rows agree with the team's table at millimeter precision. The last
verified ten-tag hardware is missing 25, 26, 17 and 28. No device was updated
during this step. The robot build, 122 Java tests, JaCoCo and five Python
tests passed. The working session matches the desktop robot panel.

1. **Before the field session**, print the [student field sheet](MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.pdf)
   from `bc5fae8` double-sided on US Letter, flipping on the long edge.
   Page 1 has the sketch, headings and target corner coordinates. Page 2
   has predicted IDs for all four cameras and a blank capture log.
   The [placement plan](MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.md)
   and [field sketch](MechaRAMS%20vision%20system/camera-placements-14.png)
   from `b356889` supersede the two earlier illustrative views.
2. **December 29 deployment** verified all 14 poses on both Pis and the
   roboRIO in Test Disabled. Check four live feeds before capture. The last
   measurement was front left (3.030, 4.042) m at +90°.
3. **At the field**, open the [14-tag working copy](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-14-tags.json)
   on the laptop. Retain the earlier data. Enter the actual measured corner
   in meters at each stop. Repeat row 4 at V with front right and **Validation only**
   checked. Switch to front left and clear **Validation only** for A–D.
   E and F are backup fits. Check **Validation only** for W if camera 10
   needs an independent view. It missed V last time.
   Existing fit counts for 03, 02, 10 and 01 are 4, 5, 2 and 5. Four more
   usable stops each can reach the interval checkpoint. Review the old data
   for 10, check independent errors and save the calibration to the log.
4. Keep the mentor's camera-order question open for fresh logs. For large
   deviations, report camera, IDs, range, timestamp and comparison reference
   alongside the measured pose spread. Avoid inferring a mount error from
   a single disagreement. No change to fusion or camera inclusion was made.

The [printable student PDF](MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.pdf)
and [online guide](MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.md)
contain all 12 lessons, including the proposed exclusion and recovery rules.
The [Word copy](MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.docx)
covers the first six lessons.

Read the [discussion and decision record](okf/discussion.md) and
[camera calibration proposals](MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md).
For records 1–6, the entered front-left corner and the trial's rear-left
interpretation at 180° differ by one frame length (698.5 mm). Seek independent
evidence of the measured corner before counting camera 10's placements.
Keep record 9 separate from fitting. If the original data or corner evidence
is unavailable, report that gap and discuss new placements with the owner.
The ten-tag layout with 18 and 27 was verified on the roboRIO and both Pis
December 28 in Test Disabled. The working records correspond
to original records 7–14. Original record 12 was saved at −90° and corrected
to +90° in working row 6 based on the team's confirmation. Rows 4–5 used
front right at −90°. Rows 6–8 used front left at +90°.

Next check is a validation repeat of row 4. Secure
21 and 24 flat and verify their printed centers at Z = 1.222 m. In Test
Disabled, use front right near (3.599, 1.349) m at −90°, enter the measured
coordinates and select Validation only. Compare the rear cameras against
the earlier 12–19 cm Y discrepancy. The 2 cm target remains unverified.

Read the [camera health guide](MechaRAMS%20vision%20system/VISION_STAGE1.md#camera-health).
The latest diagnostics run in RAW mode because per-camera healthy offsets
are unknown. Open decisions for the owner before further changes

- How should known-good offsets be established for each camera?
- Keep the experimental 3° warning at one second with 10 fresh MultiTag
  samples and 80% per axis, or revise after reviewing real logs?

[Stage 1 camera comparison](MechaRAMS%20vision%20system/VISION_STAGE1.md)
was deployed December 28. Timing, CPU and camera agreement on the expanded
field remain to be measured. Keep CTRE fusion and driving unchanged.
There is no permission to isolate or disable a camera.

For the Teleop move panel, see the [controls](MechaRAMS%20vision%20system/ROBOT_CONTROLS.md).
Verify the field pose and clear travel space before requesting any physical move.

On December 23 the corrected survey matched the live roboRIO and both Pis.
All four [camera slots](okf/robot.md) had lens calibrations at their operating
resolutions. The December 27 build uses provisional mounts for the localization
trial. Before a new static session,
check available log storage, confirm the printed tag sizes and verify the live
feeds in disabled Test. See the [current evidence](okf/validation.md).
Compare independent validation results before proposing any production changes.

See the [portable knowledge bundle](okf/index.md) and [session history](MechaRAMS%20vision%20system/SESSION_STATE.md).
