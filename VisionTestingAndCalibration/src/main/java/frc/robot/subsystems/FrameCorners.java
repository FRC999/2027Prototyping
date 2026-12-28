package frc.robot.subsystems;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Translation2d;
import frc.robot.Constants.SwerveConstants;

/** Field positions of the four outer bare-frame corners, named from the robot's perspective. */
public record FrameCorners(Translation2d frontLeft, Translation2d frontRight,
    Translation2d rearLeft, Translation2d rearRight) {

  public static FrameCorners fromCenter(Pose2d center) {
    double halfLength = SwerveConstants.FRAME_LENGTH_METERS / 2.0;
    double halfWidth = SwerveConstants.FRAME_WIDTH_METERS / 2.0;
    return new FrameCorners(
        fieldPoint(center, halfLength, halfWidth),
        fieldPoint(center, halfLength, -halfWidth),
        fieldPoint(center, -halfLength, halfWidth),
        fieldPoint(center, -halfLength, -halfWidth));
  }

  private static Translation2d fieldPoint(Pose2d center, double forward, double left) {
    return center.getTranslation().plus(
        new Translation2d(forward, left).rotateBy(center.getRotation()));
  }
}
