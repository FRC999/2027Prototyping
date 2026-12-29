# Camera mounting accuracy and additional tags

**December 28, 2026.** The [14-tag map](PHOTONVISION_FIELD_2026.md) is ready
for import. The last verified devices have ten tags. The following placement
ideas are for discussion. No new transforms or requirements have been applied.

## Can we use fewer measurements?

Potentially. Each full tag adds four image corners. A wide horizontal span
helps constrain orientation, including roll. Different heights and distances
help separate translation from rotation. For example, a small pitch change
moves a ray by roughly range × pitch change in radians. A 1° change corresponds
to about 35 mm at 2 m and 87 mm at 5 m. A fixed height error stays the same
at both distances. Combining views across distances helps tell them apart.
Sideways motion provides a similar check on translation and yaw.

A wide view may cover multiple pairs. At long range each tag also occupies
fewer pixels. Mix wide views with closer ones. Thirty frames and six tags at
one stop still share one measured corner and heading. Repeating an incorrectly
measured corner cannot fix that bias. All six mount parameters need varied
observations and a check on fresh placements.

### Two visibility predictions for the next visit

Use the [four-stop field plan](CAMERA_PLACEMENTS_14.md) for the next visit.
The examples below illustrate multi-pair visibility and are superseded for placement selection.

These are **robot centers**, not values to type into the corner fields.
The projections use the matching session's camera matrices and distortion,
operating resolutions, 165.1 mm tag squares and the provisional mounts in
Constants.java. Transform the four corners into each camera, project with
OpenCV and count a front-facing tag if all four corners fall inside the image.
No occlusion, blur, lighting, mounting error or detection threshold is modeled.

| Robot center, yaw | Rear left 03 | Rear right 02 | Left rail 10 | Right rail 01 |
|---|---|---|---|---|
| (2.000, 3.500) m, 180° | 17/28, 19/20 | 17/28, 21/24 | 18/27, 31/32 | 25/26 |
| (1.500, 1.500) m, 180° | 19/20, 31/32 | 17/28, 19/20, 21/24 | 18/27 | 21/24, 25/26 |

In the first view, 02 could see the low and high pairs on different walls,
917 mm apart vertically. In the second view the six tags would be about
4.34–6.12 m from 02. The shortest projected edge is only about 19 pixels.
Check actual IDs and corner quality in the live feed. At 180° the bare
**front left** is 0.34925 m below the center on both field axes. For the first
example that is (1.65075, 3.15075) m. Enter the independently measured corner,
not the prediction. These are optional views after the row 4 validation repeat.

### How much data do we already have?

Replaying the eight working placements after extending the map gives the
same fits. The added tags have no observations in these records. Counts
below exclude validation rows 3–5 and refer to this working copy only.

| Camera | Fit placements | IDs used in fit | More to reach six |
|---|---:|---|---:|
| Rear left 03 | 4 | 29, 30, 31, 32 | 2 |
| Rear right 02 | 5 | 29, 30, 31, 32 | 1 |
| Left rail 10 | 2 | 29, 30 | 4 |
| Right rail 01 | 5 | 19, 20, 31, 32 | 1 |

Six distinct usable fit placements per camera is the solver's minimum for
placement-resampled uncertainty intervals with its default 100 draws.
It does not establish accuracy. Camera 10's free fit puts X around −1.29 m,
outside the frame. Prioritize new, unambiguous views of other pairs for 10.
Do not apply these fits. Compare measured heights, shifts when a pair is
omitted, and validation errors before proposing a mount change.

## What can be reused

