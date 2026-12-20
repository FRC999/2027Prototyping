# MechaRAMS Vision System — Localization & Trajectory Analysis

**Continue on another laptop** · [Restart prompt and open questions](../CONTINUE.md)
· [OKF bundle](../okf/index.md) · [Calibration workbook](CALIBRATION_WORKBOOK_2026.pdf)

The [offline field creator](tools/field-creator.html) now exports the surveyed
start, heading, step and turn with the v2 map. See pages 11–13 in the
[trial packet](POST_CALIBRATION.pdf) and [desktop evidence](TRIAL_EVIDENCE.md).
Use the current 2026 branch instructions ahead of older research below.

## Post-calibration branch for the 2026 Worlds chassis

Use [student instructions](POST_CALIBRATION.md) or the [printable guide](POST_CALIBRATION.pdf)
on `codex/localization-health-trajectories`. The shipped hardware profile is locked.
The calibration-only branch remains available separately. Earlier fixed courses below are historical.

Select Teleoperated while disabled, choose a Trial Route and take a stationary Trial Reference.
Require healthy localization and a verified course. Arm once while disabled, enable Teleop,
release both Xbox bumpers on port 0 and hold LB + RB together to run. Release either or
disable to stop. Never run a trajectory in Test. No Auto and no manual drive.

## Separate calibration branch

Start with [wheel zero and guarded Test](START_HERE_2026.md), then
[custom field and two Pis](FIELD_AND_PHOTONVISION_2026.md) and
[four camera surveys](CAMERA_SURVEY_2026.md). See [review and evidence](REVIEW_2026.md).
Use `codex/2026-worlds-four-camera`. All subsequent work uses this chassis.
The earlier robot, its measurements, controller experiments and deployment instructions
below are historical. The real build offers No Auto and calibration tools only.

---


Research and design notes for the 2027 vision/localization effort, produced from a
review of top FRC teams' public code (6328, 3467, 1768, 2910, 1678, 5687).

## Contents

**BLine original-laptop continuation:** [October12 desktop screening](BLINE_DESKTOP_SCREENING_2026-10-12.md)
records paired CTRE/PV runtime checks, retained stop ownership, failure cases and
remaining physical/performance limitations, with portable per-run JSON evidence.

**Latest laptop continuation:** [BLine handoff and next-assistant message](BLINE_LAPTOP_HANDOFF.md).
Pull the repository to obtain code, dependencies, guides and test plan together.

**October 12 algorithm maturity review:**
[BLine and position-based autos](BLINE_MATURITY_EVALUATION_2026-10-12.md) compares
the published library and 2056/2910 ideas with our tested finish/hold logic.
Four optional BLine + Precision entries are now implemented; see
[validation sequence](BLINE_VALIDATION_TEST_PLAN.md). Deployment and GUI/physical
qualification remain pending.

**Continue on another computer:** [Research handoff](RESEARCH_HANDOFF.md)
consolidates tested methods, results, current implementation, proposals and pending
validation. Start here before further research or tuning. The newest evidence is
the [A0 aiming baseline](AIMING_BASELINE_2026-10-05.md). Repository copies of the
[AdvantageScope layouts](advantage-scope-layouts/README.md) no longer depend on
the original PC's temp directory. Raw WPILOGs must be copied separately for replay.

**Earlier work plan:** [Generic commissioning tests](GENERIC_COMMISSIONING_NEXT_TESTS_2026-10-03.md)
— demonstrate transferable procedures instead of continuing route-specific tuning.
[Start here: relative localization test card](RELATIVE_LOCALIZATION_TEST_CARD.md)
— new start/point buttons, manual rear-frame offsets, and a separate AdvantageScope layout.
Absolute mount calibration is deferred until the next chassis' surveyed setup.
[Camera mounting manual](CAMERA_MOUNT_CALIBRATION_MANUAL.md) includes X/Y/Z,
roll/pitch/yaw verification, added-camera checks, a blank worksheet and offline calculator.

**Historical classroom restart:** [October 3 test card](CLASSROOM_TEST_CARD_2026-10-03.md)
— two measured H5 returns, one H4 comparison, exact capture/finalization steps.
That baseline is now complete: [H5 results](H5_CLASSROOM_BASELINE_2026-10-03.md)
and [H4 result](H4_DEB8_CLASSROOM_BASELINE_2026-10-03.md). No automatic repeat needed.

**Taking this work to a different chassis:**
[Competition chassis calibration playbook](COMPETITION_CHASSIS_CALIBRATION_PLAYBOOK.md)
— what to measure, which tests to use, what each result means, and which tools
still need to be added. The prototype teaches the process; its constants are not
competition-chassis calibration.

**New to the driving system? Start with [the visual team guide](ALGORITHM_DECISION_MAP.md).**
It includes colored decision trees, expandable plain-English explanations, and a guide to the
smaller mechanisms that prevent overshoot and jitter. Share that Markdown page directly on GitHub.

| File | What it is |
|------|------------|
| [LOCALIZATION_DECISION_MAP.md](LOCALIZATION_DECISION_MAP.md) | GitHub localization trees: camera pose construction, individual rejection gates, timing, weighting, fusion, and seed/jitter tools. |
| [localization-decision-map.html](localization-decision-map.html) | Interactive localization companion with 29 selectable boxes, branch navigation, and term definitions. |
| `VISIONTEST_CONFIGURATION_EXAMPLE.md` | Separate practice-field configuration reference. Its numerical coordinates and limits are not generic trajectory defaults. |
| `ALGORITHM_DECISION_MAP.md` | Color-coded GitHub decision tree showing the current autonomous sequence and yes/no branches. |
| `algorithm-decision-map.html` | Interactive local version of the decision tree. Click any box to open its explanation, affected behavior, terminology, and useful log signals. |
| `FUNCTIONAL_ALGORITHM_HANDOFFS.md` | Plain-English IF/THEN guide to the algorithms, who controls the drivetrain, and when control passes from PathPlanner to the final-pose controller. Maintain this whenever handoff logic or thresholds change. |
| `Localization-and-Trajectory-Precision-2027.docx` | **Main analysis.** Local vs. global localization, aiming (turret/boresight vs. global-pose), trajectory precision (time-based vs. position/settle end-controllers), Choreo vs. PathPlanner, and a concrete 2027 plan with code skeletons. |
| `Vision-Strategy-2027.docx` | High-level vision strategy + NE/CT team survey; PhotonVision decision. |
| `PhotonVision-Pilot-Guide.docx` | Step-by-step camera placement and pilot procedure. |
| `localization-gap-analysis-2026.md` | Root-cause analysis of the 2026 localization issues. |
| `research-log.md` | Running log of every repo checked and what was found (so re-audits don't redo work). |
| `claude-cli-prompts.md` | Prompts used to drive the CLI re-audits. |
| `reference-estimators/` | Annotated copies of other teams' estimator source for study (see walkthrough). |

## reference-estimators/ — third-party code, for reference only

These are **unmodified excerpts from other teams' public repositories**, kept here for
study alongside `README-walkthrough.md`. They are **not** part of the MechaRAMS build.
Original copyright and licenses belong to their authors:

- `6328/RobotState.java` — Littleton Robotics (FRC 6328), MIT-style license.
- `3467/*` — Windham Windup (FRC 3467) `posestimator` library, **GPLv3**.
- `5687/*` — The Outliers (FRC 5687).

If any of this is ever adapted into MechaRAMS code, follow each file's license
(in particular, GPLv3 for 3467) or reimplement the idea independently.
