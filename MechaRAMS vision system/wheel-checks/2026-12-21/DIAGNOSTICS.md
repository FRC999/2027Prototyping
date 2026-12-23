# Team 999 | December 21 timing checks after deployment

## Final handoff | source snapshot 3fe0ee5

The [event CSV](teleop-events.csv) contains 96 data rows from eight local
WPILOG snapshots. Rows record status, enable, running or sensor fault changes,
plus adjacent samples around the last observed loss of movement. Each clock
starts with its own log. Values carry forward until changed. Requested speeds
describe joystick intent. Measured speeds come from drivetrain sensors.
The raw copies live only on the original laptop under
`C:\MechaRAMS\roboRIO-999-Backup-2026-12-21\reposition`.

| Log start | Observation |
| --- | --- |
| 21-22-06 | CAN 14 reported the same RotorFault1 bit as CAN 12 and 16, at 31.952 s and 397.466 s. |
| 21-37-20 | Three enables showed STOPPED / DISABLE_FIRST. No motion request. |
| 21-40-09 | OUTPUT_WATCHDOG and CAN 16 RotorFault1 appeared together at 18.004 s. |
| 21-44-30 | At 14.523 s the program indicated RUNNING / STICKS and requested 2 m/s strafe while measured speed was near zero. No active sensor fault was logged. |

The last log contains an approximately 81 ms sample gap. The status alone
cannot establish whether motor outputs remained active. The mentor then
made further changes and reported the robot worked. No later log was
checked against `3fe0ee5`. The tests below predate those changes.

## Current limiting in manual drive

Installed while disabled. JAR SHA-256
`c9c35587916771ee8ceeffd1eb3d55e46e4eac58b9ac2c04aa3bbc5d396e6254`.
Rollback f2961ed.jar verified on the laptop.

In akit_26-12-21_21-18-27.wpilog the first enable stopped at 17.077 s
on the output watchdog. The second stopped at 38.714 s with DRIVE_15_FAULTS_512.
This cleared at 38.974 s. ODOMETRY appeared for one disabled cycle at
145.588 s. The mentor confirmed the original 80 A drive and 40 A steer
settings. No 60 A or 8 A changes. Code values only, no new CAN readback.

Normal Teleop records isolated current regulation in Practice/StatorLimitCanIdMask
with bit N corresponding to CAN ID N. Fresh connected devices reporting
only bit 9 no longer stop drive. Other bits, simultaneous faults, lost
feedback or expired output still stop drive. Desktop manual simulation,
140 tests, build and coverage passed. No change to trial or Test guards.

## Normal Teleop and rear-left steering stop

