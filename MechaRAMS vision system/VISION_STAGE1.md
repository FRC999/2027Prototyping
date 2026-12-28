# Stage 1 camera comparison

The [printable student PDF](Four-Camera-Fusion-Worked-Examples.pdf),
[worked examples](Four-Camera-Fusion-Worked-Examples.md) and [editable Word guide](Four-Camera-Fusion-Worked-Examples.docx) explain
why order matters, how many fresh estimates count and what one combined
CTRE call would change.

**Read-only.** Each accepted camera measurement still goes straight to CTRE with
its original timestamp and uncertainty. Stage 1 examines copies after the scheduler.
It never submits a pose, seeds the estimator, changes drive requests, excludes a
camera from localization or changes its trust. A displaced camera can still bias
**Robot center**. No automatic response has been enabled.

## See the camera disagreement

1. Use the build from `codex/vision-two-orange-pis-four-cameras` containing
   `bb7e93f` or later. The earlier Teleop Move deployment lacks these fields.
   For an authorized deployment with the robot disabled, open
   `VisionTestingAndCalibration` in WPILib VS Code 2026. Press **Ctrl+Shift+P**,
   choose **WPILib: Deploy Robot Code** and wait for completion.
2. Start Driver Station and WPILib SmartDashboard. The comparison runs while
   disabled. No new extension, test mode selection or button press is needed.
3. Locate **Camera disagreement** and **Camera deviations** alongside the
   individual camera positions. Use **View → Editable** to move or widen the
   string fields, then turn editing off. Both refresh five times per second.
4. At a location with several visible tags, look at the individual positions
   and the deviations. Identify cameras by the last two digits of their
   PhotonVision names.

| Camera | 03 | 02 | 10 | 01 |
| --- | --- | --- | --- | --- |
| Mount | Rear left | Rear right | Left rail | Right rail |

Example with three cameras agreeing and the right camera shifted by 400 mm

```text
Camera disagreement    Camera 01   400 mm from 3 peers
Camera deviations      03  0 mm    02  0 mm    10  0 mm    01  400 mm
```

The dashboard and **DeviationMeters** log use one shared reference for three
or four cameras. First, the display identifies a camera whose distance to
*every* peer exceeds the largest pairwise spacing among the remaining peers.
It then averages the remaining X and Y readings with equal weight. Each
camera's deviation is its distance from this point. In the example, 03, 02
and 10 agree exactly, so all three read zero. Camera 01 still contributes to
Option B and live localization under their existing rules.

The dashboard shows millimeters. The log stores meters. Logs from the earlier
Stage 1 build (`fd69274`) used a different reference for each camera.
There is no calibrated fault threshold. Even a small gap can meet this geometric
test. A single label does not prove an impact.

- **Three or four** cameras can identify an isolated reading. With two clusters
  or no clear separation the display says **No single camera stands apart**
  and measures deviations from the mean of all available cameras.
- **Two** show the same pair distance. Neither can establish which one is wrong.
- **Zero or one** gives no independent comparison. A dash means unavailable.
- If the same camera repeatedly stands apart after a suspected impact, compare
  it from another measured location with different tags. Check the mount and
  the [calibration](STATIC_CAMERA_CALIBRATION.md). A bad field coordinate,
  clock error or common bias can also affect these results.

## Camera health

SmartDashboard publishes **Pigeon raw yaw (deg)**, **Pigeon raw pitch (deg)**
and **Pigeon raw roll (deg)** at 5 Hz. These are the device readings before
field alignment or angle wrapping. NaN indicates unavailable or stale data.
Compare raw yaw to field yaw using the logged GyroFieldOffsetDeg. Verify the
field reference with the laser before interpreting the camera angle warnings.

1. Use the camera-health build (`7d1fad2` or later). No new widget or
   driver binding is needed. In SmartDashboard, find **Camera 03 health**
   and **Camera 03 angles**. Repeat for **02**, **10** and **01**.
   The fields refresh at 5 Hz. The log retains the faster robot-loop evidence.
2. Read the XY and angular parts independently. For example, a synthetic 400 mm
   shift and 6° yaw discrepancy produced **XY SEVERE 400 mm | RAW Yaw WARNING**
   after one second. After three seconds both showed **INSPECT**.
   These labels never remove camera measurements or affect the drive.
