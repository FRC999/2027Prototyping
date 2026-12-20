package frc.robot.trial;

import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.kinematics.SwerveModuleState;
import edu.wpi.first.wpilibj.Timer;
import frc.robot.subsystems.DriveSubsystem;
import org.littletonrobotics.junction.Logger;

/** Phoenix checks the lease even if the command loop stalls. Never refresh an expired lease. */
final class TrialOutput {
  private final DriveSubsystem drive;
  private final TrialCourse course;
  private final TeleopOutput output;
  private ChassisSpeeds previous = new ChassisSpeeds();
  private double lastTime;
  private SwerveModuleState[] hold;

  TrialOutput(DriveSubsystem drive, TrialCourse course) {
    this.drive = drive;
    this.course = course;
    output = new TeleopOutput(drive);
  }

  void begin(double now) {
    previous = new ChassisSpeeds();
    lastTime = now - .02;
    hold = null;
    output.begin();
  }

  boolean expired(double now) { return output.expired(now); }

  void stop() {
    output.stop();
    Logger.recordOutput("Trial/AppliedRobot", new ChassisSpeeds());
  }

  void send(ChassisSpeeds desired, boolean holding, double tick, double deadline) {
    double dt = MathUtil.clamp(tick - lastTime, 0, .04);
    lastTime = tick;
    if (!Double.isFinite(desired.vxMetersPerSecond + desired.vyMetersPerSecond
        + desired.omegaRadiansPerSecond)) {
      output.trip();
      stop();
      return;
    }
    ChassisSpeeds next = new ChassisSpeeds();
    SwerveModuleState[] targets;
    if (holding) {
      if (hold == null) {
        hold = drive.getStateCopy().ModuleStates;
        for (var m : hold) m.speedMetersPerSecond = 0;
      }
      targets = hold;
    } else {
      hold = null;
      double dx = desired.vxMetersPerSecond - previous.vxMetersPerSecond;
      double dy = desired.vyMetersPerSecond - previous.vyMetersPerSecond;
      double scale = Math.min(1, course.acceleration() * dt / Math.max(1e-9, Math.hypot(dx, dy)));
      double x = previous.vxMetersPerSecond + dx * scale;
      double y = previous.vyMetersPerSecond + dy * scale;
      double cap = Math.min(1, course.speed() / Math.max(1e-9, Math.hypot(x, y)));
      double omega = previous.omegaRadiansPerSecond;
      double delta = Math.toRadians(course.yawAccelDeg()) * dt;
      double max = Math.toRadians(course.yawRateDeg());
      next = new ChassisSpeeds(x * cap, y * cap, MathUtil.clamp(
          MathUtil.clamp(desired.omegaRadiansPerSecond, omega - delta, omega + delta), -max, max));
      targets = drive.getKinematics().toSwerveModuleStates(next);
    }
    previous = next;
    output.send(targets, tick, deadline);
    Logger.recordOutput("Trial/AppliedRobot", output.expired(Timer.getFPGATimestamp())
        ? new ChassisSpeeds() : next);
  }
}
