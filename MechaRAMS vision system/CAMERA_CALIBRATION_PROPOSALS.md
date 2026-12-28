# Camera mounting accuracy and additional tags

**For review, December 28, 2026.** The goal is to reduce errors in each camera's
position and orientation relative to the chassis. The [eight-tag survey](PHOTONVISION_FIELD_2026.md)
remains active. No additional IDs, positions or field changes have been approved.

## What can be reused

The [December 27 trial](ARCHITECTURE_AND_DEPLOYMENT.md#december-27-localization-trial)
used provisional transforms from a nine-record session.

| Records | Use and remaining question |
| --- | --- |
| 1–6 | Camera 10 saw tags at 180°. The entered front-left corner and the rear-left interpretation used for the trial differ by 698.5 mm. Resolve this from original evidence before counting these placements. |
| 7–8 | Two 0° placements used for cameras 03, 02 and 01. |
| 9 | Held out manually despite its Fit label. Preserve as independent validation if it was never used for tuning. |

Retrieve the original session JSON or closed WPILOG from the capture laptop
using the [static calibration guide](STATIC_CAMERA_CALIBRATION.md). The raw session
is absent from this checkout. Confirm camera identities, the corrected tag survey,
lens settings and unchanged mounts before reuse. Count usable placements separately
for each camera. The previous 60 mm fused and 67 mm camera-only errors at one
surveyed center do not establish the error of any individual mount.

## Candidate third tags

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

- With the current layout, aim for 12–15 distinct fit placements per camera.
  For 03, 02 and 01 this means 10–13 additional placements if both earlier
  records are usable. Camera 10's remaining count depends on the corner review.
- With three well-distributed tags regularly visible, review an initial fit
  after 8–10 distinct placements per camera. This is a checkpoint, not a
  demonstrated reduction in the number needed.
- Reserve 3–5 additional independent validation placements per camera.
  A placement can serve several cameras. The earlier estimate of 20–30 more
  robot placements overall depends on actual tag coverage.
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
