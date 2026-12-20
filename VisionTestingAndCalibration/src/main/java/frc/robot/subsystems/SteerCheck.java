package frc.robot.subsystems;

import com.ctre.phoenix6.StatusCode;
import com.ctre.phoenix6.controls.NeutralOut;
import com.ctre.phoenix6.controls.PositionVoltage;
import com.ctre.phoenix6.signals.MagnetHealthValue;
import com.ctre.phoenix6.swerve.SwerveRequest;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.XboxController;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Commands;
import org.littletonrobotics.junction.Logger;

/** Only called in Test with the normal command scheduler suspended. */
public final class SteerCheck {
  private final DriveSubsystem drive;
  private final XboxController controller;
  private final SteerGuard guard = new SteerGuard();
  private final NeutralOut neutral = new NeutralOut();
  private final PositionVoltage forward = new PositionVoltage(0);
  private volatile double watchdog;
  private SteerGuard.State published;
  private final SwerveRequest off = (params, modules) -> {
    for (var module : modules) module.apply(neutral, neutral);
    return StatusCode.OK;
  };
  // Phoenix runs this callback on its odometry thread. Direct position avoids the
  // equivalent 180-degree solution of an optimized zero-speed swerve state.
  private final SwerveRequest point = (params, modules) -> {
    boolean active = Timer.getFPGATimestamp() < watchdog && DriverStation.isTestEnabled();
    for (var module : modules) module.apply(neutral, active ? forward : neutral);
    return StatusCode.OK;
  };

  public SteerCheck(DriveSubsystem drive, XboxController controller, WheelZeroCheck capture) {
    this.drive = drive;
    this.controller = controller;
    SmartDashboard.putData("Wheel Zero - Arm Test (Disabled Only)",
        Commands.runOnce(() -> {
          guard.arm(Timer.getFPGATimestamp(), DriverStation.isDisabled() && DriverStation.isTest()
              && connected() && healthy() && capture.consumeReview());
          publish();
        }).ignoringDisable(true));
    publish();
  }

  private boolean connected() {
    return DriverStation.isDSAttached() && !DriverStation.isFMSAttached()
        && controller.isConnected() && DriverStation.getJoystickIsXbox(controller.getPort());
  }

  private static boolean clear(com.ctre.phoenix6.StatusSignal<Integer> faults) {
    return faults.getStatus().isOK() && faults.getTimestamp().getLatency() < 1
        && faults.getValue() == 0;
  }

  private boolean healthy() {
    if (!drive.isOdometryValid()) return false;
    for (var module : drive.getModules()) {
      var angle = module.getEncoder().getAbsolutePosition();
      var magnet = module.getEncoder().getMagnetHealth();
      var steer = module.getSteerMotor().getPosition();
      if (!angle.getStatus().isOK() || !(angle.getTimestamp().getLatency() < .1)
          || !magnet.getStatus().isOK() || !(magnet.getTimestamp().getLatency() < 1)
          || magnet.getValue() != MagnetHealthValue.Magnet_Green
          || !steer.getStatus().isOK() || !(steer.getTimestamp().getLatency() < .1)
          || !(Math.abs(WheelZero.wrap(angle.getValueAsDouble())) <= 15.0 / 360)
          || !(Math.abs(WheelZero.wrap(steer.getValueAsDouble() - angle.getValueAsDouble())) < .01)
          || !clear(module.getDriveMotor().getFaultField())
          || !clear(module.getSteerMotor().getFaultField())
          || !clear(module.getEncoder().getFaultField())
          || !module.getDriveMotor().isConnected()) return false;
    }
    return true;
  }

  public void disarmForCapture() {
    if (DriverStation.isDisabled()) cancel();
  }

  public void disabled() {
    guard.expire(Timer.getFPGATimestamp());
    publish();
    if (guard.state() == SteerGuard.State.ARMED && (!DriverStation.isTest() || !connected())) cancel();
  }

  public void tick() {
    boolean available = connected();
    if (guard.state() == SteerGuard.State.STEERING && Timer.getFPGATimestamp() >= watchdog
        && watchdog < guard.deadline()) available = false;
    boolean run = guard.update(Timer.getFPGATimestamp(), DriverStation.isTestEnabled(),
        available && healthy(), available && controller.getLeftBumperButton(),
        available && controller.getRightBumperButton());
    watchdog = run ? Math.min(guard.deadline(), Timer.getFPGATimestamp() + .06) : 0;
    drive.setControl(run ? point : off);
    publish();
  }

  public void cancel() {
    watchdog = 0;
    drive.setControl(off);
    guard.cancel();
    publish();
  }

  private void publish() {
    if (published == guard.state()) return;
    published = guard.state();
    SmartDashboard.putString("Wheel Zero Test", published.name());
    Logger.recordOutput("WheelZero/Test", published.name());
  }
}
