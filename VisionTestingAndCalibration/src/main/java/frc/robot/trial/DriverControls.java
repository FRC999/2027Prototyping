package frc.robot.trial;

import edu.wpi.first.math.kinematics.ChassisSpeeds;
import frc.robot.Constants.SwerveConstants;

/** Robot-relative Xbox axes. Deadbands are in raw stick units, before cubing. */
record DriverControls(double forwardDeadband, double strafeDeadband, double turnDeadband) {
  enum Mode {
    NONE, STRAIGHT_CHECK, PRACTICE, REPOSITION,
    FLOOR_LOW(.25, "FLOOR 1 - 0.25 m/s"),
    FLOOR_MID(.50, "FLOOR 2 - 0.50 m/s"),
    FLOOR_HIGH(.75, "FLOOR 3 - 0.75 m/s"),
    FLOOR_FAST(2.0, "FLOOR 4 - 2.00 m/s"),
    FLOOR_SPRINT(4.0, "FLOOR 5 - 4.00 m/s");

    final double speed;
    final String label;

    Mode() { this(0, ""); }
    Mode(double speed, String label) { this.speed = speed; this.label = label; }
    boolean floor() { return speed > 0; }
  }

  // Worlds ControllerDevice used separate Y, X and omega deadbands.
  static final double REPOSITION_MPS = 2.0;
  static final double REPOSITION_RAD_S = Math.toRadians(45);
  static final double REPOSITION_WHEEL_MPS = REPOSITION_MPS;
  static final DriverControls XBOX = new DriverControls(.05, .03, .03);
  // Observed Xbox center drift up to four raw counts on the lateral axis.
  static final DriverControls REPOSITION_PAD = new DriverControls(.05, .05, .05);

  record Sticks(double leftY, double leftX, double rightX) {
    boolean valid() {
      return Math.abs(leftY) <= 1 && Math.abs(leftX) <= 1 && Math.abs(rightX) <= 1;
    }
  }

  DriverControls {
    for (double d : new double[]{forwardDeadband, strafeDeadband, turnDeadband}) {
      if (!(d >= 0 && d < 1)) throw new IllegalArgumentException("Invalid stick deadband");
    }
  }

  boolean centered(Sticks s) {
    return Math.abs(s.leftY) <= forwardDeadband && Math.abs(s.leftX) <= strafeDeadband
        && Math.abs(s.rightX) <= turnDeadband;
  }

  // Preserve the team's cubic shape outside the deadband, with an exact zero inside it.
  static double cube(double raw, double d) {
    double a = Math.abs(raw);
    if (!(a > d && a <= 1)) return 0;
    double offset = d * d * d;
    return Math.copySign((a * a * a - offset) / (1 - offset), raw);
  }

  static String permission(Mode selected, boolean practiceApproved, double straightSpeed) {
    if (selected == null || selected == Mode.NONE) return "SELECT_MODE";
    if (selected == Mode.PRACTICE && !practiceApproved) return "MODE_LOCKED";
    if (selected == Mode.STRAIGHT_CHECK && !(straightSpeed > 0 && straightSpeed <= 1))
      return "CHECK_SPEED_UNSET";
    return "";
  }

  ChassisSpeeds request(Mode mode, Sticks sticks, double straightSpeed) {
    if (mode == null || mode.floor() || !sticks.valid() || !permission(mode, true, straightSpeed).isEmpty())
      return new ChassisSpeeds();
    double x = -cube(sticks.leftY, forwardDeadband);
    if (mode == Mode.STRAIGHT_CHECK) return new ChassisSpeeds(x * straightSpeed, 0, 0);
    double y = -cube(sticks.leftX, strafeDeadband);
    double turn = -cube(sticks.rightX, turnDeadband);
    double maxSpeed = mode == Mode.REPOSITION ? REPOSITION_MPS : SwerveConstants.MAX_SPEED_METERS_PER_SECOND;
    double maxTurn = mode == Mode.REPOSITION ? REPOSITION_RAD_S : SwerveConstants.MAX_ANGULAR_RATE_RADIANS_PER_SECOND;
    double scale = maxSpeed / Math.max(1, Math.hypot(x, y));
    return new ChassisSpeeds(x * scale, y * scale, turn * maxTurn);
  }
}
