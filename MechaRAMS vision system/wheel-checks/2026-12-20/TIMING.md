# Capture 3 | Timing investigation, December 21, 2026

**The 861.406 ms cycle was the first front-left CANcoder configuration
attempt.** Phoenix reported a missing or stale frame on ID 21. The robot
was already missing deadlines before the capture. The records identify the
failing operation but cannot tell how much of the pause was inside Phoenix
or why the frame was unavailable. Keep powered checks on hold.

## What the Driver Station recorded

The laptop's Driver Station events add evidence missing from the roboRIO
console. These are the three Phoenix `-1003` reports in the second session.
All say `CAN frame not received/too-stale` during `Refresh Config` on `can`.
The first session has none. DS event tags and WPILOG timestamps use different
origins. Match by boot, event order, trace text and command sequence.

| Capture | DS event tag | CANcoder | Inferred WPILOG cycle start (s) | Whole cycle (ms) |
|---|---|---|---:|---:|
| 3 | 23.993 | FL 21 | 19.778252 | 861.406 |
| 3 | 24.158 | BL 25 | 20.712449 | 23.726 |
| 4 | 01:54.390 | BR 27 | 110.943488 | 20.369 |

ID 21 and ID 27 include this call path, abbreviated from the DS stacks.
Driver Station omitted the ID 25 stack. The operation and ID are present.

```text
ErrorReportingJNI.reportStatusCode (Native Method)
ParentConfigurator.getConfigsPrivate (ParentConfigurator.java:116)
CANcoderConfigurator.refresh (CANcoderConfigurator.java:168)
WheelZeroCheck.execute (WheelZeroCheck.java:67)
SequentialCommandGroup.execute (SequentialCommandGroup.java:78)
WrapperCommand.execute (WrapperCommand.java:44)
CommandScheduler.run (CommandScheduler.java:294)
Robot.robotPeriodic (Robot.java:57)
```

At DS tag 23.996 the scheduler reported an overrun. At 24.046 WPILib
reported 778.506 ms in `robotPeriodic()` and 2.374 ms in
`SmartDashboard.updateValues()`. The same trace appears in the WPILOG
console at 19.778252 s. AdvantageKit logged 832.895 ms of user time and
28.511 ms of logging. GC recorded 65 ms overlapping the cycle. The next
timestamp came 866.137 ms later. These measurements overlap and should
not be added together. The nearby 40.476 and 59.193 ms command timings
belong to other cycles. There is no per-call stopwatch for this refresh.

## How the cycles line up

[RobotContainer](../../../VisionTestingAndCalibration/src/main/java/frc/robot/RobotContainer.java)
wraps the command in `beforeStarting`. The sequential group initializes
[WheelZeroCheck](../../../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/WheelZeroCheck.java)
on the READING row and first calls `execute` on the next scheduler pass.
Each pass checks one configuration in FL, FR, BL, BR order. Failure returns
immediately and retries that corner on a later pass. Then 20 distinct samples
per corner are required for REVIEW. All four runs completed disabled.

- Captures 1 and 2 each took the minimum 25 rows, including initialization.
- Capture 3 took 27. The first seven rows were initialization, FL failure,
  FL retry, FR, BL failure, BL retry, BR. Sampling started at 20.824639 s.
- Capture 4 took 26. BR failed on the fifth row and succeeded on retry.
  The counts leave no extra rows for another retry or delayed sample.

The deployed Phoenix code takes a lock, passes `0.010` seconds to native
`GetConfigs` and reports a failure through JNI before returning to the
scheduler. The requested timeout does not bound that entire Java path.
The records cannot split lock wait, native work, error reporting, other
scheduler work or time when the thread was not running.

## The slowdown began before the command

Count all raw WPILOG timestamps in the three seconds immediately before
READING. The [filtered timing CSV](timing.csv) omits ordinary background
cycles, so only the numerators and peaks can be recovered from it.

| Capture | Seconds since first periodic row | Prior cycles over 20 ms | Prior peak (ms) |
|---|---:|---:|---:|
| 1 | 135.808 | 1 / 149 | 28.065 |
| 2 | 209.580 | 1 / 149 | 20.831 |
| 3 | 6.759 | 41 / 53 | 272.889 |
| 4 | 98.067 | 0 / 150 | 15.527 |

Capture 3 initialization alone took 209.690 ms before any configuration
attempt. Early startup load is a plausible contributor. Later failures on
other modules cost much less. There was no recorded brownout or DS disconnect
during the captures. The Tuner preflight snapshot and roboRIO CAN counters
cannot establish CANivore conditions during the stall. This evidence does
not establish a defective encoder, wiring fault or incorrect offset.

## Live baseline with the original program, December 21

The team reported the robot supported on blocks. In the read-only snapshot
ending at 18:26:18 UTC the original deployed JAR still matched `63a8056`.
DS was attached and disabled, Wheel Zero stayed IDLE, Test stayed OFF and
the last reported maximum module speed was zero. No capture was requested.