The [December 27 trial](ARCHITECTURE_AND_DEPLOYMENT.md#december-27-localization-trial)
used provisional transforms from a nine-record session.

| Records | Use and remaining question |
| --- | --- |
| 1–6 | Camera 10 saw tags at 180°. The entered front-left corner and the rear-left interpretation used for the trial differ by 698.5 mm. Resolve this from original evidence before counting these placements. |
| 7–8 | Two 0° placements used for cameras 03, 02 and 01. |
| 9 | Held out manually despite its Fit label. Preserve as independent validation if it was never used for tuning. |

The [original 14 records and three working copies](../CONTINUE.md#restore-the-tools)
are in the repository. Confirm camera identities, the corrected tag survey,
lens settings and unchanged mounts before reuse. Count usable placements separately
for each camera. The previous 60 mm fused and 67 mm camera-only errors at one
surveyed center do not establish the error of any individual mount.

## Earlier third-tag ideas

Try a third tag at a different height from each existing pair. Look through
each camera at intended distances before fixing the location. Aim for a
triangle spread across the image, with all corners visible. A different depth
can add geometric diversity if it can be surveyed accurately.

| Existing IDs | Surveyed center heights | Proposed third center height |
| --- | ---: | ---: |
| 19, 20 | 686, 687 mm | 1,200–1,400 mm |
| 21, 24 | 1,222 mm | 500–700 mm |
| 29, 30 | 556, 556 mm | 1,100–1,300 mm |
| 31, 32 | 540, 540 mm | 1,100–1,300 mm |

These ranges are planning suggestions. None is a deployment coordinate.
If approved, assign unique IDs and survey the actual center, orientation and
printed black-square size for each addition. Update the robot layout, deploy
JSON and layout tests together. Import the same map on both Orange Pis.
See [PhotonVision MultiTag](https://docs.photonvision.org/en/latest/docs/apriltag-pipelines/multitag.html).
The current capture routine skips IDs outside its survey.

The [solver](../VisionTestingAndCalibration/tools/camera-calibration/solve.py)
already uses all four corners of every usable surveyed tag. Three tags can
supply 12 corners in one view, but all share the same placement error.
Keep the original session intact. The solver rejects mixed layouts. Use a
separate session for a revised map unless a reviewed conversion has reconciled
the surveys and camera settings.

## Proposed collection and stopping criteria

- The earlier sparse-view planning estimate was 12–15 fit placements per
  camera. Use the updated per-camera counts above for the current session.
- With three well-distributed tags regularly visible, review an initial fit
  after 8–10 distinct placements per camera. This is a checkpoint, not a
  demonstrated reduction in the number needed.
- Reserve 3–5 additional independent validation placements per camera.
  One placement can serve several cameras. Total stops depend on actual coverage.
- Keep the current 30-frame captures. Vary depth, lateral position, heading,
  tag IDs and elevation. Measure a bare-frame corner and heading for every
  mount fit. At each review, compare free, bearing and height-assisted fits.
  Inspect the 95% intervals and shifts when omitting one placement or tag group.
- Discuss ±5 mm translation and ±0.2° angle uncertainty as provisional targets.
  Confidence intervals alone cannot prove absolute accuracy. Validate at new
  measured corners. The solver's held-out XY check uses supplied heading and
  does not independently validate yaw. A 20 mm localization goal remains open.

## Separate healthy camera references

The static records contain tag corners and lens data, but no synchronized
three-axis Pigeon history. After confirming the mounts, use a new
[Stage 1 health log](VISION_STAGE1.md#camera-health) for the camera-minus-gyro
reference. The current display is RAW. Do not absorb a shared field-heading
error or a faulty mount into a baseline.

1. Independently verify chassis alignment and the gyro field reference with
   the laser. Capture while stationary on level ground. The angular check alone
   does not require surveyed corner XY. It can run alongside a surveyed fit.
2. Try six five-second stops covering 0°, +90°, −90° and 180° and two more
   viewpoints. Aim for three useful locations and two tag groups per camera,
   around 100 unique MultiTag samples per view if possible, plus a held-out view.
3. Use fresh AngleVote observations and unique capture timestamps. Estimate
   signed yaw, pitch and roll offsets per placement using medians after
   unwrapping angles. Give each placement equal influence. Review the median
   and robust spread (1.4826 × median absolute deviation) across placements.
4. Check for dependence on tag group, distance and heading. Validate the
   proposed offsets on an independent view and review results with the owner
   before changing Constants.java. No change to localization or driving is proposed.
