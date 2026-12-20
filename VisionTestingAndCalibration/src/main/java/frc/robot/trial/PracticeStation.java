package frc.robot.trial;

import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.kinematics.SwerveDriveKinematics;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.XboxController;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Commands;
import frc.robot.Constants.SwerveConstants;
import frc.robot.subsystems.DriveSubsystem;
import frc.robot.trial.DriverControls.Mode;
import frc.robot.trial.DriverControls.Sticks;
import org.littletonrobotics.junction.Logger;

/** Camera-independent Teleop. Selecting a mode never grants motion permission. */
public final class PracticeStation {
  // Separate source review for practice, straight calibration and vision trials.
  private static final boolean REAL_TRIAL_PROFILE = false;
  private static final boolean REAL_PRACTICE_APPROVED = false;
  private static final double REAL_CHECK_SPEED_MPS = 0;
  private static final boolean SIM = RobotBase.isSimulation();

  public static boolean selected() {
    if (!SIM) return !REAL_TRIAL_PROFILE;
    return !"1".equals(System.getenv("FRC999_TRIAL_SIM"))
        && !"1".equals(System.getenv("FRC999_LEGACY_SIM"))
        && !Boolean.getBoolean("frc999.trialSim");
  }

  private final DriveSubsystem drive;
  private final XboxController pad;
  private final TeleopOutput output;
  private final SendableChooser<Mode> modes = new SendableChooser<>();
  private final double checkSpeed = SIM ? TrialSettings.SIM_MOTION.speed() : REAL_CHECK_SPEED_MPS;
  private TrialGuard guard = new TrialGuard();
  private Mode armed = Mode.NONE;
  private boolean armRequested, running;
  private String lastStatus = "";
  private Mode lastMode;
  private double publishAt;
  private double initialYaw = Double.NaN;

  public PracticeStation(DriveSubsystem drive, XboxController pad) {
    this.drive = drive;
    this.pad = pad;
    output = new TeleopOutput(drive);
    modes.setDefaultOption("DRIVER PRACTICE", Mode.PRACTICE);
    modes.addOption("STRAIGHT CHECK", Mode.STRAIGHT_CHECK);
    SmartDashboard.putString("Robot Profile", SIM ? "DRIVE SIM" : "2026 MANUAL DRIVE");
    SmartDashboard.putData("Drive Mode", modes);
    SmartDashboard.putData("Drive - Arm (Disabled Only)", Commands.runOnce(
        () -> armRequested = DriverStation.isDisabled()).ignoringDisable(true));
    SmartDashboard.putData("Drive - Cancel", Commands.runOnce(this::cancel).ignoringDisable(true));
    Logger.recordOutput("Practice/CheckSpeedMps", checkSpeed);
    Logger.recordOutput("Practice/Controller", DriverControls.XBOX.toString());
    output.stop();
  }

  private boolean connected() {
    int port = pad.getPort();
    return DriverStation.isDSAttached() && !DriverStation.isFMSAttached() && pad.isConnected()
        && DriverStation.getJoystickIsXbox(port) && DriverStation.getStickButtonCount(port) >= 6
        && DriverStation.getStickAxisCount(port) >= 5;
  }

  private String fault(Mode selected, boolean connected, Sticks sticks, double now) {
    String permission = DriverControls.permission(selected, SIM || REAL_PRACTICE_APPROVED, checkSpeed);
    if (!permission.isEmpty()) return permission;
    if (!connected) return "DS_XBOX_OR_FMS";
    if (!sticks.valid()) return "BAD_AXIS";
    if (drive.getCurrentCommand() != null) return "DRIVE_BUSY";
    if (!drive.trialSensorsValid()) return "SENSOR_FAULT";
    if (running) return output.expired(now) ? "OUTPUT_WATCHDOG" : "";
    if (!DriverControls.XBOX.centered(sticks)) return "CENTER_STICKS";
    if (!(Math.abs(drive.getGyroYawRateRadiansPerSecond()) < Math.toRadians(1))) return "MOVING";
    for (var module : drive.getState().ModuleStates)
      if (!(Math.abs(module.speedMetersPerSecond) < .03)) return "MOVING";
    return "";
  }

