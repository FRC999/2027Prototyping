# Camera turn sweep on Team 999's practice field

## December 29 hardware result

[Measured rates and camera coverage by direction](CAMERA_TURN_SWEEP_20261229.csv)
come from the 44,040,192-byte snapshot of akit_26-12-29_21-59-18.wpilog.
SHA-256 ca4a6dc94d7a1fdf2911158694c1f1d82827e3af49632c113a3c20da3797e08d.
Use the [portable replay](evidence/turn-sweep-20261229/README.md) to reproduce
the tables and inspect the [endpoint samples](evidence/turn-sweep-20261229/leg-21-finish.csv).
The complete source snapshot stays on the test laptop.

The run completed legs 1–20. On leg 21 the 120 deg/s outbound sweep
completed its 420° turn. There was a 3.365 s gap between accepted camera
updates at FPGA 251.161 to 254.527 s. Updates resumed before arrival.
The controller timed out at 259.100 s after 8.582 s on the leg. Its estimate
was (4.898, 2.555) m at 29.709° against (4.900, 2.500) m at 30°.
Speed and yaw passed on that sample. Position error was 5.515 cm against
4 cm. Pose and motion did not stay qualified together for 50 ms.
The robot was still enabled in Auto until 285.46 s. Legs 22–31 never ran.

During the last 0.60 s, accepted median Y was 2.445 m on 03 (mainly 18,
27, 29, 30), 2.606 m on 02 (31, 32), and 2.398 m on 10 (mainly 25,
26, 30). Camera 01 had no accepted pose in this window. The disagreement
exceeds the stop tolerance. Verify a surveyed corner and heading at B
before attributing bias to an individual camera, mount or wall.

Counted individual received camera results on constant commanded-rate
portions at 0.4–0.7 m/s. Aligned to the interpolated Pigeon at capture time
using healthy samples separated by at most 80 ms. Removed duplicates and
excluded stale or unbracketed frames. The CSV gives median absolute measured
rates. Percentages pool frames rather than counting whether any one camera
saw something at a given instant. No sequence skips were seen in the enabled
Auto sample. At 18.4, 22.2 and 26.9 deg/s, detection was 89%, 82% and 64%.
At 109.4 deg/s only two of 242 results had targets and none were accepted.
Lighting, viewing angle and rotation direction matter. The team chose **no
additional camera-based yaw cap** for autonomous or Teleop. Favor completing
a turn early where practical and leave a straight final approach for vision
recovery. No controller changes were made in response to these measurements.

A wider sample across the entire 100–120°/s measured band included three
detections in 265 frames and one accepted XY update. That result fell outside
the constant-rate subset above. Its 1.4 cm agreement with the estimator at
107.6°/s is not independent proof of accuracy. Check heading and corner
against a physical measurement.

## Run one sequence

In the localization trial, SmartDashboard's **Autonomous Mode** chooser defaults to
**No Auto**. Select **Camera turn sweep** for this test only. Selection cannot
enable the robot. Use Driver Station Autonomous on the practice field, off FMS.
Allow about 3–4 minutes. A match-length auto period is too short.

1. While disabled, verify the robot is physically near center (1.069, 1.0865) m
   at −28.77°. Verify the dashboard agrees. The original measured bare-frame
   corners were FL (1.538, 1.223) and RR (0.600, 0.950) m.
2. Check **Camera sweep preflight**. The estimator must be within 0.25 m
   and 10° of the start, with four camera connections. The routine never resets
   the estimate. Verify the 14-tag layout, lighting, logging space and unobstructed
   approach and lane with room for the full rotating frame. Disconnect all
   tethers and confirm stable wireless control before motion. Keep everyone clear.
3. Once the operator enables Autonomous, the routine stops between passes and
   continues automatically. Watch **Camera sweep status**. Disable immediately
   for unexpected motion or an obstruction. Disable after **Complete** or
   **Stopped** and return the chooser to **No Auto**. An interrupted run
   requires a fresh start at the original spot. Reconnect for log transfer
   only once disabled and stationary.

## What runs

After one stationary second, approach A (2.50, 2.50) m facing 0°. Travel to
B (4.90, 2.50) m and back holding 0° as a straight baseline. Align to −30°.
Each subsequent pair travels A to B turning counterclockwise, then B to A
turning clockwise. Nominal speed is 0.55 m/s. The turn is centered in the
translation profile. Start and end angles are −30° and +30° outbound, reversed
inbound. The sweep targets the following rates in order.

| Target magnitude (°/s) | Travel in yaw per pass | Passes |
|---|---:|---:|
| 15, 30, 45, 20, 60, 25, 35, 90 | 60° | 16 |
| 120, 180 | 420° | 4 |
| 240, 300, 360 | 780° | 6 |

The extra full revolutions leave room for acceleration and deceleration at
360°/s². At 360°/s the nominal constant-rate interval lasts about 1.17 s.
A requested rate is a ceiling on the controller output. Actual yaw speed
can differ. The precision command must qualify every stop, then wait 0.60 s.
Finish at A facing 0°. No general driving speed or yaw limit has changed.

A failed start, leaving practice Auto, a deviation beyond 0.45 m from the
current segment, excessive sweep yaw tracking error, timeout or interruption
ends the sequence. Segment checks use estimated position and cannot detect
obstacles. A frame with no tags is a measurement and does not abort the test.
The experiment uses PnP and isotropic covariance with normal vision policy.

## Evaluate the recording

Use the WPILOG containing `TurnSweep/Leg`, `Status`, `SignedRateDegPerSec`
and `Target`. Compare the requested profile with `Drive/GyroYawRateDegreesPerSecond`,
`GyroYawRateSignalOK`, pose and measured chassis velocity. Match each
`Vision/CameraN/SweepFrames` group of four integers to the capture-time gyro
sample. Fields are capture time in microseconds, PhotonVision sequence ID,
detected target count and MultiTag result present (1 or 0). Slot order
is rear left 03, rear right 02, left rail 10, right rail 01.
Count sequence gaps separately from received frames without tags. The
estimator may select only the newest solve in a batch. Use `AcceptedFrames`,
`RejectedFrames`, `PoseObservations` and `SupersededPoseObservationCount`
to check fusion and the longest interval without any accepted camera.

Compare both directions in overlapping positions and heading ranges.
The extra rotations include additional views. Compare the common heading
windows separately before pooling data. Check per-camera visibility,
accepted MultiTag rate and all-camera update gaps. Repeat near the onset
under the same lighting. Do not equate a missing tag with a dropped image.

## Earlier evidence

The December 29 18-23-17 log contained five turning segments. At measured
translation of at least 0.4 m/s with all four cameras connected, usable
single-result camera frames showed a tag in 66/89 at 10–30°/s, 20/54 at
30–60°/s and 68/422 at 60–90°/s. The longest turn-associated interval
between accepted updates was 0.924 s. Rates peaked at 94.7°/s.
Different headings, exposures and light make this preliminary. The disk
filled before the later Test 5 turn was recorded. No universal threshold
can be inferred. The team's future aim is to spread yaw across longer
drives without slowing short translations or pivots.
