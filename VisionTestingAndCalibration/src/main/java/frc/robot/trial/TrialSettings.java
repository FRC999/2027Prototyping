package frc.robot.trial;

/** Source review required. The desktop fixture is never a fallback for missing measurements. */
public final class TrialSettings {
  private TrialSettings() {}

  // Follow POST_CALIBRATION.md. Configure limits first for stationary review.
  public static final LocalizationHealth.Limits REAL_LIMITS = null;
  // Field files cannot set or override these limits. Both margins must match the preview.
  public record Motion(double speed, double acceleration, double yawRateDeg, double yawAccelDeg,
                       double clearance, double corridor, double startTolerance, double headingToleranceDeg) {}
  public static final Motion REAL_MOTION = null;
  public static final String REVIEWED_AREAS_SHA256 = "";

  // Synthetic example for the repository's 8 x 4 m demo layout ONLY.
  static final LocalizationHealth.Limits SIM_LIMITS =
      new LocalizationHealth.Limits(.35, .2, .35, 15, .5);
  static final Motion SIM_MOTION = new Motion(.45, .7, 35, 90, .65, .25, .12, 5);
}
