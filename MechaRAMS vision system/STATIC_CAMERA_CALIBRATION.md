# 2026 static camera calibration

See [proposed additional placements and third tags](CAMERA_CALIBRATION_PROPOSALS.md)
for planning. The instructions below use the current survey.

Use the **bare 2026 chassis**, two Orange Pis, four PhotonVision cameras and the
[14-tag field updated December 28](PHOTONVISION_FIELD_2026.md). Keep Driver Station
in **Test → Disabled** throughout each capture. No controller button or enable
is required. The widget reads image observations independently of normal robot
localization. It cannot command motion, write camera mounts or change fusion weights.

**Units** — Enter the measured frame corner X and Y in **meters**. Enter camera
heights and distance uncertainties in **millimeters**. Angles are **degrees**.
Every screenshot below uses synthetic test data. Never deploy those example values.

## 1. Prepare the laptop and robot

1. In WPILib VS Code 2026, open `VisionTestingAndCalibration` on
   `codex/vision-two-orange-pis-four-cameras`. Open **Terminal → New Terminal**
   with PowerShell in the folder containing `gradlew.bat`.
2. For each new Windows account, close SmartDashboard. With 64-bit Python 3.13
   and the WPILib 2026 desktop tools installed, run the following once. Repeat
   after pulling a widget or solver update. Initial installation needs internet.

   ```powershell
   .\tools\camera-calibration\Install-StaticCamera.ps1
   ```

   The installer builds the JAR in your SmartDashboard extensions directory and
   installs an isolated Python environment under `%LOCALAPPDATA%\Team999\CameraCalibration`.
   Use `-Python` with the full path to `python.exe` if necessary.
3. When authorized and connected to the team 999 robot, deploy this branch.
   Use **Ctrl+Shift+P → WPILib: Deploy Robot Code**. Wait for the deploy to
   complete. This build retains the four provisional camera mounts.
4. Use the [field import guide](PHOTONVISION_FIELD_2026.md) on each Pi. Check
   the camera names, resolution and focus. The notebook uses the compiled
   map for IDs **17, 18, 19, 20, 21, 24, 25, 26, 27, 28, 29, 30, 31 and 32**. The solver assumes a
   **165.1 mm** tag edge, measured at the detected outer black square, excluding
   the white margin. Verify the print dimensions and the surveyed faces before
   relying on the corner solution. This value comes from the project's
   `VisionConstants.TAG_SIZE_METERS`.

## 2. Verify lens calibration before measuring mounts

An existing valid calibration for the **same physical camera, lens, focus and
operating resolution** can be reused. A cloned Pi image alone does not establish
that relationship. Otherwise complete this step separately for each camera.

1. Browse to `http://<Pi-address>:5800`. Open **Cameras**, select the physical
   camera and open **Camera Calibration**. Click the operating resolution if
   already listed to inspect its calibration.
2. For a new calibration, use your flat ChArUco target or click **Download**
   for PhotonVision's target. Print at actual size and mount it flat.
3. Set the operating resolution. Enter the actual board's square counts,
   dictionary, measured square spacing and marker size in the units shown.
   Do not assume the supplied board matches the default pattern. Check the
   old-pattern selector against how your board was generated.
4. Click **Start Calibration**. Collect at least 12 sharp, distinct views
   covering the center, all edges and corners, different angles and distances.
   Verify the detected overlay lines up with the intersections.
5. Click **Finish Calibration**. Review the result for that resolution.
   Repeat for all four cameras, then select each camera's AprilTag pipeline.
6. Check that a physical tag appears with the correct ID. MultiTag visibility
   is optional for static captures. The solver uses raw detected corners, the
   camera matrix and lens distortion. A feed missing calibration can log frames
   but cannot produce a valid fit.

