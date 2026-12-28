# Why the last camera can dominate a correction

**Team 999 MechaRAMS, 2026 chassis.** Four cameras can have identical trust settings and still have very different influence. Each call to `addVisionMeasurement` corrects an estimate that the previous call already changed. The last correction has no later camera to dilute it.

## One shifted camera, three agreeing cameras

Suppose the robot is stationary. Wheel odometry and three cameras put its center at X = 3.000 m. A fourth reports 3.400 m. All four exposures have the same timestamp and uncertainty. For this example each update closes 62.5% of the remaining gap. The next section derives that figure.

| How we process the four readings | Final X | Shift from 3 m |
| --- | ---: | ---: |
| Shifted camera last | 3.2500 m | +250.0 mm |
| Shifted camera first | 3.0132 m | +13.2 mm |
| One correction from the equal-weight mean | 3.0625 m | +62.5 mm |

**Last.** The first three cameras change nothing. The fourth moves the estimate by 0.625 × 400 mm = 250 mm. **First.** That same 250 mm shift then shrinks to 93.75, 35.16 and finally 13.18 mm as the other cameras pull it back.

**Combined.** The mean is 3.100 m in any order. Applying the same gain once moves the estimate 62.5 mm. Combining removes the dependence on order within this batch. The shifted camera still biases the answer. If the other three were wrong, their agreement would also be misleading.

## What is running and what is proposed?

| Path | What happens in a 20 ms robot cycle |
| --- | --- |
| Current branch | [Vision.java](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/Vision.java) sends zero to four accepted measurements to CTRE, in order 03 rear left, 02 rear right, 10 left rail, 01 right rail. |
| Stage 1 diagnostics | After the scheduler, a separate calculation aligns copies, combines them and records the result. It makes zero extra CTRE corrections. |
| Proposed live change | Make at most one call for a nonempty aligned batch. This needs review and testing. It has no approval for deployment. |

The existing checks reject invalid poses, excessive height, positions beyond field margins, distant tags and ambiguous single-tag solves. A plausible in-field error can pass. There is no automatic rejection based on turn rate.

The [last recorded deployment](SESSION_STATE.md) was the December 27 Teleop Move trial. The later comparison and health diagnostics have desktop results only. No camera is automatically disabled by these diagnostics.

# How much of each reading survives?

## From tags to the size of a correction

The trial’s [vision policy](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/VisionPolicy.java) assigns the same standard deviation σ to X and Y. With average tag distance d in meters, N tags in the solve and camera multiplier C, **σ = 0.06 × (d / N)² × C** meters. All four multipliers are 1. A smaller σ gives the camera a stronger correction.