3. **PENDING** means the current reading crossed a threshold but has not yet
   established a persistent warning. Look at **Camera deviations** for the
   instantaneous size. **OK** means no confirmed warning for that available
   channel. A retained warning can coexist with a smaller current reading
   while recovery is in progress.
4. **OFFLINE** and **NO_DATA** identify missing observations. **NEED_PEERS**
   means there is no usable comparison against two other cameras.
   **NO_CONSENSUS** means the other readings lack sufficient agreement.
   **NO_MULTITAG** and **NO_IMU** mean the angular check lacks a MultiTag
   solve or a Pigeon sample bracketing the exposure. **INVALID** means
   nonfinite angular data. Missing information cannot establish recovery.
5. If a warning persists, look for the same discrepancy from another location
   with a different set of tags. If several cameras shift together, check the
   field heading, gyro reference and field survey before blaming a mount.

### Experimental thresholds

| Channel | Trigger | Minimum time | Minimum distinct exposures | Indication |
| --- | --- | --- | --- | --- |
| XY | ≥ 50 mm | 0.5 s | 10 | WARNING |
| XY | ≥ 100 mm | 1 s | 10 | UNRELIABLE |
| XY | ≥ 200 mm | 0.25 s | 5 | SEVERE |
| Each angular axis | absolute difference ≥ 3° | 1 s | 10 MultiTag | WARNING |
| XY or each angular axis | ≥ 50 mm or ≥ 3° | 3 s | 10 | INSPECT |

Each rule needs at least 80% of eligible readings to meet its threshold,
including the current one. Time is measured from capture timestamps.
A gap over 250 ms breaks pending evidence. Cached readings never count
again. Confirmed warnings persist until the affected channel has at least
10 consecutive usable readings spanning a full second below 50 mm or 3°.
A pose reset starts new diagnostic histories. Inspection means a persistent
discrepancy. It cannot establish the cause by itself.

XY requires a pair of **other** cameras within 50 mm and a reference group
whose largest spacing is at most 50 mm. The angle check works even when
only one camera sees a MultiTag group. It compares the camera-derived
**robot** yaw, pitch and roll with Pigeon angles interpolated to exposure
time. The gyro-to-field yaw offset is fixed at startup or pose reset, so later
camera corrections cannot shift that reference. Check that heading was
initialized correctly. A gyro heading offset or drift can look like a yaw
error on several cameras.

**RAW** means camera minus gyro in signed degrees, wrapped at ±180°. No
verified healthy offsets were in this checkout. The same experimental 3°
test operates on the raw difference until a known-good baseline is supplied.
There is no automatic learning. **BASELINE** means the known-good difference
has also been subtracted. Store only measured values by two-digit suffix
in `VisionConstants.Health.BASELINES` as yaw, pitch, roll in degrees.
Do not copy the physical mounting angles into this table.

### Health evidence in AdvantageScope

Expand **RealOutputs → Vision → Stage1 → Health**, then select the camera
suffix, for example **03**. Read the availability and vote flags alongside
the levels. A stored level by itself does not indicate a fresh reading.

| Channel | Meaning |
| --- | --- |
| PeerSpreadMeters, GyroFieldOffsetDeg | Shared reference spread and gyro heading offset, at the Health root |
| PeerPairMeters | Distance between the closest two other cameras |
| XYStatus, AngleStatus | Data availability and eligibility, TRACKING when usable |
| XYVote, AngleVote | A new measurement contributed to that diagnostic this loop |
| GyroAtCaptureDeg, RawDifferenceDeg, BaselineDeg, DeviationDeg | Yaw, pitch, roll. Empty baseline means RAW. The capture gyro is NaN without a fresh sample |
| Levels, RecoveryCount, RecoverySeconds | Confirmed status and recovery evidence in XY, yaw, pitch, roll order |
| Samples, Fraction, SpanSeconds | Count, fraction meeting the threshold, and elapsed capture time in each active evidence window |

Window arrays use this order from index 0 through 9. Read XY warning,
unreliable, severe and inspection first, followed by yaw warning and
inspection, pitch warning and inspection, then roll warning and inspection.
For actual XY errors and raw observations use **Stage1 → DeviationMeters**,
**CaptureSeconds** and the individual camera input logs. The sampled IMU
timestamp and orientation are in **Vision → Stage1 → History**.

