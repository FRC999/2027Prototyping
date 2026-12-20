package frc.robot.trial;

import edu.wpi.first.math.geometry.Pose2d;
import java.util.Arrays;

/** Samples describe observations submitted to the estimator, never independent truth. */
public final class LocalizationHealth {
  public record Limits(double ageSeconds, double gapMeters, double residualMeters,
                       double yawDegrees, double shadowMeters) {
    public boolean valid() {
      return positive(ageSeconds, gapMeters, residualMeters, yawDegrees, shadowMeters)
          && yawDegrees < 180;
    }
  }

  static boolean positive(double... values) {
    for (double value : values) if (!Double.isFinite(value) || value <= 0) return false;
    return true;
  }

  public enum State { UNCONFIGURED, STOP, DEGRADED, RECOVERING, HEALTHY }
  public record Report(State state, String reason, double multiAge, double travel, int streak) {}

  // Use signed field differences, including wrapped yaw. Single-tag yaw is diagnostic only.
  public record Fix(double time, int count, double dx, double dy, double yaw) {
    static Fix compare(double time, int count, Pose2d seen, Pose2d prediction) {
      if (prediction == null) return new Fix(time, count, Double.NaN, Double.NaN, Double.NaN);
      return new Fix(time, count, seen.getX() - prediction.getX(), seen.getY() - prediction.getY(),
          seen.getRotation().minus(prediction.getRotation()).getDegrees());
    }
    boolean consistent(Limits limits) {
      return Math.hypot(dx, dy) <= limits.residualMeters()
          && (count == 1 || Math.abs(yaw) <= limits.yawDegrees());
    }
  }

  private final Fix[] fixes;
  private final Limits limits;
  private int streak;
  private double latestMulti, checkedMulti, travel, lastTick;

  public LocalizationHealth(int cameras, Limits limits) {
    fixes = new Fix[cameras];
    this.limits = limits;
    clear();
  }

  public void clear() {
    Arrays.fill(fixes, null);
    latestMulti = checkedMulti = Double.NEGATIVE_INFINITY;
    travel = streak = 0;
    lastTick = Double.NaN;
  }

  public Fix fix(int slot) { return fixes[slot]; }

  public void accepted(int slot, double time, int count, Pose2d seen, Pose2d prediction) {
    fixes[slot] = Fix.compare(time, count, seen, prediction);
    if (count >= 2 && time > latestMulti) latestMulti = time;
  }

  private Report fail(State state, String reason, double age) {
    // A retained frame may not count again towards recovery.
    checkedMulti = latestMulti;
    streak = 0;
    return new Report(state, reason, age, travel, 0);
  }

  public Report evaluate(double now, boolean sensors, boolean connected, double speed,
                         double shadowError, double shadowYaw) {
    double age = now - latestMulti;
    double dt = now - lastTick;
    lastTick = now;
    if (latestMulti > checkedMulti) travel = 0;
    else if (dt > 0 && Double.isFinite(speed)) travel += Math.abs(speed) * dt;
    if (!sensors || !Double.isFinite(now + speed + shadowError + shadowYaw)
        || dt < 0 || age < 0) return fail(State.STOP, "SENSOR_OR_CLOCK", age);
    if (limits == null || !limits.valid()) return fail(State.UNCONFIGURED, "SET_LIMITS", age);
    if (!connected) return fail(State.DEGRADED, "CAMERA_OFFLINE", age);
    if (shadowError > limits.shadowMeters() || Math.abs(shadowYaw) > limits.yawDegrees())
      return fail(State.STOP, "ODOMETRY_DISAGREEMENT", age);
    if (age > limits.ageSeconds() || travel > limits.gapMeters())
      return fail(State.DEGRADED, "MULTITAG_GAP", age);
    for (int i = 0; i < fixes.length; i++) {
      Fix f = fixes[i];
      if (f != null && now - f.time <= limits.ageSeconds()
          && (f.time > now || !f.consistent(limits)))
        return fail(State.STOP, "RESIDUAL_OR_HISTORY_" + i, age);
    }
    if (latestMulti > checkedMulti) {
      checkedMulti = latestMulti;
      streak = Math.min(3, streak + 1);
    }
    return streak < 3 ? new Report(State.RECOVERING, "NEED_3_FRESH_UPDATES", age, travel, streak)
        : new Report(State.HEALTHY, "OK", age, travel, streak);
  }
}
