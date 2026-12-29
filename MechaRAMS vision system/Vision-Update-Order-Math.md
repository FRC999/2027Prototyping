# Why camera update order matters

[Print the four-page calculation sheet](Vision-Update-Order-Math.pdf) · [Full student guide](Four-Camera-Fusion-Worked-Examples.md)

**1 of 4    Where the 62.5% and 37.5% come from**

Four cameras report 2.7, 2.9, 3.1 and 3.3 m. Their mean is exactly 3.0 m and the robot already believes it is at 3.0 m. Should it move its estimate? In our Phoenix desktop test, four separate calls moved it **192 mm in one direction**. Reversing the readings moved it 192 mm the other way.

### What did we give the estimator?

We held the simulated robot still, kept Y at 2 m and used the same capture time for all four poses. Camera heading had no influence. Each call to `addVisionMeasurement` received a pose, timestamp and uncertainty. Only the reported X changed. These are controlled test values, separate from our field measurements.

The trial’s [vision policy](https://github.com/FRC999/2027Prototyping/blob/d7cf59c86db494d19e8c9201f6dd87e15a2a9a82/VisionTestingAndCalibration/src/main/java/frc/robot/subsystems/vision/VisionPolicy.java) calculates the XY standard deviation σ using average range d in meters, tag count N and camera factor C. The [team settings](https://github.com/FRC999/2027Prototyping/blob/d7cf59c86db494d19e8c9201f6dd87e15a2a9a82/VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java) supply the coefficient 0.06 and a factor of 1 for every camera. We chose d = 2 m and N = 2 for the test.

```math
\sigma=0.06(d/N)^2 C=0.06(2/2)^2(1)=0.060\,\text{m}=60\,\text{mm}
```

The two tags are in each camera’s solve. Dividing by the four cameras here would give the wrong uncertainty. The 60 mm setting tells the estimator how strongly to use a reading. It does not measure the actual error of that reading.

### Measure the gain directly

In a separate single-update test, we set X to 3.000 m and supplied 3.400 m. Phoenix returned 3.250 m. The gain K is the fraction of the original gap that the update closed.

```math
K=\frac{3.250-3.000}{3.400-3.000}=\frac{0.250}{0.400}=0.625=62.5\%
```

Of the original 400 mm gap, 250 mm closed and 150 mm remained. The remaining fraction is **150 / 400 = 0.375 = 37.5%**. Together the fractions add to 1.

### Where did the 0.10 m in the guide come from?

With σ fixed at 60 mm, the observed gains fit K = s / (s + σ). Solve for the effective state scale s by multiplying both sides by (s + σ) and collecting the terms in s.

```math
K(s+\sigma)=s\quad\Rightarrow\quad s=\frac{K\sigma}{1-K}=\frac{0.625\times60}{0.375}=100\,\text{mm}
```

Setting s explicitly to 50, 100 and 200 mm gave gains of 45.45%, 62.50% and 76.92%. The default behaved like 100 mm (0.10 m) in this test. This does not establish a universal Phoenix gain or imply that the wheels are wrong by 100 mm.

**Sources** — [CTRE measurement API](https://api.ctr-electronics.com/phoenix6/stable/java/com/ctre/phoenix6/swerve/SwerveDrivetrain.html) for inputs and units. [Team 999 desktop experiment](https://github.com/FRC999/2027Prototyping/blob/d7cf59c86db494d19e8c9201f6dd87e15a2a9a82/okf/discussion.md) and the recorded FusionCheck and OrderCheck outputs for Phoenix 6 version 26.3.0. The API does not specify this fitted equation.

## What happens on each of the four calls?

**2 of 4    Work in millimeters to make small corrections visible**

Let x be the current X estimate and z the next reading. Multiply their signed gap by 0.625 and add it to x. The result becomes the starting point for the next call.

```math
x_{\mathrm{new}}=x+K(z-x)=x+Kz-Kx=(1-K)x+Kz
```

```math
x_{\mathrm{new}}=0.375\,x+0.625\,z
```

The 37.5% multiplies **everything already in the estimate**, including older camera corrections. When the two positions match, their weighted parts add back to the same position.

### Follow the normal slot order

Multiply meters by 1,000. The simulated readings follow the team’s camera slot order.

| Call | Start X | Camera X | Gap | 0.625 × gap | New X |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1. 03 | 3000 | 2700 | −300 | −187.5 | 2812.5 |
| 2. 02 | 2812.5 | 2900 | +87.5 | +54.6875 | 2867.1875 |
| 3. 10 | 2867.1875 | 3100 | +232.8125 | +145.5078125 | 3012.6953125 |
| 4. 01 | 3012.6953125 | 3300 | +287.3046875 | +179.5654296875 | 3192.2607421875 |

**Call 1.** Camera 03 is 300 mm below the start. The correction is 0.625 × (−300) = −187.5 mm. Add it to 3,000 to get 2,812.5 mm.

**Call 2.** Camera 02 says 2,900 mm. That is below the original 3,000 but **above the new 2,812.5**. So the gap is +87.5 mm. The correction is +54.6875 mm. Reversing those two calls changes the sign of that correction.

**Call 3.** Camera 10 gives 3,100 − 2,867.1875 = 232.8125 mm. Multiply by 0.625 to get 145.5078125 mm. Adding it gives 3,012.6953125 mm.

**Call 4.** Camera 01 gives 3,300 − 3,012.6953125 = 287.3046875 mm. The correction is 179.5654296875 mm. The final estimate is **3,192.2607421875 mm**.

### Reverse the readings and change nothing else

| Order | After 1 | After 2 | After 3 | After 4 |
| --- | ---: | ---: | ---: | ---: |
| 03, 02, 10, 01 | 2812.5000 | 2867.1875 | 3012.6953 | 3192.2607 |
| 01, 10, 02, 03 | 3187.5000 | 3132.8125 | 2987.3047 | 2807.7393 |

The rows differ by 3,192.2607421875 − 2,807.7392578125 = **384.521484375 mm**. Both sequences match the recorded simulator outputs to their logged precision. Extra digits show the arithmetic only.

## Why does the first camera end up at 3.30%?

**3 of 4    Trace the influence of one reading through later corrections**

Write r = 1 − K = 0.375. Call the starting estimate x<sub>0</sub>. It already includes earlier wheel, gyro and vision information. Let z<sub>1</sub> through z<sub>4</sub> be the readings in submission order. Replace each preceding estimate with its formula to see which inputs survive.

```math
x_1=r x_0+Kz_1
```

```math
x_2=r(r x_0+Kz_1)+Kz_2=r^2 x_0+rKz_1+Kz_2
```

```math
x_3=r^3x_0+r^2Kz_1+rKz_2+Kz_3
```

```math
x_4=r^4x_0+r^3Kz_1+r^2Kz_2+rKz_3+Kz_4
```

The first reading starts at 62.5%. After call 2 it has 62.5% × 0.375 = 23.4375%. Call 3 leaves 8.7890625%. Call 4 leaves 3.2958984375%. Each row below counts how many calls came later. The prior was already present before all four.

| Input | Later calls | Calculation | Final share | If input rises 100 mm |
| --- | ---: | --- | ---: | ---: |
| Prior | 4 | 0.375⁴ | 1.9775% | +1.9775 mm |
| 03 | 3 | 0.625 × 0.375³ | 3.2959% | +3.2959 mm |
| 02 | 2 | 0.625 × 0.375² | 8.7891% | +8.7891 mm |
| 10 | 1 | 0.625 × 0.375 | 23.4375% | +23.4375 mm |
| 01 | 0 | 0.625 × 1 | 62.5000% | +62.5000 mm |

The five weights sum to 100% before rounding. If we change just one input by 100 mm and keep the gains fixed, the final estimate moves by that input’s weight times 100 mm. Camera 01 has about **19 times** the influence of 03 because 1 / 0.375³ ≈ 18.96.

### A majority of the weight is different from a large move

In our example the last camera has 62.5% of final X. Its actual correction is +179.565 mm. If its reading had exactly matched X after call 3, the same 62.5% gain would have produced a zero correction. At 2 m with one tag, σ = 60 × 2² = 240 mm and K = 100 / 340 = 29.41%. Last place alone gives no guaranteed majority.

### A two-camera proof

Let A and B be two readings with the same gain. Compute A then B, then swap them. The prior cancels when we subtract. The difference is zero if A and B agree.

```math
x_{AB}-x_{BA}=(rKA+KB)-(rKB+KA)=K^2(B-A)
```

Even a 100 mm disagreement changes the answer by 0.625² × 100 = **39.0625 mm** when the two calls swap places. That alone exceeds the team’s 20 mm localization goal.

## What changes with one combined call?

**4 of 4    Separate the weight of each camera from the strength of the update**

**First align the exposures.** At 4 m/s the robot travels 80 mm in 20 ms. Use wheel and gyro history to advance an earlier 3,000 mm reading to 3,080 mm at the later exposure. If the later camera reads 3,080 mm, the raw mean would trail by 40 mm.

### One batch, two different kinds of weight

For the stationary example no motion adjustment is needed. Stage 1 assigns each aligned center a weight proportional to 1 / σ². Each σ is 0.060 m, so each raw weight is 277.777… and each normalized share is 277.777… / (4 × 277.777…) = ¼.

```math
\bar x=\frac{2700+2900+3100+3300}{4}=3000\,\text{mm}
```

Option B keeps σ = 4 × ¼ × 60 = 60 mm because cameras can share survey errors. That gives the same K = 0.625 for one proposed update. Each camera supplies ¼ of the vision term, so its final weight is 0.625 / 4 = **15.625%**. The prior keeps 37.5%.

```math
x_{\mathrm{final}}=3000+0.625(3000-3000)=3000\,\text{mm}
```

**Final shares, from left to right**

| Method | Prior | 03 | 02 | 10 | 01 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Four calls | 1.9775% | 3.2959% | 8.7891% | 23.4375% | 62.5% |
| One call | 37.5% | 15.625% | 15.625% | 15.625% | 15.625% |

### Two tests that reveal the tradeoff

| Starting X = 3,000 mm | Four separate calls | One combined call |
| --- | --- | --- |
| One camera reads 400 mm high. The other three agree with X. | Last gives +250 mm. First gives +250 × 0.375³ = +13.18 mm. | Mean gap = 400 / 4 = 100 mm. Shift = +62.5 mm in any order. |
| All four correctly see a 100 mm error after wheel slip. | Shift = 100 × (1 − 0.375⁴) = +98.02 mm. | Shift = 100 × 0.625 = +62.5 mm. Recovery can take longer. |

A single batch removes the arbitrary order effect but still admits a biased reading. Cameras with lower σ get more weight regardless of order.

**Scope.** The fixed-gain proof is for this equal-time test. Late frames can revise estimator history. In the same simulation, submitting the ascending X values with timestamps 45, 30, 15 and 0 ms after a common origin produced 3,187.5 mm instead of 3,192.26 mm.

**Current status** — [Stage 1 was deployed for diagnostics](https://github.com/FRC999/2027Prototyping/blob/d7cf59c86db494d19e8c9201f6dd87e15a2a9a82/MechaRAMS%20vision%20system/SESSION_STATE.md). CTRE still receives separate measurements. The proposal is at most one submission per loop for a fresh aligned batch, zero for an empty batch. It does not wait for four cameras or combine across loops.
