---
type: Playbook
title: Resume Team 999 development on another laptop
description: Load the active branch, project instructions, evidence and open questions without relying on chat history.
tags: [handoff, git, frc999]
---

# Resume development

Start with the [manual profile](../MechaRAMS%20vision%20system/DRIVER_PRACTICE.md) and [current evidence](validation.md) on the measured chassis branch.

Clone `https://github.com/FRC999/2027Prototyping.git` with
`--branch codex/2026-worlds-measured-chassis`. For a clean existing checkout
on that branch, run `git pull --ff-only`. Preserve local site changes. Use
[CONTINUE.md](https://github.com/FRC999/2027Prototyping/blob/codex/2026-worlds-measured-chassis/CONTINUE.md) for the full restart checklist and next questions.

> Read CONTINUE.md and follow the Team 999 restart checklist on codex/2026-worlds-measured-chassis. Read the December 21 timing investigation and four disabled wheel captures. Review deployed 23ede59, compare idle and capture timing where available, explain the remaining overruns and left-side alignment shift, then wait for me. Keep the existing offsets and all motion locks. Do not deploy, arm or enable.

Read the repository's `VisionTestingAndCalibration/AGENTS.md`, then the newest
sections of `SESSION_STATE.md` and `RESEARCH_HANDOFF.md` under `MechaRAMS vision system`.
The assistant can open these files offline. Use WPILib 2026 in the project subfolder.
The measured chassis checkpoint is `f5db4c9`. The earlier route preview evidence is at `7925be6`. Read [robot state](robot.md),
[plan semantics](plans.md) and [validation](validation.md) before changing behavior.

Check whether a site branch exists and ask for measured calibration, obstacle
surveys, reviewed motion and health limits and supporting logs. Keep hardware
locked until the mentor supplies evidence. Update this bundle and the human
handoff together. Never assume another laptop has local downloads or ignored logs.