The final REPOSITION run in akit_26-12-21_21-12-09.wpilog began at
99.668 s. STEER_16_FAULTS_33554432 ended it at 119.289 s. The bit cleared
at 124.290 s. At cutoff the loop took 8.329 ms with 11.92 V and back-left
steering measured 90.18 degrees for a 90 degree target. The team was
strafing right. No active travel limit. This is the same RotorFault1 bit
previously seen on 12. Retain feedback stops. [CTRE notes](https://api.ctr-electronics.com/changelog.html)
suggest checking ESD and axial shock if repeated. Root cause unknown.

Installed direct manual Teleop with DS disabled. SHA-256
`efca241451d5aa0669c812f6e2447dad6a47f877b334263a4c86812885f5b56c`.
Prior 6177019 JAR backed up. Competition JAR and command verified unchanged.
Post-restart DS was already enabled on readback. TELEOP 2.00 m/s,
RUNNING / STICKS and OK, with no active sensor fault in that sample.
This does not demonstrate mechanical health. 139 unit tests, coverage,
build and DriveScreen manual passed. The desktop screen exercised sticks,
A and chooser isolation, disconnect, stop and disabled capture.

## REPOSITION 2 m/s

In akit_26-12-21_21-12-09.wpilog, DS enabled at 11.386 s, about
1.5 s after REPOSITION became ready. At 13.760 s a 172.608 ms cycle
included StationMs 49.166 and FrameworkAfterMs 76.480. OUTPUT_WATCHDOG
stopped the run at 13.937 s. No sensor fault reported. A later disabled
readback showed REPOSITION 2.00 m/s, READY and OK. Verify after startup.
The competition JAR and robotCommand checksums remained unchanged.

Installed with Driver Station disabled. SHA-256
`3b7910fda5e0e093d03420bf1c97089d1a8d0a0d5962b9e9e487bdc288f751c1`.
Seven desktop screens passed. The packet-loss screen stopped via
OUTPUT_WATCHDOG. The harness accepts either that stop or DS_STALE since
both have the same 80 ms deadline and checks that output stays zero on
reconnect. The 95e6961 rollback JAR is in the laptop reposition backup.

139 unit tests and coverage passed. Forward full request 2.00 m/s,
simulated speed 1.96 m/s. The initial strafe check sampled while wheels
were still turning, near 46 degrees at 0.58 s. The screen now waits up to
100 simulated DS updates for alignment and speed. Measured strafe 1.21 m/s
and turn -0.26 rad/s in simulation. Synthetic tags 21 and 24 returned 100
front-left frames. Real steering and braking under load remain unverified.
See [controls](../../DRIVER_PRACTICE.md) for the stator-limit guard,
6 degree steering bound and speed ramp. No device configuration changes.

## REPOSITION first command follow-up

Deployed and verified `497ae8766ec30ef3b9e3dae418f426a914d50079c24652355e9bc62f68634d0e`.
Preparation at startup took 95.384 ms. In akit_26-12-21_21-05-20.wpilog
READY at 10.674 s, RUNNING at 18.671 s. First request at 20.963 s
took 27.806 ms at the station. Lateral demand around 0.0001 m/s produced
targets at +/-90 degrees, followed by -45.68 degrees. Front-right steer
14 reported isolated bit 512 at 21.061 s and cleared at 21.295 s. This
was a different event from the earlier rotor fault on 12. Returned to
disabled READY. Keep motor current limits and rotor protection.

On 0a724a9 the next enable reached RUNNING / STICKS at 323.378 s.
At 325.770 s left X reached 0.031496. The first nonzero calculation
coincided with 186.349 ms at the station and 200.507 ms for the cycle.
Packet age was 0 ms. OUTPUT_WATCHDOG aborted before measured movement.
This localizes the delay to station processing. Class loading is a
hypothesis. Keep the independent 80 ms cutoff and all fault checks.

Raised REPOSITION X deadbands from 3% to 5%, matching forward Y. Startup
now builds and discards an expired Phoenix request without sending it.
Check Practice/PrepareMs and the first live stick response. The team
controller's stationary X value before restart was again 0.031496.
136 tests and all seven desktop screens passed with simulated drift.

## REPOSITION and A capture

135 tests, coverage verification and offline build passed. DriveScreen
passed move, move-stale, move-unplug, move-empty, move-capture, motor-release
and practice. The synthetic 21/24 feed yielded 100 front-left samples.
Moved the first-use camera and schema setup to startup after a 221 ms desktop
overrun. The repeat showed no such capture overrun. Real camera timing is pending.

Verified the prior JAR backup and Team 999 Ethernet target. Deployed
`87dd19ef4adc13c8c8a0cea6742332038290a44850cb317af76e8f682747cfaf`
with DS disabled. Competition JAR and robotCommand hashes unchanged.
After restart the clock advanced, DS attached disabled, both checks OFF,
DRIVER PRACTICE locked and capture IDLE. Local rollback and readbacks
are in C:/MechaRAMS/roboRIO-999-Backup-2026-12-21/reposition.

First minutes of akit_26-12-21_20-57-21.wpilog. Enable at 109.779 s
occurred in locked practice. REPOSITION selected at 152.279 s showed
CENTER_STICKS. Left X was 0.031496 versus the 0.03 deadband. At 157.943 s
the enable aborted with SELECT_WHILE_DISABLED because disabled readiness
had failed. No motion request. Disabled READY at 167.363 s. No active
sensor fault reported in that check. This does not resolve the earlier
RotorFault1. The team reported connections checked.

## FLOOR 4 abort | front-left steering Talon FX CAN ID 12

Read via Ethernet at 10.9.99.2, matching host key and JAR 486d281.
Team reported a prior power/Anderson repair on this motor. Keep disabled.
No FLOOR 5 or repeat powered run pending inspection. Preserve sticky
faults. No motor configuration, code or interlock changes during analysis.

| Attempt | Robot time s | Result | Peak forward m/s | Settled yaw deg |
| --- | ---: | --- | ---: | ---: |
| 1 release | 1114.259 | RELEASED | 0.192 | +0.20 |
| 2 initial | 1209.946 | RELEASED | 0.448 | +0.72 |
| 3 initial | 1316.303 | RELEASED | 0.707 | +1.20 |
| 3 repeat | 1757.745 | COMPLETE | 0.712 | +0.66 |
| 2 repeat | 1829.919 | COMPLETE | 0.446 | +1.16 |
| 4 | 1887.513 | SENSOR_FAULT | 1.971 | +0.19 |

Signed wheel-derived speed and gyro yaw at about 0.65 s after request end.
First FLOOR 3 ended by bumper release at 1.62 s. The repeat completed.
The first short FLOOR 1 attempt also reached OUTPUT_WATCHDOG before motion.

At robot 1888.534 s, 1.021 s into FLOOR 4, LastSensorFault was
STEER_12_FAULTS_33554432. Packet age 0 ms, battery 11.69 V, loop 7.57 ms.
Yaw was +0.88 degrees. Speed dropped below 0.03 m/s in about 0.40 s.
Integrated forward speed suggests about 0.30 m after cutoff, not a physical
measurement. The front-left, front-right and back-left modules settled
outside the 5 degree preflight window after neutral. Inspect alignment
with power isolated. This does not establish an offset error.

Independent Phoenix clock. Talon 12 v26.3.1.0 reported Fault_RotorFault1
at 1461.570772, then all eight controllers sampled neutral by 1461.598.
Active fault cleared by 1466.570. CANcoder 21 green. Motor 12 reported
11.725 V near the first fault sample, 11.0 V minimum over the run, with
no new undervoltage, bridge brownout, boot-during-enable or reset recorded.
The prior sticky boot and bridge brownout flags were set at log start.
Only the sticky RotorFault1 bit was added on ID 12. The last complete
samples at 1781.7 s showed neutral, 12.2 V, 22 C and active fault zero.
The dashboard retains the last abort even after a device recovers.
[CTRE documentation](https://api.ctr-electronics.com/changelog.html) describes
a rotor position recovery and suggests checking axial shock and ESD for
recurring events. Cause unconfirmed. Inspect repaired connector seating,
crimps, harness strain, damage and mechanical loading first with power isolated.

Local straight-floor folder contains floor-akit_26-12-21_20-10-04.wpilog,
floor-canivore.hoot and floor-12-ethernet.hoot with floor-readbacks.sha256.
Owlet reported incomplete active-file tails. Complete samples bracket the
fault. Gaps after neutral and finite sample rates limit dropout detection.

## First wireless floor measurements | operator report before log review

Separate driver laptop. The operator reported an initial FLOOR 1 reading
of 28 (reference unspecified). Repeated FLOOR 1 produced ABORTED / RELEASED
and unlocked FLOOR 2. Below are the rear frame corner marks in cm starting
from the repeat. Differences assume an unchanged floor reference.

| Run | Right mark | Left mark | Right travel | Left travel | Mean travel |
| --- | ---: | ---: | ---: | ---: | ---: |
| FLOOR 1 repeat | 24.4 | 24.0 | 24.4 | 24.0 | 24.2 |
| FLOOR 2 | 75.0 | 74.0 | 50.6 | 50.0 | 50.3 |
| FLOOR 3 | 175.0 | 171.8 | 100.0 | 97.8 | 98.9 |

FLOOR 4 reported ABORTED / COMPLETE_HIGH_FIRST. That message describes
the attempted arm. The preceding FLOOR 3 end reason is unknown. Check
Drive Yaw Change Deg before another run and retrieve the WPILOG. If both
marks measure forward displacement along a common axis at opposite corners
0.6985 m apart, the 2.2 cm incremental difference suggests roughly 1.8
degrees left on run 3. This does not measure lateral drift. Hold faster
runs pending heading and stop review.

## Wireless floor deployment | operator results pending

Installed and re-read JAR SHA-256
`e4255711b82c3601cfc5051c7fad9b28c7551e74a96885fe89635500b051c443` on
roboRIO-999-FRC via USB. Backed up 1ad0a8e under straight-floor on laptop.
Startup command and competition JAR hashes unchanged. Driver Station attached
and disabled before and after, no FMS, tests OFF, buttons up, 12.32 V after.
Read back IDLE / NOT_RUN, locked practice default, five FLOOR options and
both confirmation buttons inactive. First log akit_26-12-21_19-39-59.wpilog.
Radio-side address 10.9.99.2 and saved network FRC-999-C2026 observed.
Operator must verify wireless-only DS before any floor enable.

129 tests and JaCoCo passed. DriveScreen completed two five-run simulations
with RELEASED on row 1 and COMPLETE on rows 2-5. Simulated DS silence,
mode switch and stick motion each aborted. Motor-release and original
straight/practice simulation passed. Corrected a near-deadline watchdog
race by ending requests in the last 20 ms. No hardware speed or stop
claim follows from simulation. See [field card](../../Team999-Floor-Check.pdf).

## Disabled Xbox check after the second pulse

The operator saw immediate release on the DS indicators. Xbox 0 in the
roboRIO log showed three distinct holds with both buttons down for 160,
200 and 200 ms. Both bits cleared after each tap. Over the 281 ticks from
0.5 s before to 0.5 s after the series, DS stayed attached and disabled,
both checks stayed OFF, drive requested 0 V, wheels stopped, and the
largest logged tick interval was 30.22 ms. This does not measure latency
from the physical switch. No further controller diagnosis planned.

TIMEOUT is the programmed two-second limit, not a drive quality metric.
The prior runs confirmed forward direction and similar unloaded speeds.
The operator clarified that the bumpers were held until the automatic
stop during the powered test. This explains the timeout and the later
release. No indication of a controller delay from these tests. The disabled
taps are separate. Early release under power is simulated only so far.

Next prepare a separate, bounded straight-line floor test. Include a
release-stop check before increasing speed. Compare lateral deviation,
yaw and stopping distance at several speeds, then prioritize stationary
localization. Do not use the blocks command on the floor. Both real
Teleop options remain locked.

Local snapshot taps-akit_26-12-21_19-18-10.wpilog, SHA-256
`cb6e742e2838f928f015a280fc3559756d32a26b9aed57347e2ae63479db4738`.

## Drive Motor Check on blocks | second pulse and release timing

The operator saw all four tires rotate forward and stop and later
confirmed holding the bumpers to cutoff. Physical direction is confirmed. Robot time records
both Xbox 0 buttons down at 363.071788 s, DRIVING at +0.65 V, TIMEOUT
and zero request at 365.081532 s, both buttons up at 365.663613 s,
then disabled OFF at 368.006107 s. The robot observed a 2.592 s hold.
Release came 0.582 s after the cutoff. Neither run demonstrated RELEASED
while driving. The log cannot establish when the operator physically let go.

Driver Station stayed attached. Button mask was 48 throughout DRIVING.
Longest robot tick interval during drive was 30.6 ms and near the recorded
release was 20.1 ms. Steady signed means after 0.5 s were FL +0.1903,
FR +0.1894, BL +0.1913 and BR +0.1834 m/s. Peak absolute steering error
was 0.704 degrees or less. All speeds were below 0.03 m/s by the first
sample 17.8 ms after cutoff and stayed below it through disable.

Phoenix sampled all four drives in VoltageFOC then NeutralOut, with about
2.00 s between transitions. A roughly 289 ms gap in the Phoenix recording
during the pulse limits continuous coverage. No sampled device faults.
The separate robot log continued through that interval.

See the subsequent disabled tap results and operator clarification above.
No offset changes or repeat laser work indicated.

Local motor-check snapshots, SHA-256

- run2-akit_26-12-21_19-18-10.wpilog
  `96757850102bdb5692331f9910c8946bf082dffcc7206f32a8edd5e9d9cf2e61`
- run2-canivore.hoot
  `feb09f6ee7b81960990f2b40e4a08d7be56c268e22c4dafe6f8868f05d089432`

## Drive Motor Check on blocks | first motor pulse

The operator saw slow wheel motion. An earlier arm selected Wheel Zero
and requested no drive voltage. The next capture reached REVIEW at 188.290 s
on build 1ad0a8e. Drive Motor Check went ARMED 191.572, READY 198.444,
DRIVING 200.094, TIMEOUT 202.099 and OFF on disable at 205.362 s.
Both bumpers overlapped for 2.425 s. The first release at 202.519 s was
0.420 s after TIMEOUT. This verifies automatic cutoff only.

| Wheel | Mean signed speed (m/s) | Peak absolute steering error (deg) |
| --- | ---: | ---: |
| FL | +0.1899 | 0.439 |
| FR | +0.1886 | 0.352 |
| BL | +0.1919 | 0.352 |
| BR | +0.1866 | 0.439 |

DriveMotorCheck/SpeedMps means use the last 73 robot samples after
excluding the first 0.5 s. Spread was 2.8% of the four-wheel mean.
AngleDeg peaks use all 98 driving ticks. All speeds were below 0.03 m/s
in magnitude on the first sample 20 ms after cutoff and stayed below it
until disable. These are unloaded measurements. Peak full cycle 48.545 ms,
longest tick interval 49.287 ms, minimum battery 12.34 V. No watchdog trip.

Phoenix independently showed VoltageFOC on 11/13/15/17 for 2.000 s at
0.65 V requested, then NeutralOut. No sampled device faults and all four
magnets green. A roughly 340 ms Phoenix recording gap began about 1.36 s
after neutral. No gap of that size during the pulse.

Next verify early bumper release and observe all four tire tops moving
toward the front in one brief run on blocks. No laser realignment indicated.
Physical direction cannot be inferred solely from configured encoder signs.
Floor tracking and loaded stopping distance remain unknown. Teleop locked.

Local motor-check snapshot SHA-256

- run1-akit_26-12-21_19-18-10.wpilog
  `0888eb5801a0ece854882d86f0e266cab990876554d1726a90fd6a9cdd9a7a33`
- run1-canivore.hoot
  `95d698c68fcaf6d40e4e2368cdc2a078003f5cbf0da3576091737e17ded1e19c`

## Drive Motor Check deployment

The mentor retained the Worlds offsets after the steering run. Follow
[section 5](../../START_HERE_2026.md#5-drive-motor-check-on-blocks) from disabled
Test. The disabled sensor capture writes nothing. No repeat laser alignment
unless physical alignment is in doubt. Both real Teleop options remain locked.

JAR SHA-256 `fd49211b6659290c42c4e29e8b0bbd2f21bf204b8413b30ee99b597694405e51`.
Previous 5dc03bc JAR backed up locally under motor-check. Verified the
staged and installed hashes on roboRIO-999-FRC. Competition JAR and startup
command unchanged by checksum. Live NT before and after showed disabled
Test, no FMS and Xbox buttons released. Both checks OFF after restart,
12.39 V and Drive Permission LOCKED.

125 tests and JaCoCo passed. DriveScreen desktop simulations verified
no-review rejection, a single bumper at zero output, four forward wheel
speeds about 0.188 m/s at 0.65 V, release, disable, controller loss,
two-second timeout and no reuse of authorization. Straight and practice
simulation also passed. The hardware results above supersede the simulation
for unloaded wheel speeds and automatic cutoff.

## First steering request on blocks

Robot seconds on deployed 5dc03bc. READY 766.123, both buttons and
STEERING 768.143, TIMEOUT 770.158, first release 770.454, both up
770.474 and disabled OFF 776.319. The two-second limit ended the command.
Early release under command remains untested. No guard fault. Peak full
cycle in enabled Test was 24.059 ms and longest tick interval 27.788 ms.

Phoenix recorded PositionVoltageFOC on 12/14/16/18 for about 1.99 s
then NeutralOut. All four drive motors sampled neutral, 0 V, zero velocity
and unchanged position. Green CANcoders, no sampled device faults.
The 390 ms recording gap occurred about 3.7 s after neutral. No matching
robot loop pause. CANcoder means in degrees over the half second before
the command, its final half second and the last half second before disable.

| Wheel | Before | End of command | Before disable |
| --- | ---: | ---: | ---: |
| FL | -0.520 | -0.434 | -0.434 |
| FR | +0.067 | +0.051 | +0.070 |
| BL | -0.962 | -0.301 | -0.316 |
| BR | +0.406 | +0.355 | +0.366 |

Operator saw little or no movement. These readings cannot establish
physical forward or steering behavior over a larger turn.

Local snapshots under timing-5dc03bc, SHA-256

- pulse-check-akit_26-12-21_18-55-25.wpilog
  `6132d7e437161162121ac6a25c5478541ee44799028db93647a87a3ca73bd6af`
- pulse-canivore.hoot
  `3aeb55fb542de55297987ac782dfb61096c957c981a5f7a2df78b23f5c7890f4`

## Hands-off Test after Xbox port 0 and separate bumper checks

The operator reported no motion. Capture reached REVIEW with residuals
FL -0.497, FR +0.083, BL -0.962 and BR +0.356 degrees. Robot log times
in seconds were ARMED 492.364, READY 500.999 and disabled OFF 505.512.
All 225 enabled ticks stayed READY with both bumpers released. No STEERING
or guard fault. Peak full cycle was 20.257 ms and the longest interval
between ticks was 26.787 ms. Minimum battery voltage was 12.404 V.

Normal drive periodic telemetry holds its last values in enabled Test.
Independent Phoenix samples showed NeutralOut, 0 V and zero velocity
on all eight motors, green CANcoders and no sampled device faults.
The largest sample gap was 271 ms without a matching robot loop pause.
Owlet reported an incomplete tail on the active file snapshot. Complete
records bracketed the test. Motor data cannot establish continuous
coverage. Steering response, release under command and the steering
watchdog remain untested.

Local snapshots under timing-5dc03bc, SHA-256

- ready-check-akit_26-12-21_18-55-25.wpilog
  `6d7079acdbe255536bd4ce72d1f9935d7baead8c1ab6d8c004cb41a7e83c019d`
- ready-canivore.hoot
  `39b5cc038329f868d4e47b19bb8072d6b7689eafabcf37e204265806f0568cc6`

## What ran

Source `5dc03bc` on the 2026 Worlds chassis. Compilation, 123 tests, JaCoCo,
JAR and two disabled desktop REVIEWs passed. Installed and verified JAR
SHA-256 `4bc494a92b20edae853d51ac6b916e8c8a98d95f3b496c6ddc163c1133345057`.
The restart script's second stop attempt found the former process group
already gone. Verified a new Java process, startup complete, dashboard
reconnection and all new channels. The previous `23ede59` JAR was retained
on the laptop and as `/home/lvuser/.wheel-23ede59.rollback`.
Robot on blocks by mentor report. Driver Station attached and disabled,
Test OFF, wheels stopped, manual drive unavailable, no brownout recorded.

## Disabled wheel checks

Both requests reached REVIEW. All eight configuration reads succeeded
on attempt one. No -1003 in the accompanying DS event snapshot.

| Wheel | First error (deg) | Repeat error (deg) | Change (deg) | First / repeat config read (ms) |
|---|---:|---:|---:|---:|
| FL 21 | -0.52734 | -0.52295 | +0.00439 | 12.312 / 8.544 |
| FR 23 | +0.08789 | +0.07471 | -0.01318 | 8.617 / 7.488 |
| BL 25 | -0.98877 | -1.00635 | -0.01758 | 10.343 / 7.726 |
| BR 27 | +0.35156 | +0.35596 | +0.00439 | 9.544 / 9.508 |

| Run | Start / finish in log (s) | Median loop (ms) | Peak (ms) | Over 20 ms |
|---|---|---:|---:|---:|
| First | 125.587213 / 126.313111 | 7.049 | 126.176 | 2 / 29 |
| Repeat | 161.777669 / 162.353739 | 6.789 | 14.339 | 0 / 29 |

First dispatch took a 126.176 ms cycle with 91.753 ms in the scheduler,
4.266 ms in AdvantageKit and no GC. The first sample cycle after all four
configuration reads took 52.737 ms. Both phases also ran late on the
[prior build](../2026-12-20/TIMING.md). The capture began about two minutes
after startup. Cold first use is plausible. Neither delay is explained by
the measured CANcoder read times alone. The repeat checks sensor consistency.
Mechanical forward still needs independent verification, particularly BL.

## Power cycle with no wheel adjustment

The team reported no wheel adjustment through the power cycle. Same JAR
hash and all four configured offsets verified. See [raw comparisons](power-cycle.csv).
The third capture at 53.240228 to 53.991708 s in the new log reached REVIEW
with all four reads successful on attempt one. Driver Station stayed disabled,
Test OFF, wheels stopped. Five of 30 cycles exceeded 20 ms with a 146.693 ms
peak on the first configuration request. Sampled CANivore error counters
remained zero. No correction was applied.

| Wheel | After reboot (deg) | Change from mean of first two (deg) |
|---|---:|---:|
| FL | -0.4702 | +0.0549 |
| FR | +0.0835 | +0.0022 |
| BL | -0.9624 | +0.0352 |
| BR | +0.3604 | +0.0066 |

The largest change from either earlier reading was 0.0572 degrees or less.
The larger left shift seen December 20 did not recur with power cycling alone.
One cycle does not identify its cause. Treat the readings as repeatable for
preflight. Compare physical marks after the guarded steering check, especially
BL. Physical zero, drive polarity, radius and straight travel remain unverified.

The first snapshot showed vJoy on port 0. The mentor updated the
assignment. The same log at 126.255904 s confirms Xbox One on port 0.
The bumper-check snapshot shows LB alone at 227.964571 s, released at
228.724508 s, followed by RB alone at 230.564928 s, released at 231.222173 s.
No overlap. At 254.804788 s all buttons were released, Driver Station disabled,
Test unselected and Wheel Zero Test OFF. The prior REVIEW was over 60 seconds
old. Obtain a fresh capture in disabled Test when ready for guarded preflight. Follow [section 4](../../START_HERE_2026.md) with the mentor.
The new log snapshot `powercycle-akit_26-12-21_18-55-25.wpilog` in the same
local timing folder has SHA-256
`c9034d421aa97b59ae744f6ad8526a57507ba5b01db7352c05d4b92e21fd0273`.

## Timing and logging

Separate the first 30 seconds from normal running. The first periodic
timestamp is 6.010054 s. Its first loop was 575.866 ms. After the 30 s
exclusion, 125 of 11,042 cycles exceeded 20 ms, ten exceeded 60 ms and
eight exceeded 80 ms. Peak full cycle was 168.991 ms. Largest consecutive
timestamp gap was 169.937 ms. No 800 ms loop recurred. A stall during
motion could trip the existing 60 ms steering or 80 ms Teleop watchdog.
Screen runs for timing faults before using them to judge drive or localization.

- At 30 to 75 seconds of periodic operation, 28 of 2,225 cycles exceeded
  20 ms. Median was 5.806 ms, peak 92.750 ms. At that peak, AdvantageKit
  took 35.709 ms, drive telemetry took 21.324 ms, drive state retrieval
  0.173 ms and gyro refresh 0.073 ms. Logger time exceeded half the full
  cycle on 10 of 28 overruns. These are elapsed times including scheduling.
- In the same relative window on the prior build, 34 of 2,226 cycles
  exceeded 20 ms. WPILOG data record volume rose from 895 kB to 1,170 kB
  with the extra probes. This is file data, not network throughput.
  Two boots do not establish a causal effect. No logging was disabled.
- A file receiver call reached 1,679.843 ms for the table at 174.897361 s.
  The queue peaked at 81 tables and drained. Receiver work is asynchronous.
  Its duration is not robot-loop duration. A nearby 156.580 ms loop included
  53.072 ms of drive telemetry work and 61.498 ms after robotPeriodic.
- At 185 to 225 seconds without live log transfers, median was 5.250 ms,
  14 of 1,988 cycles exceeded 20 ms and peak was 100.245 ms. Of that peak,
  92.185 ms followed robotPeriodic, including 32.388 ms reported by WPILib
  for SmartDashboard. The remainder cannot be assigned to dashboard alone.
- On the 168.991 ms cycle, 96.055 ms followed robotPeriodic. SmartDashboard
  took 9.238 ms. Logging contributes to some overruns. The evidence does
  not identify a single cause. If revisiting this, compare reduced nonessential
  telemetry with the same scope, idle conditions and capture sequence.
- CANivore load sampled at 40 to 46 percent after startup. Status, poll
  failures, REC, TEC, TX-full and bus-off remained zero. No evidence of bus
  saturation in these samples. Brief faults between polls remain possible.

## Reading the evidence

[Cycle data](diagnostic-cycles.csv) contains both complete capture windows
and only over-20 ms idle rows after startup. Do not derive overall rates
from this filtered file. Config metrics appear on the cycle consuming the
worker result. Drive periodic is inside scheduler. State, gyro and drive
telemetry are inside drive periodic. Station time is inside AfterScheduler.
FrameworkAfter includes dashboard work and watchdog reporting. It is
distinct from AfterScheduler. Bus samples come from an independent worker
about every 100 ms. AgeMs reports sample age at publication.

[Receiver windows](receiver-windows.csv) summarize 50 tables per receiver.
Times cover putTable, not physical storage flush or actual network delivery.
Peak table time identifies the source record and may precede processing.
Only the latest completed summary is published if multiple windows elapse.
Startup is included in this file. No dashboard widgets were added.

Local copies in `C:\MechaRAMS\roboRIO-999-Backup-2026-12-21\timing-5dc03bc`
include the predeployment baseline, rollback, DS events, raw WPILOG snapshots
and `manifest.sha256`. Analysis uses `post-check-akit_26-12-21_18-43-24.wpilog`
through the last complete cycle, SHA-256
`d862278c496140af8892bfc7fbb8a84b2cb922ec5b07856d73c201821556bf30`.

## Status frame audit on 5dc03bc

Team code requests 250 Hz swerve odometry and 100 Hz Pigeon world Z
angular velocity. The latter reported an applied 250 Hz throughout the
robot log. [CTRE frame rules](https://api.ctr-electronics.com/phoenix6/stable/java/com/ctre/phoenix6/BaseStatusSignal.html)
allow shared frames to run at the fastest requested rate. This is a
possible explanation. No team call sets individual Talon or CANcoder
status rates or invokes global bus optimization. Other rates are left
to Phoenix and the drivetrain library. No rate or firmware changes made.

[Phoenix signal intervals](phoenix-signal-intervals.csv) cover seconds
30 through 210 exclusive of the endpoint in the CANivore log. Median
spacing for all eight Talon FX position and velocity channels was
3.994 to 4.006 ms. CANcoder absolute positions were 9.984 to 10.010 ms.
Pigeon yaw and yaw rate were 3.994 ms. Fault fields were about 250 ms.
These are observed record intervals, not independent physical CAN frames
per field. Gaps lower the average records per second. Do not multiply
record counts by the number of signals to estimate bus load.

Around 169.41 s the CANivore log has a shared 1.66 s gap on all 13
devices. Its bus-up channel also has a gap. RobotEnable remained false.
On the separate roboRIO CAN network, six other Talons (50, 51, 54-57)
showed median 20 ms position records with no comparable gap. The two
networks have separate traffic. The independent AdvantageKit log recorded
10,115 gyro yaw-rate value changes in seconds 36-250, with a maximum gap
of 156.803 ms and gyro status continuously OK. These clocks have different
origins. A full CANivore outage of 1.66 s is unlikely. The cause of the
Phoenix recording gap is unresolved. Before powered checks, verify
freshness of the individual signals used by the steering and drive guards.
Do not trim fault, feedback or odometry signals based on traffic alone.

CTRE Owlet 26.3.0 matched log compliance 19. The active CANivore file was
copied as a 32,395,264-byte prefix. Owlet reported an incomplete end of
input. Only earlier complete records were used, with data past the analysis
window. The local CANivore-5dc03bc.hoot snapshot has SHA-256
`fa0e6a82da9bc3f0ccee47d9cdd47dfe4f0e996e05630e2156464b6919dfa7d5`.

## Team priority

Confirm wheel geometry and zeros, then review guarded steering on blocks
and low-speed straight drive separately. Check travel scale, direction and
stopping before driver practice. Bring up Pi B in isolation, verify camera
identities, intrinsics at operating resolution with the ChArUco board, and
all four mount transforms. Check localization at surveyed poses, headings
and while driving on the measured six-tag field before autonomous routes.
