package frc.robot.commands;

import static frc.robot.Constants.TurnSweepConstants.*;

import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.trajectory.TrapezoidProfile;
import edu.wpi.first.math.trajectory.TrapezoidProfile.State;
import frc.robot.Constants.AutoConstants;
import java.util.ArrayList;
import java.util.List;

/** Independent variable is yaw rate. Use the same translation and center every sweep in time. */
public final class TurnSweepPlan {
  private TurnSweepPlan() {}

  public record Leg(String name, Pose2d target, double signedDps, int signedTurns) {}
  public static final Pose2d START = pose(START_X, START_Y, START_YAW_DEG);

  private static Pose2d pose(double x, double y, double deg) {
    return new Pose2d(x, y, Rotation2d.fromDegrees(deg));
  }

  public static List<Leg> legs() {
    var near = pose(NEAR_X, LANE_Y, 0);
    var aligned = pose(NEAR_X, LANE_Y, -HALF_ANGLE_DEG);
    var far = pose(FAR_X, LANE_Y, HALF_ANGLE_DEG);
    var plan = new ArrayList<Leg>();
    plan.add(new Leg("Approach", near, 0, 0));
    plan.add(new Leg("Baseline out", pose(FAR_X, LANE_Y, 0), 0, 0));
    plan.add(new Leg("Baseline back", near, 0, 0));
    plan.add(new Leg("Align", aligned, 0, 0));
    for (var pass : PASSES) {
      int rate = pass.degreesPerSecond();
      plan.add(new Leg(rate + " deg/s out", far, rate, pass.extraTurns()));
      plan.add(new Leg(rate + " deg/s back", aligned, -rate, -pass.extraTurns()));
    }
    plan.add(new Leg("Finish", near, 0, 0));
    return List.copyOf(plan);
  }

  public static boolean atStart(Pose2d pose) {
    return pose.getTranslation().getDistance(START.getTranslation()) <= START_RADIUS_M
        && Math.abs(pose.getRotation().minus(START.getRotation()).getDegrees())
            <= START_ANGLE_TOLERANCE_DEG;
  }

  public static boolean insideLane(Pose2d from, Pose2d to, Pose2d current) {
    Translation2d d = to.getTranslation().minus(from.getTranslation());
    Translation2d r = current.getTranslation().minus(from.getTranslation());
    double len = d.getNorm();
    double u = len == 0 ? 0 : MathUtil.clamp(
        (r.getX() * d.getX() + r.getY() * d.getY()) / (len * len), 0, 1);
    return r.minus(d.times(u)).getNorm() <= CORRIDOR_M
        && Double.isFinite(current.getRotation().getRadians());
  }

  /** Continuous yaw reference. Pose2d alone cannot distinguish 60, 420 and 780 degrees. */
  public static final class Motion {
    private final TrapezoidProfile turn;
    private final State initial;
    private final State goal;
    public final double delay, duration, driveTime;

    public Motion(Pose2d start, Leg leg) {
      double rate = Math.toRadians(Math.abs(leg.signedDps()));
      if (!(rate > 0 && rate <= AutoConstants.TELEOP_GOAL_MAX_OMEGA_RADIANS_PER_SECOND)) {
        throw new IllegalArgumentException("Invalid turn sweep rate");
      }
      var linear = new TrapezoidProfile(new TrapezoidProfile.Constraints(
          SPEED_MPS, AutoConstants.PRECISION_MAX_ACCEL_METERS_PER_SECOND_SQUARED));
      linear.calculate(0, new State(), new State(
          leg.target().getTranslation().getDistance(start.getTranslation()), 0));
      driveTime = linear.totalTime();
      turn = new TrapezoidProfile(new TrapezoidProfile.Constraints(
          rate, AutoConstants.PRECISION_MAX_ANGULAR_ACCEL_RAD_PER_SECOND_SQUARED));
      initial = new State(start.getRotation().getRadians(), 0);
      double delta = leg.target().getRotation().minus(start.getRotation()).getRadians()
          + leg.signedTurns() * 2 * Math.PI;
      goal = new State(initial.position + delta, 0);
      turn.calculate(0, initial, goal);
      duration = turn.totalTime();
      delay = Math.max(0, (driveTime - duration) / 2);
    }

    public State sample(double time) {
      return turn.calculate(Math.max(0, time - delay), initial, goal);
    }

    public boolean finished(double time) {
      return time >= delay + duration;
    }
  }
}
