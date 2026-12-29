# Continue Team 999 vision testing on another laptop

Use branch **`codex/vision-two-orange-pis-four-cameras`** of [FRC999/2027Prototyping](https://github.com/FRC999/2027Prototyping/tree/codex/vision-two-orange-pis-four-cameras).
Open the repository root in Codex. This handover covers the end of December 29, 2026.

## Paste this into the next chat

> Resume Team 999 on codex/vision-two-orange-pis-four-cameras. Check Git status, branch
> and remote. Fetch origin and fast-forward a clean checkout. Preserve local edits.
> Read CONTINUE.md, VisionTestingAndCalibration/AGENTS.md, the latest entries in
> MechaRAMS vision system/SESSION_STATE.md, CAMERA_TURN_SWEEP.md, and okf/resume.md.
> Use the 18-record December 29 working session and replay the first physical sweep
> from the bundled log extract. Explain why leg 21 stopped at the far endpoint
> and investigate the Y disagreement between cameras 02 and 10. Separate measured
> evidence from hypotheses. Propose the next single check and its purpose.
> Keep the robot disabled. Do not move, redeploy, change tuning or alter camera
> trust without fresh approval. No additional camera-based rotation cap in
> autonomous or Teleop. Favor finishing the turn early where practical.

## Where to pick up

- The deployed robot code is **`fb90ab4`**. The 14-tag field was verified on the
  roboRIO and both Orange Pis. The four camera mounts in code remain provisional.
  The 2 cm physical localization goal is unverified. No new offsets were installed.
- **First step on a different PC** — replay the [sweep evidence](MechaRAMS%20vision%20system/evidence/turn-sweep-20261229/README.md)
  offline. The [test report](MechaRAMS%20vision%20system/CAMERA_TURN_SWEEP.md)
  explains the field setup and camera slots. Only desktop simulation completed
  all 31 legs. The physical test completed 20 and timed out on the outbound
  120°/s pass. The return and higher rates are untested on the robot.
- **At the field** — first verify actual robot position and disabled state.
  The last physical run stopped near sweep endpoint B, target center
  (4.900, 2.500) m at +30°. This is distinct from the earlier static placement B.
  At timeout the estimated position error was 5.515 cm, mainly Y, with yaw
  error 0.291°. The last 0.60 s showed median accepted Y of 2.606 m on camera 02
  versus 2.398 m on 10. If the robot has not moved, measure a bare-frame corner
  and heading there. An independent measurement can distinguish actual drift
  from camera disagreement. Record the corner name, X/Y in meters and heading.
  If it has moved, do not treat a new reading as ground truth for the old stop.
- The last check showed **Camera turn sweep** still selected, with DS disabled.
  Return the chooser to **No Auto** before other work. Do not start the sweep
  at B. Its required starting area is near (1.069, 1.0865) m at −28.77°.
  The disabled close-and-start-new log action coincided with a program restart.
  Cause unknown. Preserve active files when collecting logs.
- **Rotation decision** — no extra 20°/s or 25°/s vision cap. For future planning,
  favor turning early while translating when practical, with a straight final
  approach for tag recovery. This is a preference, not a new controller.
  Existing limits remain 360°/s manual maximum, percentage of 360°/s on Teleop
  Move, and 180°/s for the normal precision routine. The special sweep uses
  separate test rates. Camera health stays diagnostic and all four cameras
  participate. Review changes with the mentor first.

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

## Camera sessions

Use **Session log → Open session or WPILOG…** in the static camera widget.
The widget creates a local working copy. Keep the tracked snapshots intact.

**Open [Team999-Precision-14-tags-20261229.json](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-14-tags-20261229.json)**.
This is session `8a4930ca`, with 18 rows, 1,879 camera frames and 14 tags.
Validation-only rows are 3, 4, 5, 10 (V) and 16 (W). Row 9 repeats row 8
at the same pose. Retain both as recorded and avoid treating them as
independent physical placements. Rows 12–13 used FR at −90°, row 14 used RR
at 0°, row 15 used FL at +90°, row 17 used FR at 0°, and the last static
row 18 used FL (2.503, 1.285) m at 180°. The later driving tests moved the robot.
The laptop solver read all four cameras and completed 100 bootstrap samples
per camera. This checks replayability. Physical accuracy still needs validation.

The [single pre-reload capture](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-20261229-pre-reload.json)
was appended as row 15 of the original session on the laptop. Its first
14 rows exactly match the archived original. The new row is kept separately
because the old and new field definitions differ. It was taken before the
operator reloaded the working file. Keep it separate from fitting.

Historical references in [camera-calibration](MechaRAMS%20vision%20system/evidence/camera-calibration)
include the [original 14 records](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Original-14-records.json),
[10-tag](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-10-tags.json),
[12-tag](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-12-tags.json)
and [earlier 14-tag](MechaRAMS%20vision%20system/evidence/camera-calibration/Team999-Precision-14-tags.json)
eight-row sessions. The first eight rows in the current working session
carry the observations from original rows 7–14. Original row 12 was corrected
to +90° in the working session. Keep the unresolved FL versus RL interpretation
of original rows 1–6 at 180° separate from the current working file.

The [student sheet](MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.pdf)
and [placement plan](MechaRAMS%20vision%20system/CAMERA_PLACEMENTS_14.md)
describe the earlier static work. Check the actual logged tag IDs. The
printed sheet contains predictions. V, A–D, W, E and F have been visited.

## References

The [printable student PDF](MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.pdf)
and [online guide](MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.md)
contain all 12 lessons, including the proposed exclusion and recovery rules.
The [Word copy](MechaRAMS%20vision%20system/Four-Camera-Fusion-Worked-Examples.docx)
covers the first six lessons.

Read the [discussion and decision record](okf/discussion.md) and
[camera calibration proposals](MechaRAMS%20vision%20system/CAMERA_CALIBRATION_PROPOSALS.md).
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