## Inspect a log

1. While disabled, use **Close Current Log And Start New (Disabled Only)** to
   finish the run. In Driver Station select the gear icon and **Upload WPILogs**.
   Locate the completed run in
   `C:\Users\Public\Documents\FRC\Log Files\WPILogs`.
2. In AdvantageScope select **File → Open Log…** and choose the saved run.
   Expand **RealOutputs → Vision → Stage1**. The array order is **03, 02, 10, 01**.
3. Open a line graph. Drag **Count** and **PeerCount** into it. Use **Count**
   to see how many new observations contributed to that loop's estimate.
   **PeerCount** describes the separate recent-camera comparison.
4. Graph **CombinedXMeters** with **CtreAtCaptureXMeters**, then compare the
   Y channels. **DifferenceMeters** is their XY separation at the same capture
   time. CTRE already includes camera corrections. Independent surveyed
   positions are still needed to determine absolute accuracy.
5. Graph **DeviationMeters** and inspect **SeparatedCamera** at a spike. Compare
   the individual camera poses, visible tag IDs and frame timestamps at the
   same time. A blank camera ID means no unique candidate.
6. Graph **TotalMs** and **CalculationMs**. Compare **SystemCpuPercent** and
   **ProcessCpuPercent** on another graph. Inspect startup separately from
   sustained driving. Compare similar runs with the earlier build to estimate
   the change in overall load.

| Stage 1 channels | Interpretation |
| --- | --- |
| CameraOrder, CaptureSeconds, RawXMeters, RawYMeters | Submitted observations by slot, FPGA seconds and field meters |
| AlignedXMeters, AlignedYMeters, ReferenceSeconds | Positions moved to the newest eligible capture in this cycle |
| SigmaMeters, Weight | Original XY uncertainty and normalized inverse-variance contribution. Zero weight means absent from this comparison |
| CombinedSigmaMeters | Option B uncertainty in meters, shared by X and Y |
| PeerReferenceSeconds, DeviationMeters | Timestamp of the newest recent observation and the camera-to-peer gaps in meters |
| CalculationMs | Elapsed time through motion history, combination, peer checks and CTRE comparison |
| TotalMs | Elapsed time including Stage 1 log writes and any dashboard publication before the timing field itself |
| SystemCpuPercent, ProcessCpuPercent | Once per second, total machine load and the robot process share of total CPU capacity. Neither measures Stage 1 alone |
| Error | Empty during normal operation. Disregard previous readings if this contains an error |

CPU counters are sampled on a background thread. On the roboRIO they come
from Linux `/proc/stat` and `/proc/self/stat`. The Windows simulator uses JVM
management counters. Missing values are NaN, including the first Linux interval.
For existing fusion costs also see **Vision → Timing → Camera0FusionMs**
through **Camera3FusionMs**. **Vision → Timing → PeriodicMs** excludes Stage 1.

## Timing and trust

- The combined position uses at most one new submission per camera per cycle.
  No waiting, frame queue or resubmission. The peer display separately keeps
  each visible camera's most recent usable observation for up to 250 ms, so
  cameras arriving in adjacent loops can be compared. These cached readings
  never enter the new-frame estimate. The existing **Vision center** display
  remains unchanged.
- Stage 1 samples a copy of the wheel positions and Pigeon heading once per
  robot loop. Private wheel odometry provides a rolling 0.5 s motion history
  in FPGA time. Only the displacement between exposure times is used. It is
  rotated into field coordinates using the current heading offset. A live
  CTRE correction cannot become a jump in this private translation history.
- For each group, advance each camera's robot-center XY to the newest capture
  by adding that displacement. Missing bracketing samples, stale or invalid
  input and pose resets can leave fewer contributors. The live estimator
  receives its original submissions regardless. No extrapolation is used.
- With distance d in meters, tag count N and camera factor C, the trial uses
  σ = 0.06 (d/N)² C. Normalize each 1/σ² by their sum to obtain a weight a.
  The comparison XY is Σ(a × aligned XY). **Option B** uses Σ(a × σ), so
  four equally uncertain cameras retain the same σ as one. The model does
  not add uncertainty for motion interpolation or remove a separated camera.
  It makes no new heading estimate.