See [PhotonVision v2026.3.4 lens calibration](https://docs.photonvision.org/en/v2026.3.4/docs/calibration/calibration.html)
and [MultiTag settings](https://docs.photonvision.org/en/v2026.3.4/docs/apriltag-pipelines/multitag.html).

## 3. Open the widget and identify the cameras

1. In **FRC Driver Station → Operations**, click **Disable**, select **Test**,
   and confirm communications and robot code are green. Keep the robot disabled.
2. Start WPILib SmartDashboard. In the SmartDashboard view click
   **View → Add... → Team 999 Static Camera Calibration** once. To move it,
   check **View → Editable**, drag the panel, then uncheck **Editable** to use
   the controls. Choose **File → Save** to keep the layout.
3. Open **Camera setup**. For each physical position enter its exact, globally
   unique PhotonVision nickname. These fields select read-only feeds for this
   session. They do not rename the devices or configure normal vision.
4. Measure each lens center above the same level floor the wheels touch.
   Enter **Lens height (mm)**. Leave a field blank if unknown. To request a
   height-assisted solve, also enter the estimated one-standard-deviation
   uncertainty of that measurement in **Height 1σ (mm)**. With height alone
   you still get the free-fit comparison. Do not enter zero for a perfect prior.
5. **Other 1σ estimates** are optional. Enter your estimates of laser corner
   placement error in mm, chassis heading error in degrees and tag survey
   position error in mm. A blank contributes no additional simulated error.
   Unspecified error sources can make the reported intervals optimistic.
6. Click **Apply setup**. Return to **Capture**. Check that the row for the
   camera you are observing responds when its field of view changes.
   A live camera with `[]` sees no tags. Check the camera name and feed if
   **Live** is **No**. Resolve **Check intrinsics** before using those results.

![Camera names and optional height measurements in a simulated session](static-camera-setup.png)

## 4. Enter one laser-measured placement

1. Remove bumpers. Identify the robot front. Left and right are from the
   robot's perspective looking forward. Use the outside of the bare chassis
   rails, excluding brackets, fasteners and bumpers.
2. Establish the field axes from the original survey. X increases from the
   29/30 wall toward the 19/20 wall. Y increases from 31/32 toward 21/24.
   The origin is the intersection of the extended X=0 and Y=0 tag planes.
   Measure from those planes, accounting for any offset to a wall or tape line.
3. With the laser reference aligned to a field axis, square a frame rail by
   checking for equal perpendicular gaps near both ends. Use the intersection
   of the outside rail faces as the corner, projected vertically onto the floor.
   A yaw error here can look like a camera yaw error. The solver assumes a level
   robot, on its wheels, with the frame centered on its steering pivots.
4. Select the exact **Bare frame corner** you measured. Enter **X (m)** and
   **Y (m)** with a decimal point. A distance of 2350 mm is entered as `2.350`.
5. Select the heading of the robot's front.

| Front points toward | Heading |
|---|---|
| 19 / 20 | 0° (+X) |
| 21 / 24 | +90° (+Y) |
| 31 / 32 | −90° (−Y) |
| 29 / 30 | 180° (−X) |

6. Read the calculated center. The frame is 0.6985 m square. For example,
   **Rear right**, X=4.65075 m, Y=2.65075 m, heading 0° gives X=5.00000 m,
   Y=3.00000 m at the center. These numbers illustrate the units only.
7. Click **Capture position** once. Keep the robot still until the completion
   message. Each camera collects up to 30 distinct observations with a surveyed
   tag during a three-second window. All four finish early if all reach 30.
   A camera can contribute one, two or more tags per frame. A frame with eight
   tags still counts once. Unknown IDs are visible in the live feed but omitted
   from the saved survey observations. An empty view cannot block other cameras.
8. **Frames** shows the current or most recent capture. **Positions** counts
   distinct training centers and headings for that camera. The **Session log**
   records every capture and the union of IDs per camera. Repeats add samples.
9. If necessary click **Undo last**. To exclude an older capture, go to
   **Session log**, type the record number and click **Exclude / restore #**.
   Repeat to restore it. Re-capture incorrect coordinates. The original records
   remain available. Recalculate after changing the data.

![Simulated capture with the robot center and multiple visible tags](static-camera-ready.png)

## 5. Build coverage and reserve a test placement

For this survey, use the [placement sketch, corner coordinates and predicted IDs](CAMERA_PLACEMENTS_14.md).
V and W are validation only. A–D are the proposed fit stops. E and F are backups.

Move in roughly 0.5 m increments where practical. Try both sideways and depth
changes. Rotate to other cardinal headings. Include a range of elevations,
especially higher tags 21/24 and lower tags 17/28. One tag is usable.
See [predicted views and fit counts](CAMERA_CALIBRATION_PROPOSALS.md#can-we-use-fewer-measurements)
for examples where several pairs may fit in one image.

For at least one **new** placement, check **Validation only** before clicking
**Capture position**. Uncheck it before the next training measurement. The solver
excludes all repeats of that same center and heading for the participating camera.
A validation placement is strongest when it differs from the training positions.
One pose alone cannot establish repeatability. The solver needs multiple distinct
training poses and a well-constrained fit. A low-noise but biased camera is possible.

## 6. Solve and inspect

1. Click **Calculate poses**. The laptop runs the solver. Wait for **Completed**.
   Open **Results** and select each camera in the dropdown.
2. **Free** uses all four image corners per surveyed tag. **Bearings** uses the
   center ray from the intersection of the undistorted tag diagonals. These are
   related checks on the same imagery. **Height fit** adds the measured lens
   height and its uncertainty. Look at the free Z minus measured height before
   relying on a height-assisted result.
3. Check the approximate 95% intervals. The laptop resamples complete robot
   placements 100 times for the free fit. Intervals require at least six training
   placements and enough successful fits. The covariance matrix and parameter
   standard deviations are also stored. These are conditional estimates. Uneven
   flooring, lens-model errors, printed sizes and systematic survey bias can
   remain outside them.
4. Check **Independent** XY errors for validation-only captures and the
   **Leave-one-out** results for withheld training placements. Both use the
   specified heading. Neither measures independent yaw accuracy.
5. Scroll for individual tag and pair omission results. A large shift warrants
   comparison across cameras and an independent survey check. Never move a
   surveyed tag based solely on that shift. Range comparisons use available
   PhotonVision transforms, which may depend on the MultiTag solution.
6. Select and copy a `measuredCamera(...)` line if needed for review. The
   display uses mm and degrees, but the Java lines convert XYZ back to meters.
   No numbers are applied automatically. Normal vision trust remains unchanged.

![Example results from simulated images only](static-camera-results.png)

## 7. Preserve and recover the data

1. **Capture position** writes each completed capture to the current WPILOG and
   the laptop saves the working session in
   `%LOCALAPPDATA%\Team999\CameraCalibration\sessions`. Reopening the widget
   restores the active session. Use **New session** when changing physical
   cameras, lens calibration, the field or mounts. Check any retained setup.
2. After calculating poses, click **Save calibration to log**. This sends the
   whole session, including earlier positions, exclusions, height inputs,
   field geometry, fits and uncertainty, back to the current robot log.
   Saving before calculating preserves inputs only. Wait for the acknowledgment
   of all parts. This confirms receipt by the robot. It cannot guarantee a disk
   flush. A local copy remains available if the transfer is interrupted.
3. Still disabled, click the existing **Close Current Log And Start New
   (Disabled Only)**. Wait for `Logging/RotationPending` to clear and the
   rotation count to increment. Download the **closed** file, not the new
   empty one. Avoid the separate delete-logs button.
4. In Driver Station click the gear icon and **Upload WPILogs**. Look in
   `C:\Users\Public\Documents\FRC\Log Files\WPILogs`. Alternatively use the
   [WPILib download tools](https://docs.wpilib.org/en/stable/docs/software/telemetry/datalog-download.html)
   for `/home/lvuser/logs`.
5. For offline work, from the robot project in PowerShell run
   `.\tools\camera-calibration\Open-StaticCamera.ps1`. Click **Session log →
   Open session or WPILOG…**, select the downloaded file or a local JSON session
   and click **Open**. The widget creates a working copy. Check record count and
   results before relying on the log. Click **Calculate poses** to recompute.
6. To continue on another laptop, install the widget there and copy the session
   JSON or the completed WPILOG. Measurements are local data, outside Git.

![History and per-camera tag lists from simulation](static-camera-log.png)

### Command-line recovery

From `VisionTestingAndCalibration`, use PowerShell. Replace file paths with
your own. The first command below computes results. Add `--extract` to recover
a saved session without recomputing. For multiple sessions in one log the tool
lists their IDs. Add `--session` followed by the desired ID and run again.

```powershell
$python = "$env:LOCALAPPDATA\Team999\CameraCalibration\venv\Scripts\python.exe"
& $python -B .\tools\camera-calibration\solve.py C:\data\capture.wpilog C:\data\analysis.json
```

For help diagnosing a failed solve, inspect `%LOCALAPPDATA%\Team999\CameraCalibration\solver.log`.
A partial snapshot is ignored. Individual completed captures in the same log
may still be recoverable. Each session records telemetry under
`Calibration/StaticCamera/Capture` and `Calibration/StaticCamera/Snapshot`.
