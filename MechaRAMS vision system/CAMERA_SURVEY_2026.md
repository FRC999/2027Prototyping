# Find each camera's position and angles

[Wheel procedure](START_HERE_2026.md) · [Field and Pi setup](FIELD_AND_PHOTONVISION_2026.md) · [Blank sheet](CALIBRATION_SHEET_2026.md)

**Goal for each slot** — three distances in meters and three angles in degrees, measured from the robot to the camera. Check the physical survey against independent raw MultiTag captures. No camera mount has been measured on this robot yet. The four real slots start in **SURVEY ONLY**. No pose from an empty slot can enter the estimator, jitter capture or seeding. The synthetic mounts exist only for desktop tests.

## 1. Establish the center of rotation

1. With power isolated, place the robot on a level surface on its competition wheels. Fit its normal battery and running loads, secure mechanisms and camera cables, and let the suspension settle. Document missing components. Do not measure height with the robot raised. Each camera must remain rigidly fixed to the chassis. Stop if a camera moves with a mechanism.
2. Mark the actual forward direction using the Worlds marks. Stand behind the robot facing forward. Use **+X forward, +Y left, +Z up**. Tape a label on each bracket with its slot number. Photograph the lens and its upright reference. See [PhotonVision coordinate axes](https://docs.photonvision.org/en/v2026.3.2/docs/apriltag-pipelines/coordinate-systems.html).
3. Repeat the four pivot drops on the floor. If the drive blocks access, extend the fixed pivot position to an accessible point with a straightedge and square, then subtract the measured extension. Do not substitute tread centers, a bumper corner, electronics or the gyro. Measure both diagonals. Their intersection should agree with the midpoint of the front and rear axle midpoints. This is **O**, the default kinematic center projected to the floor. A software-selected pivot used during a maneuver never changes this mount origin.
4. Tape a line through rear midpoint B, O and front midpoint F. Label the front end **+X**. Square a second line through O and label its left end **+Y**. Extend both past the robot with the line laser or string. Check the perpendicular with a 3-4-5 triangle. If O is under the robot, mark both ends of each axis outside it and use parallel offset lines at measured distances.

```text
                      FRONT  +X
                          ↑
         FL pivot  ●──────F──────●  FR pivot
                          │
  LEFT  +Y  ←──────────── O ────────────  −Y  RIGHT
                          │
         BL pivot  ●──────B──────●  BR pivot
                          ↓
                       BACK  −X

  Looking down from above. +Z comes out of the page.
```

## 2. Measure X, Y and Z with the lasers

Follow the [laser and power precautions](START_HERE_2026.md#2-align-the-wheels-mechanically) every time. Use a plumb bob if an approved beam path is unavailable. Keep the beam away from lenses. Put matte reference cards beside the housing.

1. Identify the optical center from the camera drawing if available. Otherwise use the center of the lens opening as a **provisional proxy**. Record the proxy, estimated uncertainty and any known lens depth correction. The front glass, sensor plane and optical center can differ. A caliper on the case alone cannot resolve this.
2. Put two perpendicular matte reference tabs on a rigid support adjacent to the lens. Mark the center height and horizontal center from the housing with calipers or a square. If offset from the center, record the offset vector with signs. Do not press against the lens, obscure the mounting screws or load the bracket.
3. Set the vertical plane through the first reference mark, parallel to robot X. Check parallelism using equal distances from the X line at two far-apart floor points. Mark the plane trace on floor tape. Turn the laser off. Repeat perpendicular to X through the second mark. The two traces locate the proxy's floor projection after subtracting any tab offsets. Check with a plumb bob from the same proxy.
4. From the O cross-line (X=0), measure **parallel to the robot's X axis** to that drop. Forward is positive and rearward negative. From the centerline (Y=0), measure **parallel to Y** to that drop. Left is positive, right negative. Do not use a diagonal tape length.
5. If O is inaccessible, place a transverse line a known distance R behind O and a longitudinal line L to its right. Measure forward from the rear reference and leftward from the right reference. Compute `X = forward reading − R` and `Y = left reading − L`. Example only, 610 mm forward from a line 400 mm behind O gives +210 mm. A 205 mm reading left of a line 400 mm to the right gives −195 mm.
6. Use the horizontal plane. Measure its height H above the floor at O or a verified equal-height reference. Put the vertical rule beside the lens reference. If the center is 85 mm above a plane 440 mm high, Z is 525 mm. Subtract if below. Check with a direct floor measurement. Divide all final millimeters by 1000.
7. Repeat from the opposite side with a second student. Record both observations and the repeat spread. Repeat for all four cameras. The camera's viewing direction does not determine its X or Y sign.

## 3. Measure yaw, pitch and roll independently

The printed side of the camera case may be crooked relative to the optical axis. The following is a mechanical starting estimate. Use the MultiTag comparison to check it. Keep the actual streaming orientation fixed.

1. Identify a flat face perpendicular to the lens axis from the drawing. Verify it is fixed. Hold a square or alignment jig against that face with a straightedge projecting **parallel to the viewing direction**. Use a fixture clear of the optics. Never attach a laser to the lens. If no true face exists, document this uncertainty and obtain extra independent field poses.
2. Mark a near point P and a farther point Q on the same straightedge, as far apart as practical. Q is in the direction the camera looks. Drop each to the floor and measure signed X and Y from O as above. Measure both heights with the horizontal plane. Compute `dx = XQ − XP`, `dy = YQ − YP`, `dz = ZQ − ZP` and `h = sqrt(dx² + dy²)`.
3. Compute yaw as `atan2(dy, dx)` and pitch as `−atan2(dz, h)` in degrees. In **Excel or Google Sheets**, where ATAN2 takes X first, enter `=DEGREES(ATAN2(dx,dy))` and `=-DEGREES(ATAN2(h,dz))` using actual cell references. A forward camera looking left has positive yaw. A backward one can be near ±180°. Looking up gives negative pitch. If h is nearly zero, stop and ask the mentor to use full 3D orientation tooling.
4. For roll, stand **behind the camera looking along its view**. Identify the image's physical top edge with image rotation accounted for. Measure the height of its left and right ends using the horizontal plane. If the camera's left end is higher, roll is positive. A digital angle gauge zeroed on a level datum gives a first approximation. For a pitched camera use `roll = asin((leftHeight − rightHeight)/(edgeLength × cos(pitch)))` for a nearly upright camera and a true transverse edge. Use consistent angle units. This formula cannot distinguish an upside-down camera. For a sideways or inverted camera check orientation against the full MultiTag result and physical top mark. Do not assume zero roll.
5. Worked example only. If Q is 400 mm forward, 100 mm right and 100 mm up from P, yaw is approximately **−14.04°**, pitch **−13.63°**. A one-degree pointing error at 4 m corresponds to roughly 70 mm transverse displacement. Recheck any small measured baseline before trusting an angular estimate.

## 4. Supply an independent robot position

1. Identify the **field origin A** and the +X and +Y floor lines used in the field creator. The next measurements use those fixed field axes. Leave the robot on level ground. Choose a location where this camera can see at least two mapped tags. Face the camera toward them by positioning the **entire robot** with power isolated.
2. Measure the field X and Y of F and B, the front and rear pivot midpoints. Use perpendicular drops to the field baselines. Record both points. Transfer the center directly or calculate `robot X = (XF + XB)/2` and `robot Y = (YF + YB)/2`. These are absolute coordinates, not distance from the wall holding the tags.
3. Find the robot heading using `atan2(YF − YB, XF − XB)` in degrees. Use 0° only when the chassis points along field +X. If it faces +Y use +90°, and when facing −X use 180° or −180°. A rear-facing camera may require turning the robot 180°. Enter the **robot's** heading regardless of camera direction. Extending the chassis line beyond F and B improves angular precision.
4. Cross-check by remeasuring the two endpoints and the distance to a known reference. Never take this robot pose from odometry, the gyro, another camera or the fused field display. The survey assumes robot Z, roll and pitch are zero. A tilted floor or elevated robot breaks that assumption.

## 5. Capture the optical estimate

1. Remove all measuring gear and switch lasers off. Power up with **Driver Station → Disable**. Do not enter enabled Test. Verify the physical marks still match. In both Pi browsers check MultiTag using **Dashboard → Targets**, then leave the robot untouched. Confirm **Survey Field** matches the file.
2. In SmartDashboard click the value beside **Survey Camera**. Press **Ctrl+A**, type **0**, then **Enter**. Enter the measured field coordinates in **Survey Robot X m** and **Survey Robot Y m** and the signed chassis angle in **Survey Heading deg** the same way. Read all four numbers back with your partner. Check **Camera 0** shows the expected nickname. **SURVEY ONLY** is correct for an unmeasured mount.
3. Click **Survey - Capture (Disabled Only)** once. Watch **Survey Status** show **COLLECTING** with the selected nickname. After a half-second settling interval, **Survey Samples** should climb. Do not touch the robot or change inputs. **Survey - Cancel** ends the run.
4. Wait for exactly **100** samples and **REVIEW** with the correct name. Record **Mount X m**, **Mount Y m**, **Mount Z m**, **Mount Roll deg**, **Mount Pitch deg**, **Mount Yaw deg**. Save a screenshot. Results are suggestions only. The calculation averages raw field-to-camera MultiTag poses and applies the inverse independently measured field-to-robot pose. It does not need an existing mount or a seeded estimator.
5. Repeat without moving. Isolate power, move the robot to a second range and lateral position, resurvey O and heading, then repeat. Include a third pose at a different heading and reserve a fourth as a blind check. Return to the first marks to test repeatability. For each repositioning start again at section 4. Select slots **1, 2, 3** in turn and repeat the entire sequence. One camera at a time is sufficient.
6. If the count stays at zero, check that the correct camera sees two known mapped IDs in the **same MultiTag solve**, 3D is enabled, the hostname and nickname are unique, clocks are synchronized and the layout is identical. **TIMEOUT** means fewer than 100 valid frames in 15 s. **ABORTED** means enabled, motion or disconnection. **REJECTED** indicates invalid inputs or state. Correct the cause and retry. Old values after a failed capture are unusable.
7. Compare physical and optical results across positions. Compare angles across ±180° by shortest difference, so +179° vs −179° differs by 2°. Never average those as zero. If estimates disagree beyond the recorded survey uncertainties, **leave the slot empty**. A common error across cameras suggests the field origin or tag measurements. Range-dependent drift suggests lens calibration or tag scale. A single bad camera suggests its cable identity, bracket, focus or angle. Recheck after tightening.

## 6. Install one approved result at a time

1. Agree on the six values with the mentor and keep the raw worksheet. In VS Code use **Ctrl+P → Constants.java** and **Ctrl+F → REAL_MOUNTS**. Find the matching slot comment 0–3. Replace just that slot's `Optional.empty()` with `CameraCalibration.measured(x, y, z, roll, pitch, yaw)` using the six **numeric** values in meters and degrees. Keep the row separator comma where present. Do not type units or degree symbols.
2. Example of syntax only, **never deploy this invented example**. A hypothetical surveyed camera at +210 mm forward, 195 mm right, 525 mm up, level roll, 13.63° up and 14.04° right would use `CameraCalibration.measured(0.210, -0.195, 0.525, 0.0, -13.63, -14.04)`. Never copy a SIM_MOUNTS row. To withdraw a camera, restore its `Optional.empty()` and redeploy.
3. Press **Ctrl+S**. Check **Source Control** for exactly one intended row. Build, deploy and restart disabled using the [wheel guide](START_HERE_2026.md). Confirm **Camera N** changes to **CONFIGURED** for that slot. This means configuration is present. It does not prove connectivity or accuracy.
4. At the withheld field pose compare the surveyed robot coordinates with that camera's **Vision/CameraN/LastAcceptedPose** in AdvantageScope. Use **File → Connect to Robot** and expand **AdvantageKit → RealOutputs → Vision → CameraN**. Check **Connected**, **AcceptedFrames**, **RejectedFrames** and **LastRejectionReason**. Require fresh accepted samples while reading LastAcceptedPose. A retained value may be stale. Compare each camera to the independent survey before judging the fused pose.
5. Optional stationary jitter test. In SmartDashboard enable only the desired **Jitter Include 0** through **Jitter Include 3**. Click **Start Camera Jitter Capture (Disabled Only)**. Keep stationary. Inspect each selected **Vision/CameraN/Jitter/Ready**. **ComparisonReady** describes only slots 0 and 1. A timeout is not a completed set.
6. Repeat the edit, build and validation for each approved mount. Before using **Localization Check** also enter the actual rear frame width and center-to-rear distance in meters. Both start at zero to prevent reuse of old frame geometry. Start a new reference after any change.
7. With all four connected, record a stationary log, then test each Pi separately by powering down before changing wiring. Verify loss of either Pi affects only its two slots. Restore both, reboot, recheck identity and the withheld pose. Save the commit, JSON, two Pi exports, photos, worksheet, run IDs, frame ages and log files together. Motion and autonomous testing are separate qualification steps.
