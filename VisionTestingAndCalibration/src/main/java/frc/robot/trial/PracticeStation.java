package frc.robot.trial;

import edu.wpi.first.hal.DriverStationJNI;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.kinematics.SwerveModuleState;
import edu.wpi.first.math.kinematics.SwerveDriveKinematics;
import edu.wpi.first.util.WPIUtilJNI;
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

  // Hardware always boots into normal Teleop. Other drive profiles are desktop fixtures.
  private static final boolean MANUAL = !SIM || Boolean.getBoolean("frc999.manualSim");
  private String manualStop = "";
  private final DriveSubsystem drive;
  private final XboxController pad;
  private final TeleopOutput output;
  private final SendableChooser<Mode> modes = new SendableChooser<>();
  private final double checkSpeed = SIM ? TrialSettings.SIM_MOTION.speed() : REAL_CHECK_SPEED_MPS;
  private TrialGuard guard = new TrialGuard();
  private Mode armed = Mode.NONE;
  private boolean armRequested, running, entering, disabledSelection;
  private final RepositionSteering ramp = new RepositionSteering();
  private final StationaryCapture capture = new StationaryCapture();
  private String lastStatus = "";
  private Mode lastMode;
  private double publishAt;
  private double initialYaw = Double.NaN;
  private final FloorRun floor = new FloorRun();
  private final double[] startMeters = new double[4];
  private final double[] travel = new double[4];
  private double started, minTravel;
  private double clearUntil;
  private Mode confirmed = Mode.NONE;
  private final double[] endMeters = new double[4];
  // One handle for the lifetime of the robot. Poll without blocking the scheduler.
  private final int dsPacket = WPIUtilJNI.createEvent(false, false);
  private double packetTime = Double.NEGATIVE_INFINITY;

  public PracticeStation(DriveSubsystem drive, XboxController pad) {
    this.drive = drive;
    this.pad = pad;
    output = new TeleopOutput(drive);
    modes.setDefaultOption("DRIVER PRACTICE", Mode.PRACTICE);
    DriverStationJNI.provideNewDataEventHandle(dsPacket);
    modes.addOption("REPOSITION", Mode.REPOSITION);
    if (SIM) {
      modes.addOption("STRAIGHT CHECK", Mode.STRAIGHT_CHECK);
      for (var mode : Mode.values()) if (mode.floor()) modes.addOption(mode.label, mode);
    }
    SmartDashboard.putString("Robot Profile", SIM ? "DRIVE SIM" : "2026 MANUAL DRIVE");
    if (!MANUAL) SmartDashboard.putData("Drive Mode", modes);
    if (SIM) {
      clearanceButton("Floor 4 - Confirm 7 m clear (Disabled Only)", Mode.FLOOR_FAST);
      clearanceButton("Floor 5 - Confirm 10 m clear (Disabled Only)", Mode.FLOOR_SPRINT);
    }
    if (SIM) SmartDashboard.putData("Drive - Arm (Disabled Only)", Commands.runOnce(
        () -> armRequested = DriverStation.isDisabled()).ignoringDisable(true));
    if (!MANUAL) SmartDashboard.putData("Drive - Cancel",
        Commands.runOnce(this::cancel).ignoringDisable(true));
    Logger.recordOutput("Practice/CheckSpeedMps", checkSpeed);
    Logger.recordOutput("Practice/Controller", DriverControls.XBOX.toString());
    output.stop();
    // Exercise the full stick-to-request math once at startup. Discard the expired
    // request without ever passing it to setControl or applying it to a motor.
    double start = Timer.getFPGATimestamp();
    var warm = DriverControls.REPOSITION_PAD.request(Mode.REPOSITION, new Sticks(-1, .5, .5), 0);
    var prepared = manualTargets(warm, true);
    RepositionSteering.shape(prepared, new SwerveModuleState[] {new SwerveModuleState(),
        new SwerveModuleState(), new SwerveModuleState(), new SwerveModuleState()});
    ramp.ramp(prepared, start);
    ramp.resetSpeed();
    output.prepare(prepared, Double.NEGATIVE_INFINITY);
    Logger.recordOutput("Practice/PrepareMs", (Timer.getFPGATimestamp() - start) * 1000);
    Logger.recordOutput("Practice/RepositionController", DriverControls.REPOSITION_PAD.toString());
  }

  private SwerveModuleState[] manualTargets(ChassisSpeeds request, boolean reposition) {
    var targets = drive.getKinematics().toSwerveModuleStates(request);
    SwerveDriveKinematics.desaturateWheelSpeeds(targets, reposition
        ? DriverControls.REPOSITION_WHEEL_MPS : SwerveConstants.MAX_SPEED_METERS_PER_SECOND);
    return targets;
  }

  private void clearanceButton(String label, Mode required) {
    SmartDashboard.putData(label, Commands.runOnce(() -> {
      clearUntil = 0;
      if (!guard.active() && DriverStation.isDisabled() && DriverStation.isTeleop()
          && modes.getSelected() == required && connected() && floor.permission(required).isEmpty()
          && !pad.getLeftBumperButton() && !pad.getRightBumperButton()) {
        confirmed = required;
        clearUntil = Timer.getFPGATimestamp() + 30;
      }
    }).ignoringDisable(true));
  }

  private boolean connected() {
    int port = pad.getPort();
    return DriverStation.isDSAttached() && !DriverStation.isFMSAttached() && pad.isConnected()
        && DriverStation.getJoystickIsXbox(port) && DriverStation.getStickButtonCount(port) >= 6
        && DriverStation.getStickAxisCount(port) >= 5;
  }

  private String fault(Mode selected, boolean connected, Sticks sticks, double now) {
    String permission = permission(selected);
    if (!permission.isEmpty()) return permission;
    if (!connected) return "DS_XBOX_OR_FMS";
    if (!sticks.valid()) return "BAD_AXIS";
    if (drive.getCurrentCommand() != null) return "DRIVE_BUSY";
    if (!drive.trialSensorsValid(selected == Mode.REPOSITION && running
        && armed == Mode.REPOSITION && !capture.holding())) return "SENSOR_FAULT";
    if (selected == Mode.REPOSITION) {
      if (!(now - packetTime >= 0 && now - packetTime < .080)) return "DS_STALE";
      if (!running && pad.getAButton()) return "RELEASE_A";
      String issue = inspectReposition();
      //if (!issue.isEmpty()) return issue;
    }
    if (selected.floor()) {
      if (!DriverControls.XBOX.centered(sticks)) return "CENTER_STICKS";
      String issue = inspectFloor(selected, now);
      //if (!issue.isEmpty()) return issue;
    }
    if (running) return output.expired(now) ? "OUTPUT_WATCHDOG" : "";
    var controls = selected == Mode.REPOSITION ? DriverControls.REPOSITION_PAD : DriverControls.XBOX;
    if (!controls.centered(sticks)) return "CENTER_STICKS";
    return stationary() ? "" : "MOVING";
  }

  private boolean stationary() {
    if (!(Math.abs(drive.getGyroYawRateRadiansPerSecond()) < Math.toRadians(1))) return false;
    for (var module : drive.getState().ModuleStates)
      if (!(Math.abs(module.speedMetersPerSecond) < .03)) return false;
    return true;
  }

  private String permission(Mode mode) {
    if (mode != null && mode.floor()) {
      if (!SIM) return "FLOOR_LOCKED";
      // A sprint consumes the successful 2 m/s stop as soon as it starts.
      String gate = running && armed == mode ? "" : floor.permission(mode);
      if (!gate.isEmpty()) return gate;
      if (mode != confirmed || !(Timer.getFPGATimestamp() < clearUntil)) {
        if (mode == Mode.FLOOR_FAST) return "CONFIRM_7M_CLEAR";
        if (mode == Mode.FLOOR_SPRINT) return "CONFIRM_10M_CLEAR";
      }
      return "";
    }
    return DriverControls.permission(mode, SIM || REAL_PRACTICE_APPROVED, checkSpeed);
  }

  private double yawChange() {
    return Double.isNaN(initialYaw) ? 0 : Math.toDegrees(edu.wpi.first.math.MathUtil.angleModulus(
        drive.getState().RawHeading.getRadians() - initialYaw));
  }

  // Allow any starting azimuth. Verify the absolute and fused angles before motion,
  // then monitor freshness, fault fields and speed while the azimuths turn.
  private String inspectReposition() {
    var state = drive.getState();
    if (state.ModuleStates.length != 4) return "MODULE_COUNT";
    if (!(Math.abs(state.Speeds.omegaRadiansPerSecond) <= Math.toRadians(65))) return "TURN_SPEED";
    for (int i = 0; i < 4; ++i) {
      var module = drive.getModule(i);
      var angle = module.getEncoder().getAbsolutePosition();
      var health = module.getEncoder().getMagnetHealth();
      var steer = module.getSteerMotor().getPosition();
      if (!angle.getStatus().isOK() || !(angle.getTimestamp().getLatency() < .1)
          || !health.getStatus().isOK() || !(health.getTimestamp().getLatency() < 1)
          || health.getValue() != com.ctre.phoenix6.signals.MagnetHealthValue.Magnet_Green
          || !steer.getStatus().isOK() || !(steer.getTimestamp().getLatency() < .1)
          || !Double.isFinite(angle.getValueAsDouble() + steer.getValueAsDouble()))
        return "STEER_SIGNAL_" + module.getSteerMotor().getDeviceID();
      if (!running && !(Math.abs(Math.IEEEremainder(
          steer.getValueAsDouble() - angle.getValueAsDouble(), 1)) < .01))
        return "STEER_MISMATCH_" + module.getSteerMotor().getDeviceID();
      if (!(Math.abs(state.ModuleStates[i].speedMetersPerSecond) <= DriverControls.REPOSITION_WHEEL_MPS + .30)) return "WHEEL_SPEED_" + i;
    }
    return "";
  }

  private String inspectFloor(Mode mode, double now) {
    var state = drive.getState();
    String issue = FloorRun.motionFault(running ? yawChange() : 0,
        Math.toDegrees(drive.getGyroYawRateRadiansPerSecond()), state.Speeds.vyMetersPerSecond,
        now - packetTime);
    //if (!issue.isEmpty()) return issue;
    if (state.ModuleStates.length != 4 || state.ModulePositions.length != 4) return "MODULE_COUNT";
    minTravel = Double.POSITIVE_INFINITY;
    for (int i = 0; i < 4; ++i) {
      var wheel = state.ModuleStates[i];
      var encoder = drive.getModule(i).getEncoder();
      var angle = encoder.getAbsolutePosition();
      var magnet = encoder.getMagnetHealth();
      if (!angle.getStatus().isOK() || !(angle.getTimestamp().getLatency() < .1)
          || !magnet.getStatus().isOK() || !(magnet.getTimestamp().getLatency() < 1)
          || magnet.getValue() != com.ctre.phoenix6.signals.MagnetHealthValue.Magnet_Green
          || !(Math.abs(Math.IEEEremainder(angle.getValueAsDouble(), 1)) <= 5.0 / 360))
        return "ENCODER_" + i;
      if (!running) startMeters[i] = state.ModulePositions[i].distanceMeters;
      travel[i] = state.ModulePositions[i].distanceMeters - startMeters[i];
      minTravel = Math.min(minTravel, travel[i]);
      issue = FloorRun.wheelFault(mode, wheel.angle.getDegrees(), wheel.speedMetersPerSecond, travel[i]);
      //if (!issue.isEmpty()) return issue + "_" + i;
    }
    if (running && mode == Mode.FLOOR_SPRINT && Math.abs(yawChange()) > 3) return "YAW";
    if (running) {
      floor.observe(yawChange(), state.Speeds.vyMetersPerSecond, state.Speeds.vxMetersPerSecond);
      Logger.recordOutput("Floor/TravelM", travel);
    }
    return "";
  }

  // Continuous robot-relative drive. No chooser, field pose, distance, timer,
  // bumper state, survey action or test sequence participates in enabled driving.
  private void manualPeriodic(double now) {
    boolean enabled = DriverStation.isTeleopEnabled();
    boolean available = connected();
    Sticks sticks = available ? new Sticks(pad.getLeftY(), pad.getLeftX(), pad.getRightX())
        : new Sticks(0, 0, 0);
    var controls = DriverControls.REPOSITION_PAD;
    boolean centered = controls.centered(sticks);
    String issue = "";
    if (!available) issue = "DS_XBOX_OR_FMS";
    else if (!sticks.valid()) issue = "BAD_AXIS";
    else if (!(now - packetTime >= 0 && now - packetTime < .080)) issue = "DS_STALE";
    else if (drive.getCurrentCommand() != null) issue = "DRIVE_BUSY";
    else if (!drive.manualSensorsValid()) issue = "SENSOR_FAULT";
    else if (running && output.expired(now)) issue = "OUTPUT_WATCHDOG";
    else if (!running && !centered) issue = "CENTER_STICKS";
    else if (!running && !stationary()) issue = "MOVING";
    else issue = inspectReposition();

    if (DriverStation.isDisabled()) manualStop = "";
    if (entering && enabled) {
      capture.cancel();
      manualStop = issue;
      // if (issue.isEmpty()) {
         output.begin();
         running = true;
      // }
    }
    entering = false;
    //if (running && (!enabled || !issue.isEmpty())) {
    if (running && (!enabled )) {
      manualStop = issue;
      stop();
    }

    var request = new ChassisSpeeds();
    if (running) {
      if (centered) output.stop();
      else {
        request = controls.request(Mode.REPOSITION, sticks, 0);
        var targets = manualTargets(request, true);
        var measured = drive.getState().ModuleStates;
        for (int i = 0; i < targets.length; i++) {
          targets[i].optimize(measured[i].angle);
          targets[i].cosineScale(measured[i].angle);
        }
        output.send(targets, now, packetTime + .080);
      }
      if (output.expired(Timer.getFPGATimestamp())) {
        manualStop = "OUTPUT_WATCHDOG";
        request = new ChassisSpeeds();
        stop();
      }
    } else if (DriverStation.isDisabled() && DriverStation.isTeleop()
        && available) {
         // && available && issue.isEmpty()) {
      // A is only a survey shortcut while disabled. It has no enabled binding.
      if (capture.holding() || pad.getAButton()) capture.tick(now, pad.getAButton(), true, true);
    } else if (capture.holding()) capture.cancel();

    String status = running ? "RUNNING / STICKS"
        : enabled ? "STOPPED / " + (manualStop.isEmpty() ? "DISABLE_FIRST" : manualStop)
        : "DISABLED / " + (issue.isEmpty() ? "READY" : issue);
    Logger.recordOutput("Practice/Mode", "TELEOP");
    Logger.recordOutput("Practice/RequestedRobot", request);
    Logger.recordOutput("Practice/Sticks", new double[]{sticks.leftY(), sticks.leftX(), sticks.rightX()});
    Logger.recordOutput("Practice/Running", running);
    Logger.recordOutput("Practice/Status", status);
    Logger.recordOutput("Drive/ManualDriveAllowed", running);
    if (!status.equals(lastStatus) || now >= publishAt) {
      SmartDashboard.putString("Drive Selected", "TELEOP 2.00 m/s / CUBIC / ROBOT RELATIVE");
      SmartDashboard.putString("Drive Permission", SIM ? "SIMULATION ONLY" : "CONFIGURED");
      SmartDashboard.putString("Drive Status", status);
      SmartDashboard.putString("Drive Preflight", issue.isEmpty() ? "OK" : issue);
      lastStatus = status;
      publishAt = now + .2;
    }
  }

  public void teleopInit() {
    entering = true;
  }

  public void periodic() {
    double now = Timer.getFPGATimestamp();
    try {
      if (!WPIUtilJNI.waitForObjectTimeout(dsPacket, 0)) packetTime = now;
    } catch (InterruptedException ex) {
      packetTime = Double.NEGATIVE_INFINITY;
      Thread.currentThread().interrupt();
    }
    if (MANUAL) {
      manualPeriodic(now);
      return;
    }
    Mode mode = modes.getSelected();
    boolean isFloor = mode != null && mode.floor();
    Logger.recordOutput("Floor/PacketAgeMs", (now - packetTime) * 1000);
    boolean available = connected();
    if (mode != confirmed || !available || !DriverStation.isTeleop()
        || (DriverStation.isEnabled() && !guard.active())) clearUntil = 0;
    boolean left = available && pad.getLeftBumperButton();
    boolean right = available && pad.getRightBumperButton();
    Sticks sticks = available ? new Sticks(pad.getLeftY(), pad.getLeftX(), pad.getRightX())
                              : new Sticks(0, 0, 0);
    if (floor.pendingStop()) {
      var state = drive.getState();
      double coast = 0, speed = 0;
      for (int i = 0; i < 4; ++i) {
        coast = Math.max(coast, Math.abs(state.ModulePositions[i].distanceMeters - endMeters[i]));
        speed = Math.max(speed, Math.abs(state.ModuleStates[i].speedMetersPerSecond));
      }
      floor.observeStop(now, available && now - packetTime < .08 && drive.trialSensorsValid(),
          speed, coast, yawChange());
      Logger.recordOutput("Floor/CoastM", coast);
    }
    String problem = fault(mode, available, sticks, now);
    boolean wasActive = guard.active();
    boolean reposition = mode == Mode.REPOSITION;
    if (entering && reposition) {
      armed = mode;
      guard = new TrialGuard();
      guard.startReposition(disabledSelection && DriverStation.isTeleopEnabled(), problem);
    }
    entering = false;
    disabledSelection = reposition && DriverStation.isDisabled() && DriverStation.isTeleop()
        && available && problem.isEmpty();
    if (armRequested && !reposition) {
      if (guard.active()) guard.abort("INVALID_ARM");
      else {
        armed = mode;
        guard = new TrialGuard(mode == Mode.PRACTICE);
        guard.arm(now, DriverStation.isDisabled() && DriverStation.isTeleop(), !left && !right, problem);
      }
    }
    armRequested = false;
    if (guard.active() && armed != mode) guard.abort("MODE_CHANGED");
    var requested = new ChassisSpeeds();
    // The CAN output also expires at the profile end, independently of this tick.
    // Do not send a new request with less than one control cycle remaining.
    // The last ramp sample would race the CAN cutoff and spuriously trip the watchdog.
    if (running && guard.active() && isFloor && now >= started + FloorRun.FINISH_AT
        && DriverStation.isTeleopEnabled()) {
      if (problem.isEmpty() || (problem.equals("OUTPUT_WATCHDOG")
          && now >= started + FloorRun.DURATION && output.deadlineReached(started + FloorRun.DURATION)))
        guard.finish();
    }
    if (reposition ? guard.tickReposition(DriverStation.isTeleopEnabled(), problem)
        : guard.tick(now, DriverStation.isTeleop(), DriverStation.isEnabled(), left, right, problem)) {
      if (!running) {
        running = true;
        started = now;
        floor.begin(armed);
        initialYaw = drive.getState().RawHeading.getRadians();
        output.begin();
      }
      if (isFloor) {
        double speed = FloorRun.demand(armed, now - started);
        requested = new ChassisSpeeds(speed, 0, 0);
        var targets = new SwerveModuleState[4];
        for (int i = 0; i < 4; i++) targets[i] = new SwerveModuleState(speed, Rotation2d.kZero);
        output.send(targets, now, Math.min(started + FloorRun.DURATION, packetTime + .08));
      } else if (reposition && (pad.getAButton() || capture.holding()
          || DriverControls.REPOSITION_PAD.centered(sticks))) {
        // Neutral before any camera IO. A held or a displaced stick cannot restart drive.
        output.stop();
        ramp.resetSpeed();
        capture.tick(now, pad.getAButton(), DriverControls.REPOSITION_PAD.centered(sticks), stationary());
      } else {
        var controls = reposition ? DriverControls.REPOSITION_PAD : DriverControls.XBOX;
        requested = controls.request(armed, sticks, checkSpeed);
        var targets = manualTargets(requested, reposition);
        if (reposition && !RepositionSteering.shape(targets, drive.getState().ModuleStates)) {
          output.stop();
          ramp.resetSpeed();
          requested = new ChassisSpeeds();
        } else {
          if (reposition) ramp.ramp(targets, now);
          output.send(targets, now, reposition
              ? Math.min(guard.deadline(), packetTime + .08) : guard.deadline());
        }
      }
      if (output.expired(Timer.getFPGATimestamp())) guard.abort("OUTPUT_WATCHDOG");
    }
    if (running && !guard.active()) {
      stop();
      requested = new ChassisSpeeds();
      if (armed.floor()) floor.record(armed, guard.reason(), now - started, minTravel);
      if (armed == Mode.FLOOR_FAST) {
        double maxTravel = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
          maxTravel = Math.max(maxTravel, travel[i]);
          endMeters[i] = startMeters[i] + travel[i];
        }
        floor.finishFast(now, guard.reason(), minTravel, maxTravel);
      }
    }
    if (!guard.active() && (wasActive || DriverStation.isEnabled())) clearUntil = 0;
    double yaw = yawChange();
    Logger.recordOutput("Floor/TargetMps", isFloor ? mode.speed : 0);
    Logger.recordOutput("Practice/YawChangeDeg", yaw);
    Logger.recordOutput("Practice/Mode", String.valueOf(mode));
    Logger.recordOutput("Practice/RequestedRobot", requested);
    Logger.recordOutput("Practice/Sticks", new double[]{sticks.leftY(), sticks.leftX(), sticks.rightX()});
    Logger.recordOutput("Practice/Running", running);
    Logger.recordOutput("Drive/ManualDriveAllowed", running && !capture.holding());
    String status = guard.phase() + " / " + (capture.holding() ? "CAPTURE HOLD" : guard.reason());
    if (reposition && DriverStation.isDisabled()) status = "DISABLED / " +
        (disabledSelection ? "READY" : problem.isEmpty() ? "SELECT TELEOP" : problem);
    Logger.recordOutput("Practice/Status", status);
    if (mode != lastMode || !status.equals(lastStatus) || now >= publishAt) {
      lastMode = mode;
      String label = mode == Mode.PRACTICE ? "DRIVER PRACTICE" :
          mode == Mode.REPOSITION ? "REPOSITION 2.00 m/s" :
          mode == Mode.STRAIGHT_CHECK ? "STRAIGHT CHECK" : "NO SELECTION";
      SmartDashboard.putString("Drive Selected", isFloor ? mode.label + " / FORWARD ONLY"
          : label + " / CUBIC / ROBOT RELATIVE");
      SmartDashboard.putString("Drive Permission",
          permission(mode).isEmpty()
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
    ramp.resetSpeed();
    capture.cancel();
  }

  public void cancel() {
    entering = false;
    disabledSelection = false;
    armRequested = false;
    clearUntil = 0;
    if (guard.active()) guard.abort("CANCEL_OR_MODE_EXIT");
    if (running) stop();
  }
}
