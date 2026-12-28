package frc.robot.subsystems;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Translation2d;
import org.junit.jupiter.api.Test;

class FrameCornersTest {
  private static void check(Translation2d point, double x, double y) {
    assertEquals(x, point.getX(), 1e-9);
    assertEquals(y, point.getY(), 1e-9);
  }

  @Test
  void minusNinetyMatchesMeasuredFrontRightAndOtherCorners() {
    var corners = FrameCorners.fromCenter(
        new Pose2d(3.94825, 1.69825, Rotation2d.fromDegrees(-90)));
    check(corners.frontRight(), 3.599, 1.349);
    check(corners.frontLeft(), 4.2975, 1.349);
    check(corners.rearLeft(), 4.2975, 2.0475);
    check(corners.rearRight(), 3.599, 2.0475);
  }

  @Test
  void cornerNamesRotateWithTheRobot() {
    var zero = FrameCorners.fromCenter(new Pose2d(4, 2, Rotation2d.kZero));
    check(zero.frontLeft(), 4.34925, 2.34925);
    check(zero.rearRight(), 3.65075, 1.65075);
    var reverse = FrameCorners.fromCenter(new Pose2d(4, 2, Rotation2d.fromDegrees(180)));
    check(reverse.frontLeft(), 3.65075, 1.65075);
    check(reverse.rearRight(), 4.34925, 2.34925);
    var diagonal = FrameCorners.fromCenter(new Pose2d(4, 2, Rotation2d.fromDegrees(45)));
    check(diagonal.frontLeft(), 4, 2 + 0.6985 / Math.sqrt(2));
    check(diagonal.frontRight(), 4 + 0.6985 / Math.sqrt(2), 2);
  }
}
