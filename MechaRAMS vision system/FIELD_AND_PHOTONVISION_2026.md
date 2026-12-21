# Build the practice field and configure two Orange Pis

**December 21 manual profile.** See [REPOSITION and A capture](DRIVER_PRACTICE.md#reposition-and-stationary-camera-capture)
and the [eight-tag sketch](field-surveys/2026-12-21/field.png). Use the
[December 21 layout](field-surveys/2026-12-21/practice-field.json) for the
stationary survey. This profile records samples without fusion or mount writes.

[Start here](START_HERE_2026.md) · [Camera survey](CAMERA_SURVEY_2026.md) · [Record sheet](CALIBRATION_SHEET_2026.md)

The checked-in **8 × 4 m two-tag field is a demonstration**. No measurements of today's room or camera mounts have been supplied. A plausible pose on the wrong field can be very wrong. Do the survey first. Use the same metric coordinate system for the floor, all tag centers and every robot location.

## 1. Measure the room

1. Choose a clear rectangular test area including all tag centers and robot positions. Tape a floor origin **A** at one corner. Facing down the long axis, put the rest of the field to your left. Mark an arrow **+X** along that side from A toward the far end. Mark **+Y** perpendicular to the left. **+Z** is up. The origin stays fixed even if the robot turns around.
2. With a square, string or the approved lasers from [the safety procedure](START_HERE_2026.md), extend each baseline. Check a right angle by marking 3 units along X and 4 along Y. The diagonal must measure 5 of the same units. Scale down as needed. Check both full-field diagonals. Record the full X length and Y width in **meters**. Convert mm by dividing by 1000 and inches by multiplying by 0.0254.
3. Fix rigid, flat tags to stable surfaces. Confirm the real printed IDs using PhotonVision **Dashboard → Targets** once cameras are available. This workflow uses **AprilTag 36h11, 6.5 in**. Measure the outer edge of the black square, excluding white margin, in both directions. Expect 165.1 mm. A different family or print scale requires a matching detector configuration before proceeding. A JSON layout stores poses, not physical tag size.
4. Mark each black square's center using the midpoint of its width and height. Avoid obscuring the pattern. Hang a plumb bob through that center or use a vertical plane and square. Mark the point directly below the center on the floor. If the wall obstructs the drop, measure to a parallel line with a known offset and correct for its direction. Include bracket depth.
5. Measure **X** perpendicular from the X=0 baseline (the Y axis) to that drop. Measure **Y** perpendicular from Y=0 (the X axis). Measure **Z** from the floor datum to the center, never the bottom edge. For a horizontal laser plane, measure the plane height at A. Transfer it to a matte vertical rule beside each tag and add the signed rise to the center. Verify that uneven floor or an unlevel instrument does not change the datum.
6. Determine which direction the printed face looks **out into the room**. Imagine an arrow sticking out perpendicular to the printing. A tag on the far X wall looking toward A has yaw **180°**. A tag facing +X has yaw **0°**. Facing +Y gives **+90°**, facing −Y gives **−90°**. For an angled wall, square a straightedge to the face and drop two points along the outward normal. Calculate `atan2(change in Y, change in X)` in degrees.
7. A plumb, upright tag has roll and pitch 0°. If the normal points up, pitch is negative. For rotation about the normal, positive roll raises the tag's local +Y edge, the edge to your right as you face the printing. Check with a level. Prefer making the board vertical and upright to estimating a compound tilt. Never enter degrees from the robot's view as tag yaw.
8. Record every ID once. Measure center-to-center separation independently. Check it against `sqrt(ΔX² + ΔY² + ΔZ²)`. Have a second student verify the origin, signs, tag heights, level and rigidity. Repair warps first. Plan at least two simultaneously visible tags for each camera survey. Opposite cameras can be tested at different robot headings.

## 2. Make the file

The [field creator](tools/field-creator.html) previews all 11 trials. Open the exact
`practice-field.json` then `practice-areas.json` from the robot's deploy/apriltags folder.
The v2 plan holds the start X/Y, heading, step, turn, two margins and named boxes.
Only the field goes to both Pis. Older v1 maps must be completed and re-exported.
**Trial Plan** shows the loaded geometry. **Trial Areas** shows the count and revision.
**Trial Blocker** names the first blocked leg and area or boundary. Selecting a preview
does not arm or select a robot route. See [student pages 5-7 and 11-13](POST_CALIBRATION.md).

For calibration only, you can download the tag layout without entering any areas.
To add them later open the exact layout in the trial branch creator. In section 3 click
**+ Add restricted area**. Enter each name and measured Min X, Min Y, Max X and Max Y in
meters. Enter the seven reviewed measurements in section 4, inspect the map and
route table in section 5 and click **Download practice-areas.json** in section 6.
Re-export and review the pair if either file changes. Never import the areas into PhotonVision.

1. In File Explorer open the repository, **MechaRAMS vision system → tools → [field-creator.html](tools/field-creator.html)**. Double-click the local file or right-click **Open with → Microsoft Edge**. On GitHub download the raw file first. It works offline. It does not save edits on closing.
2. Enter **Length X** and **Width Y** in meters. Leave **Load example board** alone for a new survey. It replaces entries with the old example after confirmation.
3. For each row type **ID, X m, Y m, Z m, Roll °, Pitch °, Yaw °**. Tab advances to the next box. Use **+ Add tag** for each additional ID. **Remove** deletes that row. The tool expects at least two distinct 36h11 IDs. Resolve every validation message.
4. In the plan view, X goes right and Y goes up. Check the number and placement of the IDs. Green arrows point from the face into the room. If the drawing looks mirrored, check which baseline was used. No arrow appears for a vertical normal.
5. Click **Download practice-field.json**. In the browser press **Ctrl+J**, find the newest download and click its folder icon. Make a dated copy with your worksheet. Check for a browser-added `(1)` or hidden extension. Use the **same downloaded file** for all three destinations below.
6. In File Explorer open `VisionTestingAndCalibration\src\main\deploy\apriltags`. Keep a backup of the previous layout. Copy the new file here as exactly **practice-field.json**. Leave `mecharams-two-tag-layout.json` as the historical example. Check **View → Show → File name extensions** for doubled suffixes.
7. In WPILib VS Code open `VisionTestingAndCalibration`. Click **Explorer → src → main → deploy → apriltags → practice-field.json**. Confirm the lengths, IDs and translations. The creator converts rotations to WPILib W,X,Y,Z quaternions automatically. No Java tag edits. Build and deploy with [section 1](START_HERE_2026.md#1-prepare-the-robot). Restart disabled.
8. Check **Survey Field** on SmartDashboard. The dimensions and sorted IDs must match. Zero dimensions, missing IDs or a Driver Station field error mean stop. Matching IDs alone do not verify coordinates. Check the actual JSON and the two Pi tables. Changing this layout does **not** retarget the old autonomous routines.

## 3. Connect and identify the cameras

The project pins [PhotonVision v2026.3.4](https://github.com/PhotonVision/photonvision/tree/v2026.3.4/photon-client/src). Check **Settings** on each Pi for the installed version. Use matching PhotonVision and PhotonLib versions. If menus differ, record the displayed version and resolve the mismatch before following these exact labels. Start with imaged, bootable Pis and a working team network. No fixed IPs are assumed.

| Slot on dashboard | Camera nickname, exact case | Proposed Pi hostname | Fill in actual bracket and USB port |
|---|---|---|---|
| 0 | `front-left` | `pv999-a` | ______ |
| 1 | `front-right` | `pv999-a` | ______ |
| 2 | `back-left` | `pv999-b` | ______ |
| 3 | `back-right` | `pv999-b` | ______ |

These are software labels. A camera can face any direction. Label the camera housing, cable ends and Pi ports with its slot. Log the actual bracket and aim. Do not infer a transform from the name.

1. Start with **only Pi A** on the network to avoid duplicate hostnames. Connect the laptop to the same network. If already configured, use its known hostname or assigned IP. For a default installation try `http://photonvision.local:5800`. If unavailable, look up the device's DHCP lease by its MAC address and open `http://<assigned-IP>:5800`. Do not invent a static address.
2. Click **Settings → Networking**. Enter **999** in **Team Number/NetworkTables Server Address**. Set **Hostname** to an unused name such as `pv999-a`. Keep **Run NetworkTables Server (Debugging Only)** off. Retain the team's network addressing plan. Click **Save** and reconnect after the restart if prompted. Check `http://pv999-a.local:5800` or the assigned IP.
3. Click **Camera Matching**. Find the intended USB camera. If inactive or unmatched, click **Activate** on its row. Open **Dashboard**, pick it in **Camera** and briefly hold a matte card in front of that lens. Verify that only the expected picture darkens. If it is wrong, identify the actual device before renaming.
4. Click the pencil beside **Camera**, type `front-left`, and click the disk icon or press Enter. Select the second camera and repeat for `front-right`. Names are unique across both Pis.
5. Configure Pi B similarly with its own hostname, team 999, `back-left` and `back-right`. Bring both online. Bookmark both URLs. Confirm both report a NetworkTables connection when the robot is on. Resolve any duplicate hostname or camera-name warning. Reboot both and redo the card check for all four USB ports.

## 4. Install the layout twice

1. On Pi A open **Settings → Device Control**. Export and archive its current settings first. Click **Import Settings**.
2. In the dialog select **Apriltag Layout** (called AprilTag Layout in the docs). Click the paperclip, browse to the exact `practice-field.json` deployed above, select **Open**, then **Import Settings**. Do not import a complete device configuration from the other Pi.
3. Reconnect if needed. Scroll to **Settings → AprilTag Field Layout**. Compare every ID and pose with the worksheet. Pay special attention to a nonzero angle, the highest tag and any offset from a wall.
4. Switch to Pi B's URL. Repeat steps 1–3. The layout is a device setting shared by its cameras. Check both devices again after reboot. The roboRIO cannot distribute it for you. See [PhotonVision MultiTag and layout import](https://docs.photonvision.org/en/latest/docs/apriltag-pipelines/multitag.html).

## 5. Focus and calibrate each lens

Repeat the entire section separately for slots **0, 1, 2, 3**. Use a rigid ChArUco calibration target for lens calibration. The room's AprilTags serve a different purpose.

1. On the correct Pi open **Dashboard → Camera**. Confirm the nickname and card test. Select an existing AprilTag pipeline or use the menu beside **Pipeline → green +**. Enter **Pipeline Name**, choose **Tracking Type → AprilTag** and click **Create**. Check **Type**.
2. Click **Input → Resolution**. Choose and record the actual processing width, height and FPS for this camera. **Stream Resolution** only affects the viewer. Choose the intended image orientation before calibrating and record it. Avoid software rotations for the survey unless you have verified their effect on the coordinate frame.
3. Click **Cameras → Camera Settings → Camera**, choose the same camera and enable **Focus Mode**. Aim at stationary fine detail at representative distance. Adjust focus in small increments using the camera manufacturer's procedure. Seek the sharpest repeatable image under fixed lighting. Secure the lens without shifting focus, recheck and turn **Focus Mode** off. Click **Save Changes** if enabled. [Focus instructions](https://docs.photonvision.org/en/latest/docs/quick-start/camera-focusing.html).
4. On **Cameras → Camera Calibration → Configure New Calibration**, select the same **Resolution**. Select **Board Type → ChArUco**. Use the download control for the matching board. Print flat at actual size without scaling. Attach to a rigid backing. Confirm the printed pattern's dictionary, square count and measured dimensions. Never assume the printer preserved the scale.
5. Enter **Tag Family**, **Pattern Spacing (in)** (one square), **Marker Size (in)** (one black marker), **Board Width (squares)** and **Board Height (squares)**. Divide millimeters by 25.4 for these two inch fields. Use the board's own dictionary, separate from AprilTag 36h11. Leave **Old OpenCV Pattern** off for a current generated board.
6. Click **Start Calibration**. Move the board while the camera stays fixed. Wait for sharp detected corners before each **Take Snapshot**. Cover center, each edge and all four corners at several distances. Tilt left, right, up and down. Include close views and avoid repeated near-identical, blurred or glare-covered images. Aim for 50 or more useful views. **Draw Collected Corners** helps identify uncovered regions.
7. Click **Finish Calibration** once available. Wait for the success dialog, then **OK**. Reopen that camera's calibration list and check the exact video mode, coverage and reprojection results. Investigate outliers, sparse edges or failed calibration by collecting better views. Save each camera's results with its serial, port and mode. Never copy another lens's calibration. Refocusing invalidates this calibration. [PhotonVision calibration documentation](https://docs.photonvision.org/en/latest/docs/calibration/calibration.html).
8. Return to **Dashboard**. Confirm the right **Camera**, **Pipeline**, **Input → Resolution**. Under **AprilTag → Target family**, select **AprilTag 36h11 (6.5in)** for verified matching tags. Select **3D** in the stream controls. A disabled 3D selection usually means the processing mode lacks calibration.
9. In **Output**, turn on **Do Multi-Target Estimation**. For the initial comparison turn on **Always Do Single-Target Estimation** and record it. Later measure processor load before changing it. Under **Targets** verify **two or more known IDs used together** and a field-to-camera result. Two separate detection rows alone do not establish MultiTag. Turn off Driver Mode. Check exposure and focus if detections flicker.
10. Repeat for every camera. Confirm all four pipelines still run together after restart. Export settings for each Pi separately. Close unnecessary live streams and proceed to [the physical camera survey](CAMERA_SURVEY_2026.md).
