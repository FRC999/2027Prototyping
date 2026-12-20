# Team 999 | 2026 Worlds chassis measurements

On December 20, 2026 the team remeasured the bare frame and the distances
between vertical steering axes on the Worlds robot. These are team measurements.
The team reported no swerve module changes since Worlds.

| Measurement | Endpoints | Result |
|---|---|---|
| Front track | FL to FR | 567 mm |
| Rear track | BL to BR | 567 mm |
| Left wheelbase | FL to BL | 565 mm |
| Right wheelbase | FR to BR | 565 mm |
| Bare frame | Outside edges without bumpers | 27.5 × 27.5 in (698.5 × 698.5 mm) |

## Drivetrain coordinates

Model the four pivots as a rectangle centered on the drivetrain origin. X points
forward and Y points left. Halving each measured span gives the coordinates below.
The team did not measure the diagonals or report measurement uncertainty. The
center is a modeling assumption pending an independent survey.

| Module | X (m) | Y (m) |
|---|---:|---:|
| Front left | +0.2825 | +0.2835 |
| Front right | +0.2825 | −0.2835 |
| Back left | −0.2825 | +0.2835 |
| Back right | −0.2825 | −0.2835 |

These values replace the 525.018 mm square in the prototype at `9a837c8`.
[CTRE constants](../VisionTestingAndCalibration/src/main/java/frc/robot/Constants.java)
and [PathPlanner settings](../VisionTestingAndCalibration/src/main/deploy/pathplanner/settings.json)
must agree. [ChassisGeometryTest](../VisionTestingAndCalibration/src/test/java/frc/robot/ChassisGeometryTest.java)
checks both spans and all eight signed coordinates.

The bare frame dimensions exclude bumpers and overhangs. They cannot establish
the swept radius, clearance or stopping reserve. Leave PathPlanner's overall
robot dimensions unchanged until the complete envelope is measured.

## Outstanding checks

- Verify the origin and forward axis independently before camera and field surveys.
- Verify mechanical forward and capture the four CANcoder readings. Wheel spacing
  alone gives no steering offset or effective rolling radius.
- Preserve the current firmware inventory and device configs before any upgrades.
  No firmware, steering, camera, field or motion approval follows from this record.
