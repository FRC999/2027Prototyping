# Camera turn sweep on Team 999's practice field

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
