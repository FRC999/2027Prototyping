package frc.robot.trial;

import com.ctre.phoenix6.Utils;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.kinematics.SwerveDriveOdometry;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import frc.robot.subsystems.DriveSubsystem;
import frc.robot.subsystems.vision.Vision;
import org.littletonrobotics.junction.Logger;

/** Read-only observer. No pose resets, vision reweighting or drivetrain requests. */
final class HealthMonitor {
  private final DriveSubsystem drive;
  private final Vision vision;
  private final LocalizationHealth health;
  private final double[] lastStream = new double[4];
  private final double maxStreamAge;
  private SwerveDriveOdometry wheels;
  private Pose2d shadow, latestMulti;
  private double lastMultiTime, lastReset, lastPublish;
  private LocalizationHealth.Report report;
  private static final String ROOT = "LocalizationHealth/";

  HealthMonitor(DriveSubsystem drive, Vision vision, LocalizationHealth.Limits limits) {
    this.drive = drive;
    this.vision = vision;
    health = new LocalizationHealth(4, limits);
    maxStreamAge = limits == null ? 0 : limits.ageSeconds();
    clear();
    vision.setCaptureListener(this::capture);
  }

  void clear() {
    wheels = null;
    latestMulti = null;
    lastMultiTime = Double.NEGATIVE_INFINITY;
    health.clear();
    java.util.Arrays.fill(lastStream, Double.NEGATIVE_INFINITY);
    report = null;
    lastReset = drive.getLastResetTimeSeconds();
  }

  private void capture(int i, double timestamp, int count, Pose2d seen) {
    // Called just before the estimator submission, on the scheduler thread.
    if (lastReset != drive.getLastResetTimeSeconds()) clear();
    var prediction = drive.samplePoseAt(Utils.fpgaToCurrentTime(timestamp));
    health.accepted(i, timestamp, count, seen, prediction.orElse(null));
    if (count >= 2 && timestamp > lastMultiTime) {
      latestMulti = seen;
      lastMultiTime = timestamp;
    }
  }

  Pose2d shadow() { return shadow; }
  Pose2d multi() { return latestMulti; }
  LocalizationHealth.Report report() { return report; }

  void update() {
    if (lastReset != drive.getLastResetTimeSeconds()) clear();
    var s = drive.getStateCopy();
    double now = Timer.getFPGATimestamp();
    boolean sensors = drive.trialSensorsValid() && TrialCourse.finite(s.Pose);
    if (sensors && wheels == null)
      wheels = new SwerveDriveOdometry(drive.getKinematics(), s.RawHeading, s.ModulePositions, s.Pose);
    if (sensors) shadow = wheels.update(s.RawHeading, s.ModulePositions);
    if (shadow == null) shadow = Pose2d.kZero;
    boolean connected = true;
    for (int i = 0; i < 4; i++) {
      boolean online = vision.connected(i) && vision.mount(i).isPresent();
      if (online && vision.framesThisLoop(i) > 0) lastStream[i] = now;
      double streamAge = now - lastStream[i];
      connected &= online && streamAge >= 0 && streamAge <= maxStreamAge;
      var f = health.fix(i);
      String prefix = ROOT + "Camera" + i + "/";
      Logger.recordOutput(prefix + "OnlineAndMounted", online);
      Logger.recordOutput(prefix + "StreamAgeSeconds", Double.isFinite(streamAge) ? streamAge : -1);
      Logger.recordOutput(prefix + "AgeSeconds", f == null ? -1 : now - f.time());
      Logger.recordOutput(prefix + "CaptureSeconds", f == null ? -1 : f.time());
      Logger.recordOutput(prefix + "TagCount", f == null ? 0 : f.count());
      Logger.recordOutput(prefix + "ResidualX", f == null ? Double.NaN : f.dx());
      Logger.recordOutput(prefix + "ResidualY", f == null ? Double.NaN : f.dy());
      Logger.recordOutput(prefix + "ResidualYawDeg", f == null ? Double.NaN : f.yaw());
    }
    double separation = s.Pose.getTranslation().getDistance(shadow.getTranslation());
    double yaw = s.Pose.getRotation().minus(shadow.getRotation()).getDegrees();
    report = health.evaluate(now, sensors, connected,
        Math.hypot(s.Speeds.vxMetersPerSecond, s.Speeds.vyMetersPerSecond), separation, yaw);
    double age = Double.isFinite(report.multiAge()) ? report.multiAge() : -1;
    Logger.recordOutput(ROOT + "WheelGyroPose", shadow);
    Logger.recordOutput(ROOT + "SeparationMeters", separation);
    Logger.recordOutput(ROOT + "SeparationDeg", yaw);
    Logger.recordOutput(ROOT + "MultiAgeSeconds", age);
    Logger.recordOutput(ROOT + "TravelSinceMultiArrivalM", report.travel());
    Logger.recordOutput(ROOT + "RecoveryCount", report.streak());
    Logger.recordOutput(ROOT + "State", report.state().name());
    Logger.recordOutput(ROOT + "Reason", report.reason());
    if (now - lastPublish >= .2) {
      lastPublish = now;
      SmartDashboard.putString("Localization Health", report.state() + " / " + report.reason());
      SmartDashboard.putNumber("Multi Age s", age);
      SmartDashboard.putNumber("Wheel Difference m", separation);
    }
  }
}
