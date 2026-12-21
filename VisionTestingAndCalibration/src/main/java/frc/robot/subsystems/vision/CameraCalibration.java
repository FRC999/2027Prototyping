package frc.robot.subsystems.vision;

import edu.wpi.first.math.geometry.Pose3d;
import edu.wpi.first.math.geometry.Rotation3d;
import edu.wpi.first.math.geometry.Transform3d;
import java.util.Optional;

/** Survey geometry in WPILib axes. A level robot has its origin on the floor. */
public final class CameraCalibration {
  private CameraCalibration() {}

  public static Optional<Transform3d> measured(
      double x, double y, double z, double roll, double pitch, double yaw) {
    if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || z <= 0
        || !(Math.abs(roll) <= 180 && Math.abs(pitch) < 90 && Math.abs(yaw) <= 180)) {
      throw new IllegalArgumentException("Check camera meters and signed degrees");
    }
    return Optional.of(new Transform3d(x, y, z,
        new Rotation3d(Math.toRadians(roll), Math.toRadians(pitch), Math.toRadians(yaw))));
  }

  public static Pose3d surveyedRobot(double x, double y, double headingDegrees) {
    if (!(x >= 0 && x <= frc.robot.Constants.VisionConstants.FIELD_LENGTH_METERS
        && y >= 0 && y <= frc.robot.Constants.VisionConstants.FIELD_WIDTH_METERS
        && Math.abs(headingDegrees) <= 180)) {
      throw new IllegalArgumentException("Enter surveyed board-frame X, Y and heading");
    }
    return new Pose3d(x, y, 0, new Rotation3d(0, 0, Math.toRadians(headingDegrees)));
  }

  public enum Corner { FL, FR, BL, BR }

  /** 2026 bare frame, assuming the pivot center coincides with the frame center. */
  public static Pose3d fromFrameCorner(Corner corner, double x, double y, double headingDegrees) {
    if (corner == null || !Double.isFinite(x + y) || !(Math.abs(headingDegrees) <= 180))
      throw new IllegalArgumentException("Check bare frame corner and heading");
    double half = .6985 / 2;
    double forward = corner == Corner.FL || corner == Corner.FR ? half : -half;
    double left = corner == Corner.FL || corner == Corner.BL ? half : -half;
    double yaw = Math.toRadians(headingDegrees);
    return new Pose3d(x - forward * Math.cos(yaw) + left * Math.sin(yaw),
        y - forward * Math.sin(yaw) - left * Math.cos(yaw), 0, new Rotation3d(0, 0, yaw));
  }

  public static Transform3d mount(Pose3d surveyedRobot, Pose3d rawFieldCamera) {
    return new Transform3d(surveyedRobot, rawFieldCamera);
  }

  public static boolean usable(double timestamp, double start, double last, double now) {
    return timestamp >= start + .5 && timestamp > last && timestamp <= now && now - timestamp <= .25;
  }
}