In the same relative startup window (3.759 to 6.759 seconds after the first
periodic row), 46 of 94 cycles exceeded 20 ms, peaking at 171.216 ms. After
the first 15 seconds, 51 of 2,650 complete rows exceeded 20 ms, including
a 256.082 ms cycle at 60.868974 s with 246.177 ms user time and 0 ms GC.
The WPILib trace there reports 124.526 ms in robotPeriodic and 4.397 ms in
DriveSubsystem.periodic. Diagnostic SSH activity was present. This is an
observational baseline. Slow loops can occur without configuration reads.

Local snapshot in `C:\MechaRAMS\roboRIO-999-Backup-2026-12-21\disabled-baseline`
under `akit_26-12-21_18-25-15.wpilog`, SHA-256
`10ddb5d8ca4f396d11cff50d885df3745f45a55f8ba3a0d0c70d7be9c72cf1b4`.

## Desktop verification before deployment

Candidate source `23ede59`. The verified local JAR contains all 45 matching
Java sources and has SHA-256
`6987b46700b906c3f6a49a68e8a5d100ccc64a7b8b03c146611c1cc751d63b7c`.

[WheelConfigReader](../../../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/WheelConfigReader.java)
runs one read at a time on a dedicated worker. The scheduler polls without
waiting. Phoenix now uses its 26.3.0 default 100 ms configuration timeout
on that worker. The first desktop experiment with 10 ms still had four
consecutive BL failures after a simulated FL delay and stopped at CAN TIMEOUT.
The change preserves the four-attempt limit, five-second overall deadline,
configuration checks, sample freshness, 20 samples, review gate and motion
watchdogs. An abandoned read may finish. Its result cannot authorize Test
or enter a subsequent capture. No worker writes configuration or commands
motors. The historical row counts and source lines above apply to `63a8056`.

**Verification**

All 121 tests passed, including a held worker across 50
scheduler polls, stale result rejection, worker exceptions, retry limits,
direction, ID and offset checks. JaCoCo and JAR build passed. The
[desktop runner](../../tools/CalibrationDesktopValidation.java) now accepts
`--wheels-only` in the default profile. It requests two disabled captures.
Use the [desktop build and native library setup](../../REVIEW_2026.md)
with that flag after the class name and no trial simulation override.

| Local sim WPILOG suffix (Dec 21) | Scenario | Observed result |
|---|---|---|
| 13-24-38 | Unmodified candidate JAR | Two REVIEWs, peak full cycles 2.114 and 1.383 ms |
| 13-24-44 | First FL attempt delayed, then returned -1003 | Worker 862.111 ms, retry succeeded, 74 capture cycles peaked at 3.605 ms, repeat REVIEW |
| 13-25-02 | Cancel with a 1.2 s read pending | CANCELLED, immediate new request BUSY, late result discarded, two fresh REVIEWs |
| 13-25-09 | Six-second read | TIMEOUT after 5.021 s, immediate request BUSY, two fresh REVIEWs after worker drained |

The last three runs used a temporary simulator-only class override in the
build directory. It delayed the first worker call and returned a synthetic
error. These software checks do not reproduce CANivore or roboRIO
scheduling. All four logs stayed disabled. No injection is in the robot JAR.

## Deployed December 21 on Team 999

With mentor authorization, installed the verified `23ede59` JAR over USB.
Its SHA-256 on the roboRIO matched the tested candidate above. Preserved
the previous `63a8056` JAR as `.wheel-63a8056.rollback` in `/home/lvuser`
and in the laptop backup. Only the program JAR changed. The restart script
reported a missing console helper and an already exited process group.
A new Java PID, startup-complete message, dashboard reconnect and new
timing channels confirmed the restart. No deployment of other assets,
offset edits, steering arming or enabling occurred.

The robot was on blocks by team report. DS attached, disabled, Test OFF,
no brownout, all module speeds zero and Wheel Zero IDLE throughout the
baseline. Times below are relative to the first periodic sample at
5.702501 s, excluding robot initialization.

| Window | Cycles | Over 20 ms | Peak full cycle | Median |
|---|---:|---:|---:|---:|
| First 15 s | 645 | 81 | 514.614 ms | 11.259 ms |
| Next 30 s | 1,471 | 39 | 84.847 ms | 6.529 ms |

In the second window the peak scheduler time was 18.543 ms. This was
the same cycle as the 84.847 ms peak. Drive periodic accounted for
18.366 ms inside the scheduler. Logging peaked on a different cycle at
60.936 ms. Disabled overruns remain an open issue independent of capture.

Local snapshot under `C:\MechaRAMS\roboRIO-999-Backup-2026-12-21\wheel-checks`,
`baseline-akit_26-12-21_18-31-40.wpilog`, SHA-256
`5889adae4fd2e7a632d1a787dadd209ba9cfd30141a9551658646497af7ea087`.

A later idle window from 80.312035 to 110.312035 s in the same log (log clock)
showed 7 of 1,494 cycles over 20 ms, a 4.962 ms median and a 26.489 ms
peak. The scheduler took 1.099 ms on that peak and logging took 20.442 ms.
See the check1 snapshot and baseline.sha256 in the same local folder.

