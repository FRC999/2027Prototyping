# Four shared camera placements on the 14-tag field

[Print the student field sheet](CAMERA_PLACEMENTS_14.pdf) on US Letter,
double-sided, flipping on the long edge. The back has tag predictions and a capture log.

**Plan for the next visit.** Repeat validation row 4 at **V**, then take four
shared fit captures **A → B → C → D**. Watch camera 10 at V. If it misses
the tags or only sees clipped edges, use **W** as its independent check.
**E and F** are optional fit backups. No robot motion is programmed.

![Scale field plan with heading arrows, measured corners and expected tag IDs per camera](camera-placements-14.png)

## Field card

The field is 7.5 × 5 m between tag planes. +X goes right, +Y goes up.
Each square represents the 698.5 mm bare chassis. Its arrow points toward
the robot front. The dark dot is the **corner to measure**, seen from above.
Left and right always follow the robot. At 180° front left is the lower left
on this sketch. At −90° front left is the lower right.

| Stop | Use | Center X, Y (m) | Heading | Corner | Target corner X, Y (m) |
|---|---|---|---|---|---|
| V | Repeat row 4, validation only | 3.94825, 1.69825 | −90° | Front right | 3.599, 1.349 |
| **A** | Fit | 3.000, 2.600 | 180° | Front left | 2.65075, 2.25075 |
| **B** | Fit | 1.800, 2.000 | −90° | Front left | 2.14925, 1.65075 |
| **C** | Fit | 2.200, 3.200 | 0° | Front left | 2.54925, 3.54925 |
| **D** | Fit | 3.400, 4.400 | +90° | Front left | 3.05075, 4.74925 |
| E | Backup fit | 6.400, 3.200 | 0° | Front left | 6.74925, 3.54925 |
| F | Backup fit | 2.800, 1.600 | 180° | Front left | 2.45075, 1.25075 |
| W | Independent validation | 4.800, 3.000 | +90° | Front left | 4.45075, 3.34925 |

These are layout targets. The decimal places come from the half-frame dimension.
**Enter the actual measured corner in meters** even if it differs from the
target. Use the center column as a cross-check. Survey each stop independently.

1. After approval, use the [14-tag upload guide](PHOTONVISION_FIELD_2026.md).
   The last verified hardware had ten tags. Use the matching
   [14-tag session](evidence/camera-calibration/Team999-Precision-14-tags.json)
   on the laptop if camera identities, lens settings and mounts are unchanged.
2. Follow the [static capture guide](STATIC_CAMERA_CALIBRATION.md). In
   **Test → Disabled**, position the bare chassis, square the rails to the
   surveyed axes, select the listed **Bare frame corner** and heading, then
   enter the measured **X (m)** and **Y (m)**. Compare the live IDs with the
   table below. No tag combination is required by this plan.
3. Check **Validation only** for V and W. Clear it for every fit capture.
   Click **Capture position** once per stop. Keep still until completion.
   Read **Session log** to see which cameras actually contributed. A single
   usable tag counts. More frames at the same pose do not add a placement.
4. After D, select **Calculate poses → Results**. Check fit counts, measured
   versus fitted heights, uncertainty, pair omissions and independent XY errors.
   Compare V to the prior 12–19 cm rear-camera Y discrepancy after checking
   that 21 and 24 are flat and their centers are at 1.222 m. W gives 10 a
   different combination of walls. Retain validation rows 3–5 and save the
   session as described in the static guide. Review results before changing
   any camera transform.

## What each camera may see

The table lists projected tags with extra margin. Tags in parentheses could
also appear, closer to an image boundary, smaller or more oblique. Actual
visibility depends on the mounts, obstruction, exposure and corner detection.
The numbers are tag IDs. Camera numbers are nickname suffixes.

| Stop | 03 rear left | 02 rear right | 10 left rail | 01 right rail |
|---|---|---|---|---|
| V | 21, 24 | 21, 25, 26 (24) | (17, 19, 28) | 29, 30 |
| **A** | 19, 20 | 17, 21, 24, 28 | 31, 32 | 21, 24, 26 |
| **B** | 21, 24, 25, 26 | 25, 26, 30 | 19, 21, 24 (17, 28) | 29, 30 |
| **C** | 29, 30 | 29, 30 | 25, 26 | 18, 27 |
| **D** | 18, 27, 31, 32 | 19, 31, 32 (20) | 29, 30 | 19, 20 (17, 28) |
| E | 21, 29, 30 (25, 26) | 31, 32 (18, 27, 29, 30) | 21, 24 | 31, 32 |
| F | 19, 20 | 19, 20, 28 (17, 24) | 31, 32 | 21, 24, 25, 26 |
| W | 18, 27, 31, 32 | 19, 20 | 18, 27, 29, 30 | 19, 20 (28) |

