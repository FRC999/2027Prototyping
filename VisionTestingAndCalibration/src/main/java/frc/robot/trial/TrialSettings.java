package frc.robot.trial;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import java.util.List;

/** Source review required. The desktop fixture is never a fallback for missing measurements. */
public final class TrialSettings {
  private TrialSettings() {}

  // Follow POST_CALIBRATION.md. Configure limits first for stationary review.
  public static final LocalizationHealth.Limits REAL_LIMITS = null;
  public static final TrialCourse REAL_COURSE = null;
  public static final String REVIEWED_FIELD_SHA256 = "";

  // Synthetic example for the repository's 8 x 4 m demo layout ONLY.
  static final LocalizationHealth.Limits SIM_LIMITS =
      new LocalizationHealth.Limits(.35, .2, .35, 15, .5);
  static final TrialCourse SIM_COURSE = new TrialCourse(
      new Pose2d(2.5, 2, Rotation2d.kZero), .6, 15,
      .45, .7, 35, 90, .65, .25, .12, 5,
      List.of(new TrialCourse.Box(5.9, .5, 6.1, 3.5)));
}
