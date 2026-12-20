package frc.robot.trial;

import com.ctre.phoenix6.StatusCode;
import com.ctre.phoenix6.controls.NeutralOut;
import com.ctre.phoenix6.swerve.SwerveModule;
import com.ctre.phoenix6.swerve.SwerveRequest;
import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.kinematics.SwerveModuleState;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import frc.robot.subsystems.DriveSubsystem;
import org.littletonrobotics.junction.Logger;

/** Phoenix checks the lease even if the command loop stalls. Never refresh an expired lease. */
final class TrialOutput {
  private final DriveSubsystem drive;
  private final TrialCourse course;
  private final NeutralOut off = new NeutralOut();
  private volatile double expires;
  private volatile boolean tripped;
  private ChassisSpeeds previous = new ChassisSpeeds();
  private double lastTime;
  private SwerveModuleState[] hold;

  private final SwerveRequest neutral = (params, modules) -> {
    for (var module : modules) module.apply(off, off);
    return StatusCode.OK;
  };

  TrialOutput(DriveSubsystem drive, TrialCourse course) {
    this.drive = drive;
    this.course = course;
  }

  void begin(double now) {
    previous = new ChassisSpeeds();
    lastTime = now - .02;
    hold = null;
    tripped = false;
    expires = 0;
  }

  boolean expired(double now) { return tripped || (expires > 0 && now >= expires); }

  void stop() {
    expires = 0;
    drive.setControl(neutral);
    Logger.recordOutput("Trial/AppliedRobot", new ChassisSpeeds());
  }

  void send(ChassisSpeeds desired, boolean holding, double tick, double deadline) {
    double dt = MathUtil.clamp(tick - lastTime, 0, .04);
    lastTime = tick;
    if (!Double.isFinite(desired.vxMetersPerSecond + desired.vyMetersPerSecond
        + desired.omegaRadiansPerSecond)) {
      tripped = true;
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
    var requests = new SwerveModule.ModuleRequest[targets.length];
    for (int i = 0; i < targets.length; i++) {
      requests[i] = new SwerveModule.ModuleRequest().withState(targets[i])
          .withDriveRequest(SwerveModule.DriveRequestType.Velocity)
          .withSteerRequest(SwerveModule.SteerRequestType.Position);
    }
    double until = Math.min(deadline, tick + .08);
    double now = Timer.getFPGATimestamp();
    if (expired(now) || now >= until) {
      tripped = true;
      stop();
      return;
    }
    expires = until;
    drive.setControl((params, modules) -> {
      if (tripped || Timer.getFPGATimestamp() >= until || !DriverStation.isTeleopEnabled()
          || !DriverStation.isDSAttached() || DriverStation.isFMSAttached()) {
        tripped = true;
        return neutral.apply(params, modules);
      }
      for (int i = 0; i < modules.length; i++) modules[i].apply(requests[i]);
      return StatusCode.OK;
    });
    Logger.recordOutput("Trial/AppliedRobot", next);
  }
}
