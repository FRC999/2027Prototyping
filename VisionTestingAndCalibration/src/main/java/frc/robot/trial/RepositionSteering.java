package frc.robot.trial;

import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.kinematics.SwerveModuleState;

/** Low-speed Teleop only. Bound steering error and wait for alignment before translation. */
public final class RepositionSteering {
  private double since = Double.NaN;

  /** Normal joystick control reports stator limiting without canceling Teleop. */
  public static boolean manualMotorClear(int bits) {
    return bits == 0 || bits == 512;
  }

  /** Only a confirmed, isolated steering stator-limit indication may be transient. */
  public boolean clear(int bits, boolean confirmed, double now) {
    if (bits == 0) {
      since = Double.NaN;
      return true;
    }
    if (bits != 512 || !confirmed || !Double.isFinite(now)) return false;
    if (Double.isNaN(since)) since = now;
    return now >= since && now - since < .25;
  }

  private final double[] previous = new double[4];
  private double lastTime = Double.NaN;

  void resetSpeed() {
    java.util.Arrays.fill(previous, 0);
    lastTime = Double.NaN;
  }

  // Ramp upward only. Neutral, cancel and all safety stops bypass this ramp.
  void ramp(SwerveModuleState[] targets, double now) {
    double dt = Double.isNaN(lastTime) ? .02 : Math.max(0, Math.min(.04, now - lastTime));
    lastTime = now;
    for (int i = 0; i < targets.length; i++) {
      double speed = targets[i].speedMetersPerSecond;
      double start = speed * previous[i] > 0 ? Math.abs(previous[i]) : 0;
      previous[i] = Math.copySign(Math.min(Math.abs(speed), start + 2 * dt), speed);
      targets[i].speedMetersPerSecond = previous[i];
    }
  }

  static boolean shape(SwerveModuleState[] targets, SwerveModuleState[] actual) {
    boolean moving = false;
    boolean aligned = true;
    for (int i = 0; i < targets.length; i++) {
      var target = targets[i];
      var current = actual[i].angle;
      if (Math.abs(target.speedMetersPerSecond) < .001) {
        target.angle = current;
        target.speedMetersPerSecond = 0;
        continue;
      }
      moving = true;
      target.optimize(current);
      double error = target.angle.minus(current).getDegrees();
      if (Math.abs(error) > 20) aligned = false;
      target.angle = current.plus(Rotation2d.fromDegrees(Math.max(-6, Math.min(6, error))));
    }
    if (!aligned) for (var target : targets) target.speedMetersPerSecond = 0;
    return moving;
  }
}