## December 21 disabled captures on 23ede59

The team reported no wheel adjustment or power cycle between the two
requests. Both reached REVIEW with DS disabled, Test OFF and no writes.
[All 58 cycles](../2026-12-21/timing.csv) include READING through REVIEW.
Worker fields appear on the cycle that consumed each result. All eight
configuration reads succeeded on attempt one. No -1003 appeared in the
matching DS event snapshot.

| Wheel | First error | Repeat error | Change | First / repeat read (ms) |
|---|---:|---:|---:|---:|
| FL 21 | -0.51855° | -0.53174° | -0.01318° | 11.958 / 9.962 |
| FR 23 | +0.06592° | +0.07910° | +0.01318° | 9.492 / 8.458 |
| BL 25 | -1.01074° | -0.98437° | +0.02637° | 7.291 / 8.282 |
| BR 27 | +0.39111° | +0.41748° | +0.02637° | 7.860 / 9.750 |

| Capture | READING to REVIEW (ms) | Median loop (ms) | Peak loop (ms) | Peak scheduler (ms) | Over 20 ms |
|---|---:|---:|---:|---:|---:|
| First | 709.649 | 7.272 | 112.617 | 96.848 | 2/29 |
| Repeat | 570.839 | 6.159 | 17.270 | 10.937 | 0/29 |

The first capture exceeded budget on first configuration dispatch and
on the first sample cycle after all four results (69.358 ms). Neither
recurred on repeat. First-use overhead is plausible, still unproven.
The back-left reading is repeatable near -1 degree. True forward and
the earlier left-side shift remain unresolved. Keep offsets unchanged.

There were 25 cycles above 20 ms between captures, peaking at 53.091 ms.
A separate 145.265 ms cycle at 220.972598 s came 15.064 s after the second
REVIEW. The scheduler took 7.689 ms. WPILib reported 45.076 ms in dashboard
update and 8.737 ms in robotPeriodic. These account for only part of the
delay. The snapshot was collected over USB during this period.

A second idle interval, 252.170684 to 282.170684 s, was recorded without
a log transfer in progress. Eight of 1,489 cycles exceeded 20 ms. At
270.695669 s the full cycle was 131.742 ms, scheduler 88.150 ms and drive
periodic 61.574 ms. Drive periodic includes state retrieval, gyro signal
refresh, calculations and telemetry. Both long idle cycles reported zero
GC time. The measured delays occur in different parts of the loop.

Two subsequent Tuner X observations of CANivore can showed 44% and 41%
load, Robot Enable false, and zero bus-off, TX-full, receive and transmit
errors. These are snapshots taken after the pauses. They cannot exclude
a transient bus fault. Next, align CANivore status samples with loop time
and separate drive state, gyro refresh and telemetry time before deciding
whether a bus or scheduling issue is responsible. Keep motion disabled.

Both captures are in `capture2-akit_26-12-21_18-31-40.wpilog` in the same
local folder as the baseline. See `capture2.sha256` for the WPILOG and
Driver Station event snapshot checksums.

## Before steering

See the [subsequent deployment and diagnostics](../2026-12-21/DIAGNOSTICS.md)
for the latest hardware status.

Keep the robot disabled. Inspect `RobotLoop/SchedulerMs`,
`RobotLoop/DrivePeriodicMs` (inside scheduler), `RobotLoop/AfterSchedulerMs`
and `WheelZero/InitMs`. Compare `WheelZero/RequestedId` with completed
`ConfigId`, `ConfigAttempt`, `ConfigStatus` and `ConfigReadMs` under
`WheelZero/`. Worker time overlaps robot cycles. Verify CANivore health
separately and investigate persistent stalls or read errors before motion.
Keep the [alignment comparison](README.md) separate.

## Evidence trail

Verified the four original SHA-256 hashes, matched all 44 embedded Java
sources against the original checkout at `69fbaac`, and regenerated all 16
[capture rows](captures.csv) and 519 [timing rows](timing.csv) in memory.
Inspected the deployed JAR with `javap -p -c` for `SequentialCommandGroup`,
`LoggedRobot`, `Logger`, `CANcoderConfigurator` and `ParentConfigurator`.

The two DS event files from `C:\Users\Public\Documents\FRC\Log Files\DSLogs`
were copied byte-for-byte into the [local wheel backup](README.md#local-recovery-files)
alongside the WPILOGs. They are private laptop files, separate from the
original snapshot manifest. Search for `-1003` and `0.778506` in the second.

| DS file | SHA-256 |
|---|---|
| `2026_12_20 18_39_41 Sun.dsevents` | `20b794a128c1e99fae2d2bc3fd605c7f957b140682cf45dfe234b46f1388ff3b` |
| `2026_12_20 18_48_47 Sun.dsevents` | `c1dbcccef2ccab26dec86b61d5e946d693ebbd81d6c1090de9cdae5185fe2587` |
