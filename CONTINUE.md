# Continue Team 999 vision development

**Paste this into a new chat with the checkout open**

> Read CONTINUE.md at the root of FRC999/2027Prototyping on codex/2026-worlds-measured-chassis. Follow the Team 999 restart checklist. Preserve the mentor's manual Teleop changes in 3fe0ee5 and the existing wheel offsets. Review the December 21 diagnostics and eight-tag survey. Summarize the actual HEAD, evidence, open drive issues and next step for one-camera static localization, then wait for me. Keep hardware disabled. Do not edit, deploy, arm or enable.

## Team 999 measured chassis | 2026-12-21 | Final handoff

**Start here on another computer.** [Clone or update the branch](#get-the-right-branch-on-a-different-laptop)
and follow the [restart checklist](#restart-checklist-for-the-assistant).
The last robot source commit is [3fe0ee5](https://github.com/FRC999/2027Prototyping/commit/3fe0ee5e1b1e855de606e52dbcfe40cd9c4687ca).
Later handoff commits document this snapshot.

**Preserve the manual edits.** The mentor reported the robot driving as intended.
The snapshot bypasses software fault and watchdog stops in PracticeStation.java
and TeleopOutput.java. Earlier safety descriptions and passing tests apply to
earlier revisions. Final deployment identity and stopping behavior were not
independently verified. Keep the robot disabled during handoff.

- The saved controls use robot-relative cubic Xbox 0 input. Left stick drives,
  right X turns. Limits are 2 m/s and 45 degrees/s with a 5% deadband.
  The code retains 80 A drive and 40 A steering. No chooser or bumper hold.
- Read [diagnostics](MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md)
  and [Teleop event samples](MechaRAMS%20vision%20system/wheel-checks/2026-12-21/teleop-events.csv).
  Steering RotorFault1 recurred across CAN 12, 14 and 16. Its cause and the
  timing stalls remain open. The last captured log predates the final edits.
- Next priority is **stationary localization**. Start with the original Pi
  and one camera, leaving the clone offline until network identities differ.
  Use the [eight-tag map](MechaRAMS%20vision%20system/field-surveys/2026-12-21/field.png)
  and [survey JSON](MechaRAMS%20vision%20system/field-surveys/2026-12-21/practice-field.json).
  Verify intrinsics at operating resolution, then estimate mounts from known
  frame corners and headings. Reserve another pose to verify accuracy.
  See [session state](MechaRAMS%20vision%20system/SESSION_STATE.md).
  Real mounts and localization remain unverified. Keep fusion off.

### Earlier December 21 evidence

[Timing investigation and desktop fix](MechaRAMS%20vision%20system/wheel-checks/2026-12-20/TIMING.md) pairs
the 861.406 ms cycle with a failed front-left CANcoder 21 configuration
read. `23ede59` moves configuration reads off the scheduler. All 121 tests,
coverage and disabled simulation passed. Team 999 deployed that build and
verified its hash. With Wheel Zero idle, 39 of 1,471 cycles exceeded 20 ms
in a 30-second window after startup. On December 21 the first capture peaked
at 112.617 ms, the untouched repeat at 17.270 ms. A later idle cycle reached
145.265 ms. A quiet interval also reached 131.742 ms. Investigate bus
status and robot-loop timing together. Hold powered steering.

**December 20 checkpoint** — The drive JAR from `63a8056` was deployed and verified.
All four wheel captures ran disabled on blocks. The last observed robot profile
was `2026 MANUAL DRIVE`. Keep the existing offsets. Begin with the
[wheel record and timing analysis](MechaRAMS%20vision%20system/wheel-checks/2026-12-20/README.md)
and its two CSVs. No robot connection is needed. The 861 ms pause on capture
3 did not recur on capture 4, but shorter overruns persisted. No powered
steering or drive validation has occurred. The older workbook and calibration
guide refer to a different branch and startup profile. Stay on this branch.

Use this site branch for the [remeasured chassis](MechaRAMS%20vision%20system/CHASSIS_2026.md).
It extends the locked trial profile at `9a837c8`. Geometry commit `f5db4c9` replaces
the old square spacing. The original calibration-only and trial branches, and
the printed workbook, predate the measurement. Keep their historical values
separate. The next priority is stationary camera localization.
See [session state](MechaRAMS%20vision%20system/SESSION_STATE.md) for the sequence.

### Current startup profile

[Driver practice](MechaRAMS%20vision%20system/DRIVER_PRACTICE.md) starts by default.
Use Teleoperated with the sticks centered. No SmartDashboard selection. Preserve the independent Test steering guard. In simulation set
`$env:FRC999_TRIAL_SIM = '1'` for the older vision trials. The printed trial
packet assumes that profile. Check [desktop evidence](okf/validation.md) for
the intermittent full-stick simulated sensor stop before hardware review.

## Get the right branch on a different laptop

Use Git with access to FRC999. In a new parent folder run these commands.

```powershell
git clone --branch codex/2026-worlds-measured-chassis https://github.com/FRC999/2027Prototyping.git
Set-Location 2027Prototyping
git status -sb
git log -1 --oneline
```

For an existing clone first run `git status -sb`. Preserve changes, including local
site data, before changing branches. On a clean checkout run `git fetch origin`,
`git switch codex/2026-worlds-measured-chassis` and `git pull --ff-only`.
Stop on divergence. A ZIP has no Git history. Check the branch selector if this
file is absent. Open the repository root in your assistant and the
`VisionTestingAndCalibration` subfolder in **WPILib VS Code 2026**.

## Restart checklist for the assistant

1. Check `git remote -v`, `git status -sb` and `git log -4 --oneline`. Verify the
   branch above or an explicitly identified team site branch. On the clean trial
   branch pull with `git pull --ff-only` before editing. Report the actual HEAD.
   Do not discard changes or reset to an older revision listed here.
2. Read [the project rules](VisionTestingAndCalibration/AGENTS.md),
   [OKF index](okf/index.md), [session state](MechaRAMS%20vision%20system/SESSION_STATE.md),
   [research handoff](MechaRAMS%20vision%20system/RESEARCH_HANDOFF.md) and
   [2026 calibration](MechaRAMS%20vision%20system/START_HERE_2026.md).
   Use the newest dated sections and resolve historical machine paths from this checkout.
3. Inspect [student steps](MechaRAMS%20vision%20system/POST_CALIBRATION.md),
   [trial evidence](MechaRAMS%20vision%20system/TRIAL_EVIDENCE.md),
   [trial code](VisionTestingAndCalibration/src/main/java/frc/robot/trial)
   and [deploy files](VisionTestingAndCalibration/src/main/deploy/apriltags).
   Check for newer local site data. Confirm what was measured and what was simulated.
4. Report status and the relevant questions below. Never infer approvals from
   a previous chat. Keep drive, camera and survey parameters unchanged unless
   supplied or measured. No real deployment, enabling or field motion in this restart.

## Historical state at the December 20, 2026 handoff

| Revision | What it established |
|---|---|
| `1df6bae` on `codex/2026-worlds-four-camera` | Initial calibration, guarded Test steering and two Pis with four PhotonVision cameras |
| `5b3cacb` | Guarded Teleop trials and continuous localization checks |
| `e751554` | Robot-only restricted areas paired with the tag layout |
| `7925be6` | All 11 routes previewed and checked with a reviewed v2 start, heading, step, turn and map |
| `f5db4c9` | Remeasured steering pivot spacings in CTRE and PathPlanner |
| `422f6d3` | Camera-independent driver practice and separate straight check, both locked on hardware |
| `63a8056` | Deployed source for both disabled wheel-check sessions. The handoff adds evidence and documentation. |

All future work uses the 2026 Worlds chassis. The 2025 robot and older BLine
experiments are historical. See the [other teams and prototype review](MechaRAMS%20vision%20system/REVIEW_2026.md).
The site branch uses 567 mm track width and 565 mm wheelbase. Wheel radius is unverified.
It ships with synthetic demo files, empty real mounts, no approved digest,
`REAL_MOTION = null` and `REAL_LIMITS = null`. Disabled captures verified sensor readback only.
Preserve the locks. Simulator success cannot establish
physical accuracy or safe stopping distance.

## Reproduce the work without a robot

- Double-click [field-creator.html](MechaRAMS%20vision%20system/tools/field-creator.html)
  in the checkout. Open `practice-field.json` followed by `practice-areas.json`
  from `VisionTestingAndCalibration/src/main/deploy/apriltags`. Expect 11 clear
  demo routes. Follow page 11 in the [trial packet](MechaRAMS%20vision%20system/POST_CALIBRATION.pdf)
  for a six-route conflict. Page 12 covers the start survey. Page 13 is the record.
  Use the [34-page workbook](MechaRAMS%20vision%20system/CALIBRATION_WORKBOOK_2026.pdf)
  for initial calibration. The trial packet governs powered trajectories.
- Build with the WPILib 2026 JDK and Gradle wrapper. A new laptop may need
  network access for GradleRIO 2026.2.1 and vendor dependencies. Run from
  `VisionTestingAndCalibration`. Use the installed JDK location if different.

```powershell
$env:JAVA_HOME = 'C:\Users\Public\wpilib\2026\jdk'
.\gradlew.bat compileJava test jacocoTestCoverageVerification jar
```

- See [validation](okf/validation.md) for browser checks and simulator diagnostics.
  Run the desktop harness with the robot disconnected. At the earlier trial checkpoint 112 tests and
  coverage passed. One clear FORWARD attempt timed out, then three completed.
  The cause is open. Reproduce with logs before changing PID or deadlines.
- Rebuild the trial PDF on Windows with Python 3, ReportLab and the standard
  Calibri, Segoe UI and Consolas fonts using
  `python "MechaRAMS vision system/tools/build-post-calibration.py"` from the root.

## Questions for the next session

Which camera and Pi identity are available first? Is the calibration valid
at the operating resolution? Do poses from the eight-tag field agree across
independently measured locations? Keep the steering and timing questions
separate from vision calibration. Defer autonomous trials.

1. Check for newer evidence since the [session notes](MechaRAMS%20vision%20system/SESSION_STATE.md).
   The [eight-tag survey](MechaRAMS%20vision%20system/field-surveys/2026-12-21/practice-field.json)
   is packaged separately for manual capture. X extends to 7.5 m at the tags
   but only 7 m is usable before allowing for robot clearance. The measured
   camera transforms, Pi identities and verified boundaries are pending.
2. Where are the final field boundaries, named element footprints including
   overhangs, center and front survey marks, chosen step and turn? Which route
   should be evaluated first after the walkthrough?
3. What measured stopping reserve, error budget, tracking corridor, start tolerances,
   motion limits and localization thresholds has the mentor approved? Keep motion
   locked while these remain unknown.
4. Can the intermittent simulated FORWARD timeout be reproduced with per-loop
   tracking and timing logs? Isolate it before tuning or claiming repeatability.

## Keep the next handoff portable

Update `SESSION_STATE.md` before and after substantial work, `AI_PROMPTS.md`,
the relevant guides, this file and [OKF history](okf/log.md) together. Preserve
the actual branch and evidence revision. Review and push authorized changes.
Verify the remote hash. Downloads, unsaved browser inputs, robot files, Pi settings,
ignored logs and unpushed branches do not transfer with Git. Record approved team
storage locations and run IDs with the site revision. Keep credentials out of Git.
