# Directory Update Log

## 2026-12-21

- Preserved source snapshot `3fe0ee5`, updated the [restart prompt](../CONTINUE.md)
  and saved [Teleop events](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/teleop-events.csv).
  Final operator report and earlier hardware evidence are recorded separately.

- [Normal Teleop](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md) supersedes
  REPOSITION. Back-left CAN 16 RotorFault1 stopped the prior run.

- [REPOSITION](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md) deployed disabled.
  [Eight-tag survey](../MechaRAMS%20vision%20system/field-surveys/2026-12-21/practice-field.json)
  packaged for A capture. First joystick attempt blocked by center drift.

- Recorded [FLOOR 4 abort and CAN ID 12 evidence](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md).
  Hold powered tests pending inspection.

- Saved [operator floor marks](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md)
  through FLOOR 3. FLOOR 4 blocked pending review.

- Deployed [wireless floor profiles](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md)
  and saved a [printable offline guide](../MechaRAMS%20vision%20system/Team999-Floor-Check.pdf).
  Wi-Fi preflight and physical trials pending.

- Deployed [Drive Motor Check](../MechaRAMS%20vision%20system/START_HERE_2026.md#5-drive-motor-check-on-blocks).
  [First motor pulse](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md)
  verified matched speeds and automatic cutoff. The second confirmed
  physical direction and recorded TIMEOUT again. All three disabled taps
  and releases registered. Operator confirmed holding through cutoff.
  Plan straight-line checks including early stop. Real Teleop locked.

- Recorded [steering timeout and four wheel readings](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md).
  Check physical alignment next.

- Recorded [hands-off READY](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md)
  through disable and the Phoenix recording gap. Steering remains untested.

- Added the [power-only comparison](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/power-cycle.csv)
  and identified the disabled Xbox port check as next.

- Recorded [timing diagnostics and hardware captures](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/DIAGNOSTICS.md)
  on deployed `5dc03bc`. Added [Phoenix signal observations](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/phoenix-signal-intervals.csv).
  Keep calibration disabled for the power-only comparison.

- Verified deployment of `23ede59` and recorded the [disabled idle baseline](../MechaRAMS%20vision%20system/wheel-checks/2026-12-20/TIMING.md).
  Added the [two capture traces](../MechaRAMS%20vision%20system/wheel-checks/2026-12-21/timing.csv).
  No powered motion or offset changes.

- Matched [Driver Station errors](../MechaRAMS%20vision%20system/wheel-checks/2026-12-20/TIMING.md)
  with disabled capture timing. Three CANcoder configuration reads needed
  retries. The slowdown preceded capture 3. `23ede59` separates these reads
  from the scheduler. Recorded desktop fault tests and the live idle baseline.

## 2026-12-20

- Recorded [disabled wheel captures and timing](../MechaRAMS%20vision%20system/wheel-checks/2026-12-20/README.md)
  from deployed `63a8056`. Added the six-tag draft, Pi B status and the
  [cross-laptop restart](../CONTINUE.md). Offsets and motion locks unchanged.

- Added [driver practice and straight checks](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md)
  at `422f6d3`. See [desktop evidence and unresolved sensor stop](validation.md).

- Team 999 remeasured the Worlds chassis. Geometry commit `f5db4c9` updates the
  [drivetrain dimensions](robot.md) on `codex/2026-worlds-measured-chassis`.
  All 113 tests, coverage, JAR and offline creator checks passed. No hardware run.

- Created the [cross-laptop handoff](resume.md) for the localization trial branch.
- Recorded [calibration state](robot.md) from the 2026 baseline and the [reviewed v2 plan](plans.md) at `7925be6`.
- Preserved [desktop results and unresolved timing questions](validation.md).
