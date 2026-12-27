package frc.robot.commands;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import frc.robot.Constants.AutoConstants;
import frc.robot.Constants.VisionConstants;

/** Decode one complete dashboard request. The robot owns the limits and the field frame. */
public record TeleopGoal(Pose2d pose, int percent) {
  public TeleopGoal {
    if (!Double.isFinite(pose.getX()) || !Double.isFinite(pose.getY())
        || !Double.isFinite(pose.getRotation().getRadians())
        || pose.getX() < 0 || pose.getX() > VisionConstants.FIELD_LENGTH_METERS
        || pose.getY() < 0 || pose.getY() > VisionConstants.FIELD_WIDTH_METERS) {
      throw new IllegalArgumentException("Check field coordinates and yaw");
    }
    if (percent < 0 || percent > 100) {
      throw new IllegalArgumentException("Speed must be 0 to 100%");
    }
  }

  public static TeleopGoal parse(String payload) {
    String[] values = payload.split(",", -1);
    if (values.length != 4) throw new IllegalArgumentException("Enter X, Y, yaw and speed");
    double x = Double.parseDouble(values[0]);
    double y = Double.parseDouble(values[1]);
    double yaw = Double.parseDouble(values[2]);
    int speed = Integer.parseInt(values[3]);
    return new TeleopGoal(new Pose2d(x, y, Rotation2d.fromDegrees(yaw)), speed);
  }

  public double speedMetersPerSecond() {
    return AutoConstants.TELEOP_GOAL_MAX_SPEED_METERS_PER_SECOND * percent / 100.0;
  }

  public double omegaRadiansPerSecond() {
    return AutoConstants.TELEOP_GOAL_MAX_OMEGA_RADIANS_PER_SECOND * percent / 100.0;
  }
}
