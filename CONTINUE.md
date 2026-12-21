# Continue Team 999 vision development

**Paste this into a new chat with the checkout open**

> Read CONTINUE.md and follow the Team 999 restart checklist on codex/2026-worlds-measured-chassis. Read the December 21 diagnostics and wireless floor card. Check for new floor logs and summarize measured speed, yaw, travel, stopping and unresolved physical measurements. Prioritize stationary localization next, then wait for me. Keep the existing offsets and all motion locks. Do not deploy, arm or enable.

## Team 999 measured chassis | 2026-12-21

**Current deployment**. Read the [diagnostic results](MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md) first.
Wireless FLOOR build verified on Team 999 via USB, disabled and IDLE.
**Hold all powered tests.** FLOOR 2 and 3 repeats completed. FLOOR 4 aborted
on front-left steering Talon FX 12 RotorFault1. Telemetry continued and
active fault cleared. Check the prior Anderson repair and steering assembly
with power isolated. No FLOOR 5 pending diagnosis. The [offline checklist](MechaRAMS%20vision%20system/Team999-Floor-Check.pdf)
covers Wi-Fi preflight, three lower speeds and optional gated 2 and 4 m/s.
On reconnect review all new WPILOGs, including logs before power cycles.
Keep full practice and vision locked. Physical forward verified on stands.
No routine laser repeat. Start with one-camera static localization after
straight-line review. The longer test lane does not change the surveyed map.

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
separate. The immediate priority is camera-independent drive validation.
See [session state](MechaRAMS%20vision%20system/SESSION_STATE.md) for the sequence.

### Current startup profile

[Driver practice](MechaRAMS%20vision%20system/DRIVER_PRACTICE.md) starts by default.
Use SmartDashboard Drive Mode in Teleoperated. Both real drive choices are
locked. Preserve the independent Test steering guard. In simulation set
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

## Current state at the December 20, 2026 handoff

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

What causes the idle stalls outside capture, and does scheduler timing
remain stable during retries on hardware? How can the team isolate power cycling from realignment
when checking the left modules? Separately, can the
[full-stick simulated sensor stop](okf/validation.md) be isolated? After
drive validation, boot the cloned Pi B in isolation, review ChArUco calibration at the
operating resolution and remeasure all four mount positions and angles.

1. Check for newer evidence since the [session notes](MechaRAMS%20vision%20system/SESSION_STATE.md).
   The [six-tag survey](MechaRAMS%20vision%20system/field-surveys/2026-12-20/practice-field.json)
   is a draft outside the deployment tree. X extends to 7.5 m at the tags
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