At A, camera 02 can potentially see both 305 mm and 1,222 mm tags on
different walls. At B, camera 10 can potentially see tag 19 with 21 and 24.
At C, camera 10 gets a closer look at 25 and 26. D adds another heading and
a look at 29 and 30. All four cameras can see high pair 21/24 at least once
in this model. The 14 tags are covered collectively across A–D.

## Why four fit stops?

The [solver](../VisionTestingAndCalibration/tools/camera-calibration/solve.py)
starts attempting placement-based uncertainty intervals at six distinct
usable fit placements per camera with the default 100 resamples. A fit can
run earlier. Six does not establish accuracy or guarantee stable intervals.

| Camera | Existing fit placements | After A–D if all contribute |
|---|---:|---:|
| 03 | 4 | 8 |
| 02 | 5 | 9 |
| 10 | 2 | 6 |
| 01 | 5 | 9 |

Camera 10 needs four more, and one stop can add at most one per camera.
That makes four the smallest possible addition **for this checkpoint**
if the old placements are usable. Its old two-position fit was physically
implausible. Compare a fresh fit separately if those observations are in
doubt. For six fresh fit placements use A–F. If 10 misses B's high pair,
try E for 21/24. F offers a closer look at 31/32. Validation stops never
increase fit counts. A 20 mm localization error target remains unverified.

## How the positions were selected

Using the saved lens matrices and distortion, the provisional rigid transforms
in Constants.java and the surveyed 165.1 mm tag squares, project the four
corners of every tag into each camera. Use 1280 × 960 for 02 and 1280 × 800
for the other three. A projected view does not model physical obstructions.

- The initial 0.1 m grid covered X = 0.5–7.0 m and Y = 0.5–4.5 m at the four
  cardinal headings. Of 10,824 poses, 1,423 gave every camera a full pair.
  For ranking, require all four corners at least 55 pixels inside the image,
  shortest projected edge at least 24 pixels, and tag normal cosine toward the
  lens at least 0.42. These are planning assumptions only, with no software gates.
- For exhaustive comparison, retain centers on multiples of 0.2 m. Of 359
  qualifying poses, choose one at each heading, centers at least 1 m apart.
  Give every camera at least three different full pairs including 21/24.
  Cover all seven pairs across cameras. The pairs are 17/28, 18/27, 19/20,
  21/24, 25/26, 29/30 and 31/32.
- Compared **4,642,407 qualifying sets**. For each camera, J is the derivative
  of projected corner pixels with respect to mount X, Y, Z in meters and roll,
  pitch, yaw in radians. Use central differences with steps of 0.00001.
  Sum JᵀJ across the four views. Maximize the smallest log determinant of
  those four camera matrices, using equal pixel weights. This favors a
  well-constrained six-axis fit even for the weakest camera. The calculation
  uses only new views to avoid depending on questionable old measurements.
  It is optimal for this grid and score. Different error assumptions or a
  continuous search could yield other placements.
- Starting at V, the chosen A–D order minimizes straight-line distance among
  24 orders, about 5.61 m excluding turns and obstacles. The diagram gives
  standing positions only. E and F maximize the same score for the six-stop
  extension among 2,779 separated backup pairs at different headings. W
  favors a two-pair view with generous image margins for camera 10.

### Desktop checks and limitations

Reprojected ideal corners at A–D and A–F and passed them through the actual
laptop solver. It recovered the input transforms for all four cameras in both
noiseless cases. This tests the geometry and coordinate conventions only.
As a sensitivity check, perturbed each mount by all 64 sign combinations of
±40 mm on each axis and ±3° on each angle. At A–D, every camera retained
at least one planned tag fully in frame with a 20-pixel minimum edge and
cosine ≥ 0.42 in those trials. Some pairs dropped to one tag. These trial
offsets are examples, not measured tolerances or probabilities.

The previous V record contained no detections from 10. The model puts
17, 19 and 28 near its image boundary. Check live data before relying on V
for that camera. Neither a favorable projection nor a low fit residual
establishes real-world accuracy.
