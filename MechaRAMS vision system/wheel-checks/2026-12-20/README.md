# Team 999 | Disabled wheel checks, December 20, 2026

**Read the [December 21 timing investigation](TIMING.md) first.** The drive build ran on the 2026 Worlds
chassis on blocks. Driver Station stayed disabled in both logs. All four runs
finished with `REVIEW - no changes written`. The team chose to keep the Worlds
offsets. No steering test was armed, no driving occurred and no motion is approved.
Check actual power, supports and DS state again before any future hardware work.

## What ran

- Source `codex/2026-worlds-measured-chassis` at `63a80568ef4e5e50d8ecaa16a3463d3331f9226a`.
  WPILib 2026, GradleRIO 2026.2.1, Phoenix 6 dependency 26.3.0. Build, all
  117 tests and the JaCoCo gate passed. The deployed JAR matched SHA-256
  `65d458cdd97df213f8f3a719633703448f026bbbee33f6821c2be4a276d859b2`
  before and after the power cycle. A rebuild can have a different archive hash.
- Team 999 roboRIO on USB at `172.22.11.2`. SmartDashboard showed
  `2026 MANUAL DRIVE`, `DRIVER PRACTICE`, `Drive Permission = LOCKED` and
  `Wheel Zero Test = OFF`. [Controls](../../DRIVER_PRACTICE.md) use Xbox 0,
  cubic response and both bumpers. Real practice is unapproved, straight
  speed is zero, and the vision trial profile is off. Keep the independent
  steering guard and the 80 ms Teleop watchdog. Straight Check is a floor test.
- All 13 drivetrain devices were online in Tuner X on bus `can`. CANivore
  upgraded to 26.1.0.0, 31% load and zero bus errors at the preflight snapshot.
  Talon FX 11–18 ran 26.3.1.0, CANcoders 21/23/25/27 ran 26.1.1.0 with green
  magnets, and Pigeon 2 ID 40 ran 26.1.0.0. MOD0Turn ID 12 was back after an
  earlier outage. The cause was never confirmed. Recheck it if intermittent.
  Competition code reported missing non-drive mechanisms and joystick port 4.
  Phoenix's temporary diagnostic server displaced robot code during setup.
  A reboot restored NetworkTables before deployment.

## What the four captures show

Signed encoder error in degrees. Each entry averages 20 distinct samples.
Configured offsets in the [capture data](captures.csv) are source values.
Suggested offsets were computed from device readback and are **unapplied**.
Do not enter them in Tuner or average the two alignments together.

| Capture | Setup | FL 21 | FR 23 | BL 25 | BR 27 | Peak full cycle (ms) | Cycles over 20 ms |
|---|---|---:|---:|---:|---:|---:|---:|
| 1 | Original | −0.352 | +0.066 | −0.439 | +0.356 | 55.001 | 2 / 25 |
| 2 | Untouched repeat | −0.374 | +0.048 | −0.439 | +0.356 | 18.235 | 0 / 25 |
| 3 | Laser realignment and power cycle | −1.081 | −0.018 | −0.879 | +0.444 | 861.406 | 13 / 27 |
| 4 | Untouched repeat | −1.072 | −0.031 | −0.967 | +0.435 | 20.369 | 1 / 26 |

Within each pair the largest difference was 0.022° and 0.088° respectively.
Between setup means the left front shifted −0.714° and left rear −0.483°.
Both the alignment and power state changed. The evidence cannot separate
those effects or establish true forward. After timing review, independently
check both sides against the steering-pivot centerline and forward marks,
record straightedge gaps and measurement uncertainty, and separate power
cycling from mechanical realignment. Isolate power for physical work.

## How to investigate on another laptop

1. Open [timing.csv](timing.csv). Group by log and capture. Times are seconds
   within each boot. Rows include all cycles from READING through REVIEW,
   plus cycles over 20 ms outside captures (blank capture). The final timestamp
   without a next interval is omitted. Do not calculate overall overrun rates
   from this filtered file. Values carry forward unchanged WPILOG signals.
   Separate startup from capture timing. The initial rows in each log include
   robot initialization and can be much longer than the capture peaks.
2. Inspect the second log at 19.778252 s. Full cycle was 861.406 ms, including
   832.895 ms in user code. GC reported 65 ms and can overlap that time.
   The interval to the next timestamp was 866.137 ms. Capture 4 peaked at
   20.369 ms but other disabled cycles reached 109.742 ms between 3 and 4 and
   89.058 ms after 4. The [DS trace](TIMING.md) identifies a failed
   FL configuration read. The time inside that call remains unknown.
3. Compare first and repeat captures with disabled background activity.
   Review [WheelZeroCheck](../../../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/WheelZeroCheck.java),
   [Robot](../../../VisionTestingAndCalibration/src/main/java/frc/robot/Robot.java)
   and dashboard publication. Investigate CAN configuration reads, startup
   overhead, logging and scheduling before proposing changes. Preserve timing
   checks. The intermittent [simulated sensor stop](../../../okf/validation.md)
   is separate evidence. No physical stopping distance, wheel polarity, wheel
   radius or straight travel has been validated.

## Local recovery files

The original laptop holds these under `C:\MechaRAMS\roboRIO-999-Backup-2026-12-20\`.
Transfer privately if full logs or rollback files are needed. The CSVs travel with Git.

- `wheel-checks\` holds the deployed JAR, console log, both WPILOG snapshots
  and `snapshot.sha256`. The second WPILOG was active when copied, so it is a
  point-in-time copy. Both contain the completed captures listed above.
- `2026Competition-predeploy.tar` holds the previous competition JAR, startup
  command and deploy tree (90 files verified). It does not contain a full
  roboRIO image. The drive deployment replaced the startup program.
- 99 available older Phoenix logs were copied, SHA-256 verified and removed
  from the controller. Two of the 101 initially inventoried had already
  disappeared. All ten same-day logs then present were retained.
