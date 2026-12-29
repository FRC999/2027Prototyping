# Why the last camera can dominate a correction

[Print the 12-page PDF](Four-Camera-Fusion-Worked-Examples.pdf) · [Persistent disagreement](#how-do-we-measure-persistence) · [Exclusion and return](#when-should-the-camera-come-back) · [Match example](#follow-camera-01-through-a-match)

> **Current behavior** — Camera health is diagnostic only. The exclusion and return rules below are proposals for testing with recorded data.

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

The [December 28 deployment](SESSION_STATE.md) included Stage 1 diagnostics. They do not disable cameras or submit a combined measurement.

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

[Follow every calculation](Vision-Update-Order-Math.md) or [print the four-page calculation sheet](Vision-Update-Order-Math.pdf).

The middle row represents two tags at 2 m. Our Phoenix desktop test used that uncertainty. When the estimate was 3.000 m and the camera reported 3.400 m, one call moved the estimate to 3.250 m. It closed 250 of the 400 mm gap, giving K = 250 / 400 = 0.625. The remaining fraction was 150 / 400 = 0.375.

Each call starts from the preceding answer. Expanding the update gives

```math
x_{new}=x+0.625(z-x)=0.375x+0.625z
```

Here x is the estimate just before the call and z is the camera X. Each later call multiplies every earlier weight by 0.375. The weight of the starting estimate becomes 0.375⁴. Camera 03 has three calls after it, so its weight becomes 0.625 × 0.375³ ≈ 3.30%. Camera 01 has none after it and keeps 62.50%.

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

Three well-spaced tags can provide 12 corners per frame. Thirty frames at one stop still share a single placement error. A third tag at another height could justify reviewing the fit after 8–10 placements. The [updated 14-tag layout](PHOTONVISION_FIELD_2026.md) offers more views to test. Healthy angular offsets require new synchronized Pigeon and MultiTag logs. Static captures alone lack that history.

## Compare the two algorithms before a decision

**Read the log.** In AdvantageScope open RealOutputs → Vision → Stage1. Compare CombinedXMeters and CombinedYMeters with CTRE at the same capture time. DifferenceMeters measures disagreement. Only a surveyed reference can establish accuracy. Compare straight travel, turns, camera dropouts and slip. Check late frames, single-camera cycles and recovery after a known error.

**Measure cost.** Desktop TotalMs was 0.190 ms median, 0.529 ms at the 95th percentile and 7.740 ms peak. These numbers include diagnostics. They do not show a roboRIO speedup. Compare actual loop times, SystemCpuPercent and ProcessCpuPercent before deciding whether one call or another processor helps.

**Decision pending.** A live trial would need explicit approval, a policy for missing or late samples and preservation of heading behavior. The Pigeon owns heading while enabled. Stage 1 produces XY only.

# When does a camera hurt the estimate?

*PDF page 7 — Current diagnostics and a worked example*

Imagine the robot is still, yet its reported position shifts toward the right camera every time that camera sees a tag. Exclusion would make sense if that camera **repeatedly makes the estimate less accurate**. A different answer from one camera is only the first clue.

## How far is it from the other cameras?

After aligning exposures to the same instant, let *p*<sub>i</sub> = (x<sub>i</sub>, y<sub>i</sub>) be camera *i*’s estimate of the robot center. For a suspected outlier, let P contain the other cameras. The largest separation inside P is S. The candidate’s distance to its nearest peer is L.

```math
S=\max_{j,k\in P}\lVert p_j-p_k\rVert,\qquad L=\min_{j\in P}\lVert p_i-p_j\rVert
```

With at least two peers, the display identifies a separated camera when **L &gt; S**. For that camera the reference is the mean of its peers. Double bars mean straight-line distance.

```math
c=\frac{1}{|P|}\sum_{j\in P}p_j,\qquad d_i=\lVert p_i-c\rVert=\sqrt{(x_i-c_x)^2+(y_i-c_y)^2}
```

| Camera | X (mm) | Y (mm) | Distance to peer center (mm) |
| --- | ---: | ---: | ---: |
| 03 | 2,990 | 2,000 | 10 |
| 02 | 3,000 | 2,000 | 0 |
| 10 | 3,010 | 2,000 | 10 |
| 01 | 3,120 | 2,090 | 150 |

The peers span 20 mm. Camera 01 is about 142 mm from its nearest peer, so it stands apart. Its offset from the peer center (3,000, 2,000) is (+120, +90) mm. The distance is √(120² + 90²) = **150 mm**. This also passes the 50 mm peer-spread check on page 4.

## How much would that difference matter?

Suppose a laser survey confirms the peer center. With equal weights, camera 01 pulls the four-camera mean by (+30, +22.5) mm, a **37.5 mm** error. With a single gain of 0.625 and a correct prior, that becomes a 23.4 mm error. As the last of four separate calls, its own contribution is 93.75 mm before the small residual from the other three.

**Why keep the camera running?** It might be the only one that sees tags around the next turn. Losing that coverage has a cost. Keep reading and logging it even if a future policy temporarily withholds its corrections.

```math
\text{Shift}=K\,a_i\,d_i=0.625\times0.25\times150\,\text{mm}\approx23.4\,\text{mm}
```

See the current implementation in [CameraComparison](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/CameraComparison.java) and [CameraHealthStation](../VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/CameraHealthStation.java). Pages 8–12 describe a proposal. The robot does not apply it.

# How do we measure persistence?

*PDF page 8 — Proposal for testing with recorded data*

A single bad image, one bad tag and a shifted camera can all produce the 150 mm discrepancy on page 7. Look for a pattern that follows the same camera across time and across different parts of the field. These thresholds are proposals for log testing.

## Build one fair comparison per exposure

**1. Align the measurements.** Test camera *i* against all other active cameras with usable observations. Require at least two peers. For this proposed test, match exposures within 50 ms, compensate for motion as on page 3 and never reuse a peer exposure for a second vote on the same candidate. Skip a comparison if history is missing.

**2. Check the reference.** Require S ≤ 50 mm among the other cameras. Exclude the candidate from its own reference even when it agrees. Count both small and large distances. A two-against-two split gives no reliable majority. Record it as inconclusive.

**3. Count time as well as frames.** Use consecutive, non-overlapping one-second blocks. Require at least 10 valid comparisons spanning at least 0.75 s per block. A gap over 0.25 s breaks a streak, even across a block boundary. A gap in data cannot establish failure or recovery.

## Compute the fraction of large errors

For each of the n eligible comparisons in block b, record a 1 when the distance is at least 100 mm and a 0 otherwise. The brackets below mean “1 if true, 0 if false.”

```math
F_b=\frac{1}{n}\sum_{k=1}^{n}[d_k\ge100\,\text{mm}],\qquad B_b=[F_b\ge0.80]
```

| Block | Large gaps | Fraction | Span | Result |
| --- | ---: | ---: | ---: | --- |
| A | 1 of 20 | 5% | 0.95 s | One spike |
| B | 9 of 9 | 100% | 0.80 s | Too few votes |
| C | 16 of 20 | 80% | 0.95 s | One bad block |
| D | 19 of 20 | 95% | 0.40 s | Too short |

**Why 100 mm?** It matches the current UNRELIABLE level. At one-quarter weight and gain 0.625, 100 mm contributes about 15.6 mm in one combined correction. That is most of a 20 mm error budget. The actual effect depends on the weight, gain and prior.

For a whole match, report **bad fraction = bad blocks / valid blocks** and **coverage = valid blocks / elapsed blocks**. With 24 bad blocks in 40 valid seconds out of 120, those are 60% and 33%. The other 80 seconds are unknown. A zero denominator means no result. These rates describe observed behavior. They do not give the probability of damage.

# When should the camera come back?

*PDF page 9 — Proposed decisions for one match*

**Allow a return after a temporary fault.** Keep a confirmed mechanical shift out for the rest of the match. Silence cannot establish recovery. The current software has no camera exclusion state.

## When to withhold corrections

Use the blocks from page 8. Call a tag group dominant when it alone supplies the candidate’s observed tag IDs in at least 80% of the block’s comparisons. Count distinct dominant groups as G. The original example used 19/20, 21/24, 29/30 and 31/32. The expanded survey also has 17/28, 18/27 and 25/26. A mixed view can supply a distance vote without adding a new group.

```math
\text{Temporary exclusion}=[B_1+B_2+B_3=3]\times[G\ge2]
```

The last three seconds must all be valid and bad for the same camera. If only one tag group is involved, flag it for investigation and keep collecting. If multiple cameras qualify together, make no automatic choice. Allow only one exclusion at a time.

## When to restore corrections

Continue scoring the withheld camera against active peers using fresh data. For each new valid block, compute how often its gap is strictly below 50 mm. A recovery block also requires zero gaps at or above 100 mm.

```math
R_b=\frac{1}{n}\sum_{k=1}^{n}[d_k<50\,\text{mm}],\qquad H_b=[R_b\ge0.90]\times[\max_k d_k<100\,\text{mm}]
```

```math
\text{Return candidate}=[H_1+H_2+H_3+H_4+H_5=5]\times[G\ge2]
```

Use a rolling five-second window after exclusion. Count G only in that window. A failed or missing block breaks the streak. Restoring below 50 mm while excluding at 100 mm avoids repeatedly switching near one threshold.

| Evidence | Proposed response |
| --- | --- |
| First qualifying episode | Withhold future pose corrections. Keep the camera and logging on. |
| Return rule passes | Resume with the next fresh exposure. Never replay withheld frames. |
| Second qualifying episode after return | Keep it out through the end of the match. Require a review before reuse. |
| Confirmed shifted or loose mount | Hold through match end. Repair and verify calibration before reuse. |

**Other cases.** If a camera never gets enough recovery evidence, it stays out for this match. Review unresolved faults before the next one. A pose reset clears the streaks but preserves an exclusion. A match timer alone cannot establish health.

# Follow camera 01 through a match

*PDF page 10 — Illustrative match data*

Assume the proposed rules are under test. Camera 01 looks toward group A (19/20) and later group B (21/24). Each valid second contains 20 comparisons, 0.95 s of coverage and agreeing peers. Each listed group dominates its block. Rows use time since the first observation.

## First episode and a successful return

| Time | Group | ≥ 100 mm | &lt; 50 mm | What happens at the end of the block |
| --- | --- | ---: | ---: | --- |
| 0–1 s | A | 1 / 20 | 19 / 20 | One spike. Keep using 01. |
| 1–2 s | A | 18 / 20 | 0 / 20 | Bad block 1. |
| 2–3 s | A | 17 / 20 | 1 / 20 | Bad block 2. One group so far. |
| 3–4 s | B | 19 / 20 | 0 / 20 | Bad block 3. Two groups. Withhold 01. |
| 4–5 s | B | 0 / 20 | 17 / 20 | 85% close. No recovery credit. |
| 5–6 s | B | 0 / 20 | 19 / 20 | Recovery block 1. |
| 6–7 s | B | 0 / 20 | 18 / 20 | Recovery block 2. |
| 7–8 s | A | 0 / 20 | 20 / 20 | Recovery block 3. Two groups. |
| 8–9 s | A | 0 / 20 | 19 / 20 | Recovery block 4. |
| 9–10 s | A | 0 / 20 | 18 / 20 | Recovery block 5. Restore next frame. |

**Why wait longer to restore?** One lucky view might hide a shifted mount. Five good seconds at the minimum rate provide at least 50 comparisons across two groups. They cost some coverage, so test how often the camera actually gets that opportunity.

The 1–4 s blocks have large-gap fractions of 90%, 85% and 95%. The 5–10 s recovery fractions are 95%, 90%, 100%, 95% and 90%. Gaps from 50 mm up to but excluding 100 mm count in the denominator but in neither displayed column.

## Change one fact and the decision changes

**Same tag group for all three bad blocks.** G stays at 1. The proposed policy leaves 01 active. Check whether other cameras also show errors when they observe group A. A misplaced tag could make a correctly mounted camera look wrong.

**No peers from 7 to 8 seconds.** Recovery resets. The last two rows would give only two consecutive good blocks. Camera 01 remains withheld until five new qualifying blocks cover two groups.

**The fault comes back.** After the successful return, suppose 01 again qualifies over seconds 16–19 across both groups. Hold it out for the rest of the match. This limits repeated disturbances without declaring the camera permanently defective.

# How can we tell whether the mount moved?

*PDF page 11 — Proposed investigation across runs*

Keep the exposure time, camera identity, tag IDs, distance, robot heading and signed errors. A distance of 150 mm alone loses the direction of the error. Look for a repeatable change relative to a known-good session at comparable viewpoints.

## Follow the direction as the robot turns

Let Δx and Δy be camera minus peer center in field coordinates. Rotate the difference into robot coordinates using field heading θ. Forward is positive X and left is positive Y.

```math
e_{\text{forward}}=\Delta x\cos\theta+\Delta y\sin\theta,\qquad e_{\text{left}}=-\Delta x\sin\theta+\Delta y\cos\theta
```

At 0°, an offset of (+120, +90) mm gives (+120, +90) mm on the robot. At +90°, a field offset of (−90, +120) mm gives the same robot-relative result. That pattern supports checking the mount. A yaw error can also vary with range. Repeat at several distances.

## Compare against this camera’s healthy baseline

For yaw, pitch and roll separately, subtract the Pigeon angle at exposure from the camera-derived robot angle. Wrap the signed difference to ±180°. Let u be the median signed difference for one stationary view. Give each view one vote, regardless of frame count.

```math
m=\operatorname{median}(u),\quad \mathrm{MAD}=\operatorname{median}(|u-m|),\quad s\approx1.4826\times\mathrm{MAD}
```

Unwrap around a common reference first. The median absolute deviation (MAD) limits the influence of a single strange view. The [NIST scale factor](https://www.itl.nist.gov/div898/software/dataplot/refman2/auxillar/mad.htm) makes s comparable to a standard deviation for normal data. It does not guarantee a particular false-alarm rate.

**Example.** Five healthy yaw medians of 0.2°, 0.3°, 0.4°, 0.5° and 0.6° give m = 0.4°, MAD = 0.1° and s ≈ 0.15°. A new 4.1° view differs by 3.7°. It exceeds the illustrative review band max(3°, 3 × s) = 3°. Repeat with other tags before drawing a conclusion.

## What else could explain the pattern?

| Observed pattern | What to check first |
| --- | --- |
| Only one camera across groups | Mount, focus, lens calibration and camera identity. |
| Several cameras on the same group | Surveyed tag pose, size and the map on both Pis. |
| Errors grow with speed or turning | Capture timestamps, exposure and motion alignment. |
| All cameras show similar yaw shifts | Gyro alignment and field heading after a reset. |

**Today the angle display is RAW.** Known-good offsets are unmeasured. An angle warning prompts inspection. The proposed match rule uses XY evidence only. Never relearn a baseline from suspect readings.

# Would excluding the camera actually help?

*PDF page 12 — Proposed architecture and validation*

Test this decision on recorded data first. The live robot still sends the individual measurements described on page 1. A health label currently has no authority over fusion or driving.

## Keep observation separate from correction

| Stage | Inputs and outputs |
| --- | --- |
| 1. Observe every camera | Save accepted poses, exposure times, uncertainties and tag IDs. Keep recording a withheld camera. |
| 2. Score the evidence | Align exposures, form the peer reference and score each complete block. Record valid counts, groups, gaps and the decision reason. |
| 3. Compare in parallel | Compute an all-camera result and a second result without the suspect. Keep both outside live fusion during evaluation. |
| 4. Apply only if approved | For any future live implementation, use the decision on the next fresh batch. Preserve enabled gyro heading and driver controls. |

In a proposed combined update, let A be the fresh cameras allowed to contribute. Give each weight w<sub>i</sub> = 1 / (σ<sub>i</sub>)². Renormalize over A after removing a camera. Use Option B for σ.

```math
a_i=\frac{w_i}{\sum_{j\in A} w_j},\qquad p_A=\sum_{i\in A}a_i p_i,\qquad \sigma_A=\sum_{i\in A}a_i\sigma_i
```

With four equal cameras the shares go from 25% each to 33.3% for each remaining camera. With zero usable cameras there is no vision call. Wheel and gyro tracking continue.

## Use an independent answer key

At held-out surveyed stops, compare both estimates at identical times to the measured center q. Positive improvement means leaving camera 01 out reduced the error.

```math
\text{Improvement}=\lVert p_{\text{all}}-q\rVert-\lVert p_{\text{without 01}}-q\rVert
```

| Surveyed stop | With 01 | Without 01 | Improvement |
| --- | ---: | ---: | ---: |
| A, group 19/20 | 42 mm | 12 mm | +30 mm |
| B, group 21/24 | 39 mm | 15 mm | +24 mm |
| C, group 29/30 | 18 mm | 26 mm | −8 mm |

Median improvement is +24 mm, yet stop C gets worse. Three illustrative stops cannot justify release. Compare median and 95th-percentile errors, lost coverage, false exclusions and recovery time on separate healthy and fault runs. Count intervals without vision explicitly. Check the full estimator as well as these camera-only results.

**Decision for the team.** Approve a live trial only after reviewing the measured tradeoff and the return rule. Keep the present diagnostics unchanged until then.
