package frc.robot.subsystems;

/** Disabled survey math. Phoenix absolute position already includes the active magnet offset. */
public final class WheelZero {
  public static final int SAMPLES = 20;
  private double first;
  private double sum;
  private int count;

  public static double wrap(double rotations) {
    return rotations - Math.floor(rotations + 0.5);
  }

  public void add(double rotations) {
    if (!Double.isFinite(rotations)) throw new IllegalArgumentException("Invalid angle");
    if (ready()) return;
    if (count == 0) first = rotations;
    double delta = wrap(rotations - first);
    if (Math.abs(delta * 360) > 0.5) throw new IllegalArgumentException("Module moved");
    sum += first + delta;
    count++;
  }

  public boolean ready() { return count == SAMPLES; }

  public double errorDegrees() {
    if (!ready()) throw new IllegalStateException("Incomplete capture");
    return 360 * wrap(sum / count);
  }

  public double suggestion(double appliedOffset) {
    // A large correction could hide an inverted wheel or wrong device mapping.
    if (!Double.isFinite(appliedOffset) || Math.abs(errorDegrees()) > 15) return Double.NaN;
    return wrap(appliedOffset - errorDegrees() / 360);
  }
}