[CTRE’s API](https://api.ctr-electronics.com/phoenix6/stable/java/com/ctre/phoenix6/swerve/SwerveDrivetrain.html) accepts pose, capture time on its clock and standard deviations. The [Phoenix 6 version 26.3.0 desktop experiment](../okf/discussion.md) gave this approximate one-axis rule for a stationary robot. **K = 0.10 / (0.10 + σ)** with both lengths in meters. Multiply the difference between camera X and current X by K, then add that correction to current X. The fitted 0.10 m describes this test setup. It does not measure wheel slip or establish a universal CTRE formula.

| Average range | Tags | XY σ | Gain K | Correction for a +100 mm gap |
| ---: | ---: | ---: | ---: | ---: |
| 2 m | 1 | 240 mm | 29.41% | +29.41 mm |
| 2 m | 2 | 60 mm | 62.50% | +62.50 mm |
| 3 m | 2 | 135 mm | 42.55% | +42.55 mm |

## Four equal-time calls, starting at X = 3.000 m

Use the middle row. Each new correction leaves 37.5% of the previous estimate. A camera’s final weight is its initial 62.5% multiplied by 0.375 once for every later call. The starting estimate also shrinks four times.

| Input | Reported X | X after this step | Weight in final X |
| --- | ---: | ---: | ---: |
| Starting estimate | 3.000 m | 3.0000 m | 1.98% |
| 03 | 2.700 m | 2.8125 m | 3.30% |
| 02 | 2.900 m | 2.8672 m | 8.79% |
| 10 | 3.100 m | 3.0127 m | 23.44% |
| 01 | 3.300 m | 3.1923 m | 62.50% |

**Reverse the same readings.** The result becomes 2.8077 m, a 384.5 mm difference using unrounded values. Their mean stays 3.000 m. A single combined update would leave X unchanged.

**Where does the order effect go?** In one combined call each equal camera gets a quarter of the 62.5% gain, or 15.625% of final X. The prior retains 37.5%. One call with only the last reading would discard the other views and keep the bias.

The last camera has a majority of the final weight only when K exceeds 0.5. Its actual movement also depends on the remaining gap. A last reading matching the estimate moves it zero. Different timestamps involve estimator history, so loop order alone cannot predict the winner.

# Compare positions at the same instant

## Why identical cameras can disagree by 80 mm

At 4 m/s a robot moves 80 mm in 20 ms. Two cameras can report different, perfectly correct positions. The relevant time is when each image was exposed. Network arrival and the instant the robot reads the buffer can both be later.

| Exposure | Reported X | Motion to 10.020 s | Aligned X |
| --- | ---: | ---: | ---: |
| 10.000 s | 3.000 m | +0.080 m | 3.080 m |
| 10.020 s | 3.080 m | 0.000 m | 3.080 m |

Assume both frames arrive in this cycle. Their raw mean, 3.040 m, trails the newest pose by 40 mm. Their raw separation also exceeds the 50 mm warning threshold. Two cameras alone cannot trigger a peer-based XY warning.

[CameraComparison.java](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/CameraComparison.java) keeps 0.5 s of private wheel and gyro history. It adds each robot center’s field displacement from exposure to the newest eligible exposure, in both X and Y. This avoids feeding a live vision correction back in as apparent motion. It needs bracketing samples and never extrapolates.

## Option B combines position and uncertainty

Give each aligned estimate weight proportional to 1 / σ², then divide each weight by their sum. Use these same fractions to average X, Y and σ. The last average is our conservative choice for shared errors such as a mismeasured tag.

| Camera | Aligned X | σ | Relative weight | Normalized share |
| --- | ---: | ---: | ---: | ---: |
| 03 | 3.000 m | 60 mm | 4 | 80% |
| 02 | 3.100 m | 120 mm | 1 | 20% |
| Combined | 3.020 m | 72 mm | 5 total | 100% |

Four equal 60 mm inputs keep 60 mm under Option B. Independent random errors would suggest 30 mm. Shared survey errors can survive every average. Option B also leaves interpolation error unmodeled.

**What would we submit?** One combined XY with the newest contributing capture time converted to CTRE’s clock and the combined σ for both axes. With no usable inputs, skip the update. Never wait for all four or submit the cached peer average.

**A tradeoff to test.** If all cameras agree 100 mm ahead of odometry, four equal-time calls at K = 0.625 move X by 98.02 mm. One call moves it 62.5 mm. The single update could correct real wheel slip more slowly. It removes within-batch order bias, while batches arriving in separate cycles can still differ.

# How many estimates are enough?

Count distinct cameras, fresh exposures and physical placements separately. Ten views from one stationary camera still provide only one camera’s opinion about that location.

## Minimum cameras for a position comparison

| Usable cameras | What the robot can infer |
| --- | --- |
| 0 | No new combined position. Wheels and gyro continue tracking motion. |
| 1 | One aligned XY estimate is possible. There is no independent peer check. One MultiTag solve can also check angles against the gyro. |
| 2 | Show the full distance between the two estimates for both cameras. Either could be wrong. |
| 3 | Two agreeing peers can identify a third that stands apart. Geometry and fresh evidence still matter. |
| 4 | Three can establish a common reference for the fourth. Two groups of two do not establish which group is correct. |

Stage 1 combines only fresh submissions from the current cycle. For the [peer display](VISION_STAGE1.md), it separately retains recent estimates for up to 250 ms and aligns them. A cycle with one new frame can therefore show **Count = 1** and **PeerCount = 4**. The three cached frames cast no additional votes for their own cameras.

## Why three good cameras used to show 133 mm

Suppose 03, 02 and 10 agree exactly, with 01 displaced by 400 mm. The old display compared each camera with the average of the other three. Each good camera’s reference included the displaced one. The error in that reference was 400 / 3 ≈ 133 mm.

| Reference used for display | 03 | 02 | 10 | 01 |
| --- | ---: | ---: | ---: | ---: |
| Other three for each camera | 133 mm | 133 mm | 133 mm | 400 mm |
| Shared agreeing group | 0 mm | 0 mm | 0 mm | 400 mm |

The new display isolates a camera only if its nearest peer is farther away than the largest spacing among the remaining peers. It measures everyone from the unweighted mean of those remaining cameras. Without a single isolated camera it uses the full group mean for three or more views.

**Health adds a stricter test.** Two other cameras must agree within 50 mm and the reference group must span at most 50 mm. Isolation changes only the display reference. A fresh accepted reading still counts in live fusion and remains eligible for Option B. Agreement alone cannot reveal an error shared by all cameras.

# A bad frame or a displaced mount?

The [health monitor](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/HealthEvidence.java) looks for persistence. For each channel the current reading must cross its threshold, at least 80% of eligible readings in the window must cross it, and both the minimum count and elapsed time must be met. These experimental thresholds only produce diagnostics.

| Channel and indication | Threshold | Minimum span | Fresh estimates |
| --- | ---: | ---: | ---: |
| XY WARNING | ≥ 50 mm | 0.50 s | 10 |
| XY UNRELIABLE | ≥ 100 mm | 1.00 s | 10 |
| XY SEVERE | ≥ 200 mm | 0.25 s | 5 |
| Yaw, pitch or roll WARNING | ≥ 3° | 1.00 s | 10 MultiTag |
| INSPECT for that channel | ≥ 50 mm or ≥ 3° | 3.00 s | 10 |

## Try three examples with camera 01

**One spike.** One 400 mm reading can appear immediately in Camera deviations. Seeing that same frame in five robot loops gives one vote. At the minimum of ten votes, eight hits can suffice if the latest is a hit. A gap over 250 ms clears pending evidence. Missing frames cannot establish recovery.

**Ten rapid readings.** Ten 60 mm discrepancies at 30 frames/s span nine intervals, or 0.30 s. They meet the count but miss the 0.50 s minimum. Sixteen consecutive qualifying readings at that rate span 0.50 s.

**A sustained shift.** At 20 frames/s, five consecutive 400 mm readings span only 0.20 s. The sixth reaches 0.25 s and can confirm SEVERE. With stable peers and a simultaneous 6° MultiTag yaw discrepancy, yaw can warn at one second. Continued evidence can show INSPECT at three seconds. Recovery requires ten consecutive good readings spanning at least one second below 50 mm for XY or 3° for that axis.

## How to interpret an angle warning

The monitor compares camera-derived robot angles with the Pigeon at exposure time. Wrapped differences keep +179° versus −179° only 2° apart. RAW means no known-good offset has been subtracted. Each axis votes separately.

A repeated shift on one camera across several tag groups warrants a mount inspection. If all four shift together, check field heading and the gyro reference. A discrepancy tied to one tag group suggests checking its survey. None of these patterns alone proves a camera was hit.

# What would justify changing live fusion?

## Check mounting accuracy independently

The [December calibration review](CAMERA_CALIBRATION_PROPOSALS.md) records 60 mm fused error and 67 mm camera-only error at one surveyed stop. Neither measures an individual mount offset. To evaluate a 20 mm goal, compare against independently measured positions at several headings. A 1° pointing error at 3 m corresponds to about 52 mm of lateral displacement along a sight line.

| Quantity per camera | What the count means |
| --- | --- |
| 2 distinct fit placements | The [laptop solver](../VisionTestingAndCalibration/tools/camera-calibration/solve.py) can attempt a fit. Poor geometry can still leave the six mount parameters unresolved. |
| 6 distinct fit placements | Earliest opportunity for a bootstrap interval. The solver resamples entire placements. Enough fits must succeed. |
| 12–15 fit and 3–5 validation | Proposed collection targets. Reserve validation locations before fitting. No count guarantees 20 mm accuracy. |

Of nine historical records, 7 and 8 supported 03, 02 and 01. If reusable, each needs 10–13 more fit placements under this proposal. Camera 10 depends on resolving the 698.5 mm front-left versus rear-left discrepancy in records 1–6 at 180°. Keep record 9 held out. The raw session must be recovered separately.

Three well-spaced tags can provide 12 corners per frame. Thirty frames at one stop still share a single placement error. A third tag at another height could justify reviewing the fit after 8–10 placements. Keep the surveyed eight-tag layout pending review. Healthy angular offsets require new synchronized Pigeon and MultiTag logs. Static captures alone lack that history.

## Compare the two algorithms before a decision

**Read the log.** In AdvantageScope open RealOutputs → Vision → Stage1. Compare CombinedXMeters and CombinedYMeters with CTRE at the same capture time. DifferenceMeters measures disagreement. Only a surveyed reference can establish accuracy. Compare straight travel, turns, camera dropouts and slip. Check late frames, single-camera cycles and recovery after a known error.

**Measure cost.** Desktop TotalMs was 0.190 ms median, 0.529 ms at the 95th percentile and 7.740 ms peak. These numbers include diagnostics. They do not show a roboRIO speedup. Compare actual loop times, SystemCpuPercent and ProcessCpuPercent before deciding whether one call or another processor helps.

**Decision pending.** A live trial would need explicit approval, a policy for missing or late samples and preservation of heading behavior. The Pigeon owns heading while enabled. Stage 1 produces XY only.
