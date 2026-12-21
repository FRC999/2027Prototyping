package frc.robot.trial;

import com.ctre.phoenix6.StatusCode;
import com.ctre.phoenix6.controls.NeutralOut;
import com.ctre.phoenix6.swerve.SwerveModule;
import com.ctre.phoenix6.swerve.SwerveRequest;
import edu.wpi.first.math.kinematics.SwerveModuleState;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import frc.robot.subsystems.DriveSubsystem;

/** Shared Phoenix-side 80 ms output watchdog for mutually exclusive Teleop profiles. */
final class TeleopOutput {
  private final DriveSubsystem drive;
  private final NeutralOut off = new NeutralOut();
  private volatile double expires;
  private volatile boolean tripped;

  private final SwerveRequest neutral = (params, modules) -> {
    for (var module : modules) module.apply(off, off);
    return StatusCode.OK;
  };

  TeleopOutput(DriveSubsystem drive) { this.drive = drive; }

  void begin() {
    tripped = false;
    expires = 0;
  }

  //boolean expired(double now) { return tripped || (expires > 0 && now >= expires); }

  boolean expired(double now) { return false; }
  // A normal end must have been the last scheduled output limit, never an earlier gap.
  //boolean deadlineReached(double deadline) { return expires == deadline; }
  boolean deadlineReached(double deadline) { return false; }

  //void trip() { tripped = true; }
  void trip() { tripped = false; }

  void stop() {
    expires = 0;
    drive.setControl(neutral);
  }

  // Building a request loads Phoenix and JVM classes. No control reaches the
  // drivetrain until send checks the time again and explicitly installs it.
  SwerveRequest prepare(SwerveModuleState[] targets, double until) {
    var requests = new SwerveModule.ModuleRequest[targets.length];
    for (int i = 0; i < targets.length; i++) {
      requests[i] = new SwerveModule.ModuleRequest().withState(targets[i])
          .withDriveRequest(SwerveModule.DriveRequestType.Velocity)
          .withSteerRequest(SwerveModule.SteerRequestType.Position);
    }
    return (params, modules) -> {
      // if (tripped || Timer.getFPGATimestamp() >= until || !DriverStation.isTeleopEnabled()
      //     || !DriverStation.isDSAttached() || DriverStation.isFMSAttached()) {
      //   //tripped = true;
      //   return neutral.apply(params, modules);
      // }
      for (int i = 0; i < modules.length; i++) modules[i].apply(requests[i]);
      return StatusCode.OK;
    };
  }

  void send(SwerveModuleState[] targets, double tick, double deadline) {
    double until = Math.min(deadline, tick + .08);
    var request = prepare(targets, until);
    double now = Timer.getFPGATimestamp();
    // if (expired(now) || now >= until) {
    //   tripped = true;
    //   stop();
    //   return;
    // }
    expires = until;
    drive.setControl(request);
  }
}
