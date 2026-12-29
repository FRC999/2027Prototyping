# Load the 2026 practice field on both Orange Pis

The branch has twelve tags. The last verified deployment has ten. Use this procedure after the team approves the next update. The December 28 additions
are in the robot project. Deploying robot code does not configure
PhotonVision. Import the field once per Orange Pi. Each Pi shares its field
layout across its cameras.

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
| X = 7.5 m | 19, 20 | −X |
| Y = 5 m | 21, 24, 25, 26 | −Y |
| X = 0 m | 29, 30 | +X |
| Y = 0 m | 18, 27, 31, 32 | +Y |

The December 28 survey adds 18, 27, 25 and 26 to the eight existing tags. Check
these center coordinates in meters to distinguish the updated survey from the
first upload. Counting the tags alone cannot distinguish the two versions.

| ID | X | Y | Z |
|---|---:|---:|---:|
| 18 | 1.437 | 0.000 | 0.920 |
| 19 | 7.500 | 0.989 | 0.686 |
| 20 | 7.500 | 0.633 | 0.687 |
| 25 | 1.990 | 5.000 | 0.947 |
| 26 | 2.3456 | 5.000 | 0.947 |
| 27 | 1.789 | 0.000 | 0.920 |
| 29 | 0.000 | 3.021 | 0.556 |

## Import on the first Orange Pi

1. Connect the laptop to the robot network. If the two Pis still share a cloned
   hostname or address, connect one at a time so you can identify each device.
2. In a browser enter `http://<Pi-address>:5800`, replacing `<Pi-address>` with
   that Pi's actual IP address. Confirm which Pi you opened. The menu names here
   follow [PhotonVision v2026.3.4](https://docs.photonvision.org/en/v2026.3.4/docs/apriltag-pipelines/multitag.html).
3. Click **Settings** in the left sidebar. Scroll to **Device Control**.
4. Click **Import Settings**. In the dialog select **AprilTag Layout** as the
   import type. This procedure changes only the tag map.
5. Click the **paperclip**. Browse to the folder above. Click
   **practice-field.json**, then **Open**.
6. Click **Import Settings** in the dialog. Wait for the import to finish.
7. In **Settings**, scroll to **AprilTag Field Layout**. Check for the twelve
   tag IDs in the table above. If IDs 1 and 2 are the only tags, the old board
   is loaded. If the competition field appears, reopen the import dialog and
   select this branch's survey file.
8. Record the Pi hostname, address, reported PhotonVision version and camera
   names. Record any model information it displays. Leave camera positions,
   lens settings and the static calibration workflow for the separate setup.

## Repeat on the second Pi

Open the second Pi's own address and repeat steps 2–8 with the **same file**.
The second Pi was cloned. Give the devices distinct network identities before
operating them together. See [PhotonVision networking](https://docs.photonvision.org/en/v2026.3.4/docs/quick-start/networking.html).
All four camera names must be unique across the two devices.

| Device | Hostname / IP | Version | Camera names and models | Twelve tags displayed |
|---|---|---|---|---|
| Pi A | | | | |
| Pi B | | | | |

## Robot configuration on this branch

[Constants.java](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java)
contains the same survey in `VisionConstants.CUSTOM_FIELD_LAYOUT`. The test
`VisionFieldTest` compares all twelve translations and rotations and both map
dimensions with the import file. The robot needs no file read at startup.

`VisionConstants.CAMERAS` reserves slots 0–3 without assuming an arrangement.
The names are placeholders. Once a camera's name and pose are known, its
entry becomes `measuredCamera(name, xM, yM, zM, rollDeg, pitchDeg, yawDeg)`.
The reference is the chassis center projected onto the floor, with +X forward,
+Y left and +Z up. Empty slots make no contribution to normal localization.
The [static camera calibration widget](STATIC_CAMERA_CALIBRATION.md) reads
raw images' detected corner data separately in disabled Test before any pose
is configured.

All four cameras start with equal XY and rotation factors. The gyro supplies
heading while enabled. Legacy vision-seeded autonomous tests still require a
fresh MultiTag pose and retain the earlier test geometry. They have not been
adapted for driving on this field.
