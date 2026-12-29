# Load the 2026 practice field on both Orange Pis

**Ready to import after approval.** This branch has 14 tags. The last verified
hardware has ten. Import the same file once per Pi and deploy the matching
robot project during the same update. Robot deployment does not configure either Pi.
Keep Driver Station in **Test → Disabled** for the field check.

## Identify the file

Open the local checkout of `codex/vision-two-orange-pis-four-cameras`.
In File Explorer open `VisionTestingAndCalibration → src → main → deploy → apriltags`.
Select [practice-field.json](../VisionTestingAndCalibration/src/main/deploy/apriltags/practice-field.json)
when prompted below. The older `mecharams-two-tag-layout.json` belongs to the
2025 setup. The trial branch also has a demo file with the same practice-field
filename. Use the copy in **this branch**.

The map measures 7.5 m × 5 m between tag planes. These dimensions describe
localization coordinates. They do not describe clearance for driving.

| Edge of map | Tag IDs | Tag faces point toward |
|---|---|---|
| X = 7.5 m | 17, 19, 20, 28 | −X |
| Y = 5 m | 21, 24, 25, 26 | −Y |
| X = 0 m | 29, 30 | +X |
| Y = 0 m | 18, 27, 31, 32 | +Y |

## Survey to verify on each device

The other laptop's 12 tags agree with the December 28 table to the nearest
millimeter. Keep the extra X precision on 26 and 32. Tag 20 is 1 mm higher
than 19. The last verified ten-tag devices need 25, 26, 17 and 28 together.
The two newest tags are **17 and 28**. Coordinates are tag centers in meters.
All tags are vertical with zero roll and pitch.

| ID | X | Y | Z | Faces | Yaw |
|---:|---:|---:|---:|:---:|---:|
| **17** | 7.500 | 4.158 | 0.305 | −X | 180° |
| 18 | 1.437 | 0.000 | 0.920 | +Y | 90° |
| 19 | 7.500 | 0.989 | 0.686 | −X | 180° |
| 20 | 7.500 | 0.633 | 0.687 | −X | 180° |
| 21 | 4.638 | 5.000 | 1.222 | −Y | −90° |
| 24 | 5.000 | 5.000 | 1.222 | −Y | −90° |
| 25 | 1.990 | 5.000 | 0.947 | −Y | −90° |
| 26 | 2.3456 | 5.000 | 0.947 | −Y | −90° |
| 27 | 1.789 | 0.000 | 0.920 | +Y | 90° |
| **28** | 7.500 | 3.746 | 0.305 | −X | 180° |
| 29 | 0.000 | 3.021 | 0.556 | +X | 0° |
| 30 | 0.000 | 3.453 | 0.556 | +X | 0° |
| 31 | 4.000 | 0.000 | 0.540 | +Y | 90° |
| 32 | 3.5682 | 0.000 | 0.540 | +Y | 90° |

## Import on the first Orange Pi

1. Connect the laptop to the robot network. If the two Pis still share a cloned
   hostname or address, connect one at a time so you can identify each device.
2. Open [the left Pi](http://photonvision-left.local:5800) in a browser.
   If the name does not resolve, use its known IP address on port 5800.
   Confirm the camera suffixes are **03 and 10**. The menu names here
   follow [PhotonVision v2026.3.4](https://docs.photonvision.org/en/v2026.3.4/docs/apriltag-pipelines/multitag.html).
3. Click **Settings** in the left sidebar. Scroll to **Device Control**.
4. Click **Import Settings**. In the dialog select **AprilTag Layout** as the
   import type. This procedure changes only the tag map.
5. Click the **paperclip**. Browse to the folder above. Click
   **practice-field.json**, then **Open**.
6. Click **Import Settings** in the dialog. Wait for the import to finish.
7. In **Settings**, scroll to **AprilTag Field Layout**. Check for all 14
   tag IDs in the table above. If IDs 1 and 2 are the only tags, the old board
   is loaded. If the competition field appears, reopen the import dialog and
   select this branch's survey file.
8. Record the Pi hostname, address, reported PhotonVision version and camera
   names. Record any model information it displays. Leave camera positions,
   lens settings and the static calibration workflow for the separate setup.

## Repeat on the second Pi

Open [the right Pi](http://photonvision-right.local:5800). Confirm suffixes
**02 and 01**. Repeat steps 3–8 with the **same file**. Each Pi shares one
map across its two cameras. Leave lens calibrations and camera settings unchanged.

| Device | Hostname / IP | Version | Camera names and models | 14 poses verified |
|---|---|---|---|---|
| Left | photonvision-left.local | | 03, 10 | |
| Right | photonvision-right.local | | 02, 01 | |

## Robot configuration on this branch

[Constants.java](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java)
contains the same survey in `VisionConstants.CUSTOM_FIELD_LAYOUT`. The test
`VisionFieldTest` compares all 14 translations and rotations and both map
dimensions with the import file. The robot needs no file read at startup.

After approval, open `VisionTestingAndCalibration` in WPILib VS Code.
Choose **Ctrl+Shift+P → WPILib: Deploy Robot Code** and wait for completion.
In disabled Test, inspect the NetworkTables string `/Team999/StaticCamera/Panel`.
Compare the 14 entries under `field.tags` with the table above. Their order
is X, Y, Z, roll, pitch, yaw. The panel uses radians for angles, so 180° is
π, 90° is π/2, and −90° is −π/2.
Confirm all four cameras are live. Record the deployed commit and both Pi
results. Once all three layouts agree, open the **14-tag working session**
linked in [CONTINUE.md](../CONTINUE.md) in the [static calibration widget](STATIC_CAMERA_CALIBRATION.md).
The calibration session JSON belongs on the laptop. Only `practice-field.json`
goes into PhotonVision. The four camera transforms remain provisional.

All four cameras start with equal XY and rotation factors. The gyro supplies
heading while enabled. Legacy vision-seeded autonomous tests still require a
fresh MultiTag pose and retain the earlier test geometry. They have not been
adapted for driving on this field.
