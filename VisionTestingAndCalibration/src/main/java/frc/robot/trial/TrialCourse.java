package frc.robot.trial;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Translation2d;
import java.util.List;

/** Fixed field coordinates. Every leg ends at rest. Obstacles are closed field-axis rectangles. */
public record TrialCourse(
    Pose2d start, double stepMeters, double turnDegrees,
    double speed, double acceleration, double yawRateDeg, double yawAccelDeg,
    double clearance, double corridor, double startTolerance, double headingToleranceDeg,
    List<Box> keepOut) {

  public enum Route {
    NONE, FORWARD, REVERSE, LEFT, RIGHT, CCW, CW, OUT_BACK, SQUARE_LEFT, SQUARE_RIGHT,
    DIAGONAL_TURN, FOLLOW_FORWARD
  }

  public record Box(double xMin, double yMin, double xMax, double yMax, String name) {
    boolean valid() {
      return name != null && !name.isBlank() && Double.isFinite(xMin + xMax + yMin + yMax)
          && xMin < xMax && yMin < yMax;
    }

    // Intersect the segment's parameter interval with the two inflated coordinate slabs.
    boolean intersects(Pose2d a, Pose2d b, double margin) {
      double lo = 0, hi = 1;
      for (int axis = 0; axis < 2; axis++) {
        double min = (axis == 0 ? xMin : yMin) - margin;
        double max = (axis == 0 ? xMax : yMax) + margin;
        double from = axis == 0 ? a.getX() : a.getY();
        double delta = (axis == 0 ? b.getX() : b.getY()) - from;
        if (delta == 0) {
          if (from < min || from > max) return false;
        } else {
          double first = (min - from) / delta, last = (max - from) / delta;
          lo = Math.max(lo, Math.min(first, last));
          hi = Math.min(hi, Math.max(first, last));
        }
      }
      return lo <= hi;
    }
  }

  /** Settings describe motion only. No trajectory qualifies until the paired area file loads. */
  public TrialCourse(Pose2d start, double stepMeters, double turnDegrees,
                     double speed, double acceleration, double yawRateDeg, double yawAccelDeg,
                     double clearance, double corridor, double startTolerance, double headingToleranceDeg) {
    this(start, stepMeters, turnDegrees, speed, acceleration, yawRateDeg, yawAccelDeg, clearance,
        corridor, startTolerance, headingToleranceDeg, List.of());
  }

  TrialCourse withAreas(List<Box> areas) {
    return new TrialCourse(start, stepMeters, turnDegrees, speed, acceleration, yawRateDeg, yawAccelDeg,
        clearance, corridor, startTolerance, headingToleranceDeg, List.copyOf(areas));
  }

  public boolean valid() {
    return start != null && finite(start) && keepOut != null && !keepOut.isEmpty()
        && keepOut.stream().allMatch(box -> box != null && box.valid())
        && LocalizationHealth.positive(stepMeters, turnDegrees, speed, acceleration, yawRateDeg,
            yawAccelDeg, clearance, corridor, startTolerance, headingToleranceDeg)
        && startTolerance <= corridor && stepMeters > 2 * startTolerance
        && turnDegrees > 2 * headingToleranceDeg && turnDegrees < 180
        && speed <= 1 && acceleration <= 1 && yawRateDeg <= 90 && yawAccelDeg <= 180;
  }

  static boolean finite(Pose2d pose) {
    return Double.isFinite(pose.getX() + pose.getY() + pose.getRotation().getRadians());
  }

  private Pose2d point(int x, int y, int yaw) {
    return new Pose2d(start.getTranslation().plus(new Translation2d(x * stepMeters, y * stepMeters)
        .rotateBy(start.getRotation())), start.getRotation().plus(Rotation2d.fromDegrees(yaw * turnDegrees)));
  }

  public List<Pose2d> targets(Route route) {
    return switch (route) {
      case NONE -> List.of();
      case FORWARD, FOLLOW_FORWARD -> List.of(point(1, 0, 0));
      case REVERSE -> List.of(point(-1, 0, 0));
      case LEFT -> List.of(point(0, 1, 0));
      case RIGHT -> List.of(point(0, -1, 0));
      case CCW -> List.of(point(0, 0, 1));
      case CW -> List.of(point(0, 0, -1));
      case OUT_BACK -> List.of(point(1, 0, 0), start);
      case SQUARE_LEFT, SQUARE_RIGHT -> {
        int y = route == Route.SQUARE_LEFT ? 1 : -1;
        yield List.of(point(1, 0, 0), point(1, y, 0), point(0, y, 0), start);
      }
      case DIAGONAL_TURN -> List.of(point(1, 1, 1));
    };
  }

  public boolean atStart(Pose2d pose) {
    return pose.getTranslation().getDistance(start.getTranslation()) <= startTolerance
        && Math.abs(pose.getRotation().minus(start.getRotation()).getDegrees()) <= headingToleranceDeg;
  }

  public boolean clear(Pose2d a, Pose2d b, double length, double width, double extra) {
    return obstacle(a, b, length, width, extra).isEmpty();
  }

  private String obstacle(Pose2d a, Pose2d b, double length, double width, double extra) {
    double r = clearance + extra;
    for (Pose2d p : List.of(a, b)) {
      if (!(p.getX() > r && p.getY() > r && p.getX() < length - r && p.getY() < width - r))
        return "Field boundary";
    }
    for (Box box : keepOut) if (box.intersects(a, b, r)) return box.name();
    return "";
  }

  public boolean approved(Route route, double length, double width) {
    return blocker(route, length, width).isEmpty();
  }

  public String blocker(Route route, double length, double width) {
    if (!valid() || route == Route.NONE || !LocalizationHealth.positive(length, width))
      return "Invalid course";
    Pose2d a = start;
    int leg = 0;
    for (Pose2d b : targets(route)) {
      leg++;
      String name = obstacle(a, b, length, width, corridor);
      if (!name.isEmpty()) return "Leg " + leg + " / " + name;
      a = b;
    }
    return "";
  }

  public boolean inCorridor(Pose2d a, Pose2d b, Pose2d pose) {
    Translation2d d = b.getTranslation().minus(a.getTranslation());
    Translation2d p = pose.getTranslation().minus(a.getTranslation());
    double n = d.getNorm();
    double u = n == 0 ? 0 : (p.getX() * d.getX() + p.getY() * d.getY()) / (n * n);
    return p.minus(d.times(Math.max(0, Math.min(1, u)))).getNorm() <= corridor;
  }
}
