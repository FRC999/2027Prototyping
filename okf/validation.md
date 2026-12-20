---
type: Evidence
title: Desktop verification and unresolved checks
description: Lists reproducible checks for the reviewed plan implementation and the limits of this evidence.
tags: [testing, simulation, localization]
---

# Validation at implementation 7925be6

The Gradle build, 112 JUnit tests, JaCoCo gate and JAR passed. The browser
and Java independently checked all targets and first blockers against
`VisionTestingAndCalibration/src/test/resources/preview.json`. For the offline
browser test run these PowerShell commands from the checkout root with Node
and npm installed. This keeps test dependencies outside the repository.

```powershell
$deps = Join-Path $env:TEMP 'frc999-browser-test'
npm install --prefix "$deps" playwright
$env:NODE_PATH = Join-Path $deps 'node_modules'
& "$deps/node_modules/.bin/playwright.cmd" install chromium
node "MechaRAMS vision system/tools/field-creator.test.cjs"
```

Use [the harness instructions](https://github.com/FRC999/2027Prototyping/blob/codex/localization-health-trajectories/MechaRAMS%20vision%20system/TRIAL_EVIDENCE.md) with the robot disconnected.
At 0° the two-box Crossbar demo blocked FORWARD and allowed REVERSE. At +90°
it blocked RIGHT. The normal demo completed FOLLOW_FORWARD and SQUARE_LEFT.
Suppressing tags aborted FORWARD. One clear FORWARD timed out despite healthy
localization, then three repeats completed. Inspect trial targets and outputs,
controller finish conditions, localization timestamps and loop timing on repeats.
A transient sensor fault appeared after one follower completion. Do not widen
limits based on these screens.

No real hardware deployment, braking test or field accuracy measurement was
performed. Obtain [calibration records](robot.md) and independently verify
[the field plan](plans.md). Return to [the restart checklist](resume.md).
