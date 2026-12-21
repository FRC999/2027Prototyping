package frc.robot.subsystems;

import com.ctre.phoenix6.StatusCode;
import com.ctre.phoenix6.Utils;
import com.ctre.phoenix6.controls.VoltageOut;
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
  private boolean publishedDrive;
  private static final double CHECK_VOLTS = .65;
  private final VoltageOut roll = new VoltageOut(CHECK_VOLTS);
  private final double[] speeds = new double[4];
  private final double[] angles = new double[4];
  private volatile boolean tripped;
  private final SwerveRequest off = (params, modules) -> {
    for (var module : modules) module.apply(neutral, neutral);
    return StatusCode.OK;
  };
  // Phoenix runs this callback on its odometry thread. Direct position avoids the
  // equivalent 180-degree solution of an optimized zero-speed swerve state.
  // Freeze the output choice in the request. Never read a mutable mode from the CAN thread.
  private SwerveRequest request(boolean motorCheck) {
    return (params, modules) -> {
      if (tripped || !(Timer.getFPGATimestamp() < watchdog) || !DriverStation.isTestEnabled()
          || !DriverStation.isDSAttached() || DriverStation.isFMSAttached()) {
        tripped = true;
        return off.apply(params, modules);
      }
      for (var module : modules) module.apply(motorCheck ? roll : neutral, forward);
      return StatusCode.OK;
    };
  }
  private final SwerveRequest point = request(false);
  private final SwerveRequest spin = request(true);

  public SteerCheck(DriveSubsystem drive, XboxController controller, WheelZeroCheck capture) {
    this.drive = drive;
    this.controller = controller;
    SmartDashboard.putData("Wheel Zero - Arm Test (Disabled Only)",
        Commands.runOnce(() -> arm(capture, false)).ignoringDisable(true));
    SmartDashboard.putData("Drive Motor Check - Arm (Disabled Only)",
        Commands.runOnce(() -> arm(capture, true)).ignoringDisable(true));
    publish();
  }

  private void arm(WheelZeroCheck capture, boolean motorCheck) {
    // A second arm cannot change a live authorization. Both checks share one review.
    cancel();
    boolean reviewed = capture.consumeReview();
    boolean allowed = reviewed && DriverStation.isDisabled() && DriverStation.isTest()
        && connected() && healthy() && (!motorCheck || (bumpersReleased() && inspect(false)));
    tripped = false;
    guard.arm(Timer.getFPGATimestamp(), allowed, motorCheck);
    publish();
  }

  private boolean bumpersReleased() {
    return !controller.getLeftBumperButton() && !controller.getRightBumperButton();
  }

  private boolean inspect(boolean running) {
    var state = drive.getState();
    double age = Utils.getCurrentTimeSeconds() - state.Timestamp;
    boolean ok = age >= 0 && age < .1 && state.ModuleStates.length == 4;
    if (state.ModuleStates.length != 4) return false;
    for (int i = 0; i < 4; ++i) {
      var module = drive.getModule(i);
      var velocity = module.getDriveMotor().getVelocity();
      speeds[i] = state.ModuleStates[i].speedMetersPerSecond;
      angles[i] = 360 * WheelZero.wrap(module.getEncoder().getAbsolutePosition().getValueAsDouble());
      ok &= velocity.getStatus().isOK() && velocity.getTimestamp().getLatency() < .1
          && Double.isFinite(velocity.getValueAsDouble())
          && SteerGuard.wheelOK(angles[i], speeds[i], running)
          && Math.abs(state.ModuleStates[i].angle.getDegrees()) <= 3;
    }
    // FL, FR, BL, BR. Drive.periodic is suspended in enabled Test.
    Logger.recordOutput("DriveMotorCheck/SpeedMps", speeds);
    Logger.recordOutput("DriveMotorCheck/AngleDeg", angles);
    Logger.recordOutput("DriveMotorCheck/WheelsOK", ok);
    return ok;
  }

  private boolean connected() {
    return DriverStation.isDSAttached() && !DriverStation.isFMSAttached()
        && DriverStation.getStickButtonCount(controller.getPort()) >= 6
        && controller.isConnected() && DriverStation.getJoystickIsXbox(controller.getPort());
  }

  static boolean clear(com.ctre.phoenix6.StatusSignal<Integer> faults) {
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
    if (guard.state() == SteerGuard.State.ARMED && (!DriverStation.isTest() || !connected()
        || (guard.driveSelected() && (!bumpersReleased() || !inspect(false))))) cancel();
  }

  public void tick() {
    double tick = Timer.getFPGATimestamp();
    boolean motor = guard.driveSelected();
    boolean available = connected() && healthy();
    if (motor) available &= inspect(guard.moving());
    double now = Timer.getFPGATimestamp();
    if (guard.moving() && now >= watchdog && watchdog < guard.deadline()) available = false;
    boolean run = guard.update(now, DriverStation.isTestEnabled(),
        available && !tripped && now - tick < .06, available && controller.getLeftBumperButton(),
        available && controller.getRightBumperButton());
    watchdog = run ? Math.min(guard.deadline(), tick + .06) : 0;
    drive.setControl(run ? (motor ? spin : point) : off);
    Logger.recordOutput("DriveMotorCheck/RequestedVolts", run && motor ? CHECK_VOLTS : 0);
    publish();
  }

  public void cancel() {
    watchdog = 0;
    drive.setControl(off);
    guard.cancel();
    Logger.recordOutput("DriveMotorCheck/RequestedVolts", 0.0);
    publish();
  }

  private void publish() {
    if (published == guard.state() && publishedDrive == guard.driveSelected()) return;
    published = guard.state();
    publishedDrive = guard.driveSelected();
    String steer = publishedDrive ? "OFF" : published.name();
    String motor = publishedDrive ? published.name() : "OFF";
    SmartDashboard.putString("Wheel Zero Test", steer);
    SmartDashboard.putString("Drive Motor Check", motor);
    Logger.recordOutput("WheelZero/Test", steer);
    Logger.recordOutput("DriveMotorCheck/Status", motor);
  }
}