  public void periodic() {
    double now = Timer.getFPGATimestamp();
    Mode mode = modes.getSelected();
    boolean available = connected();
    boolean left = available && pad.getLeftBumperButton();
    boolean right = available && pad.getRightBumperButton();
    Sticks sticks = available ? new Sticks(pad.getLeftY(), pad.getLeftX(), pad.getRightX())
                              : new Sticks(0, 0, 0);
    String problem = fault(mode, available, sticks, now);
    if (armRequested) {
      armRequested = false;
      if (guard.active()) guard.abort("INVALID_ARM");
      else {
        armed = mode;
        guard = new TrialGuard(mode == Mode.PRACTICE);
        guard.arm(now, DriverStation.isDisabled() && DriverStation.isTeleop(), !left && !right, problem);
      }
    }
    if (guard.active() && armed != mode) guard.abort("MODE_CHANGED");
    var requested = new ChassisSpeeds();
    if (guard.tick(now, DriverStation.isTeleop(), DriverStation.isEnabled(), left, right, problem)) {
      if (!running) {
        running = true;
        initialYaw = drive.getState().RawHeading.getRadians();
        output.begin();
      }
      requested = DriverControls.XBOX.request(armed, sticks, checkSpeed);
      var targets = drive.getKinematics().toSwerveModuleStates(requested);
      SwerveDriveKinematics.desaturateWheelSpeeds(targets, SwerveConstants.MAX_SPEED_METERS_PER_SECOND);
      output.send(targets, now, guard.deadline());
      if (output.expired(Timer.getFPGATimestamp())) guard.abort("OUTPUT_WATCHDOG");
    }
    if (running && !guard.active()) stop();
    double yaw = Double.isNaN(initialYaw) ? 0 : Math.toDegrees(edu.wpi.first.math.MathUtil.angleModulus(
        drive.getState().RawHeading.getRadians() - initialYaw));
    Logger.recordOutput("Practice/YawChangeDeg", yaw);
    Logger.recordOutput("Practice/Mode", String.valueOf(mode));
    Logger.recordOutput("Practice/RequestedRobot", requested);
    Logger.recordOutput("Practice/Sticks", new double[]{sticks.leftY(), sticks.leftX(), sticks.rightX()});
    Logger.recordOutput("Practice/Running", running);
    Logger.recordOutput("Drive/ManualDriveAllowed", running);
    String status = guard.phase() + " / " + guard.reason();
    Logger.recordOutput("Practice/Status", status);
    if (mode != lastMode || !status.equals(lastStatus) || now >= publishAt) {
      lastMode = mode;
      String label = mode == Mode.PRACTICE ? "DRIVER PRACTICE" :
          mode == Mode.STRAIGHT_CHECK ? "STRAIGHT CHECK" : "NO SELECTION";
      SmartDashboard.putString("Drive Selected", label + " / CUBIC / ROBOT RELATIVE");
      SmartDashboard.putString("Drive Permission",
          DriverControls.permission(mode, SIM || REAL_PRACTICE_APPROVED, checkSpeed).isEmpty()
              ? (SIM ? "SIMULATION ONLY" : "CONFIGURED") : "LOCKED");
      SmartDashboard.putString("Drive Status", status);
      SmartDashboard.putString("Drive Preflight", problem.isEmpty() ? "OK" : problem);
      SmartDashboard.putNumber("Drive Yaw Change Deg", yaw);
      lastStatus = status;
      publishAt = now + .2;
    }
  }

  private void stop() {
    running = false;
    output.stop();
  }

  public void cancel() {
    armRequested = false;
    if (guard.active()) guard.abort("CANCEL_OR_MODE_EXIT");
    if (running) stop();
  }
}
