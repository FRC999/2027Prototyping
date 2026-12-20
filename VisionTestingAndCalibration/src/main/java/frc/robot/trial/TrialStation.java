package frc.robot.trial;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Filesystem;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.XboxController;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Commands;
import frc.robot.Constants.VisionConstants;
import frc.robot.subsystems.DriveSubsystem;
import frc.robot.subsystems.vision.Vision;
import frc.robot.subsystems.vision.VisionPolicy;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.littletonrobotics.junction.Logger;

/** Exclusive Teleop evaluation profile. No default driving, legacy bindings or autonomous routes. */
public final class TrialStation {
  private final DriveSubsystem drive;
  private final XboxController pad;
  private final HealthMonitor monitor;
  private final TrialGuard guard = new TrialGuard();
  private final boolean sim = RobotBase.isSimulation();
  private final TrialCourse course = sim ? TrialSettings.SIM_COURSE : TrialSettings.REAL_COURSE;
  private final SendableChooser<TrialCourse.Route> chooser = new SendableChooser<>();
  private final TrialRunner runner;
  private final boolean fieldReviewed;
  private TrialCourse.Route selected = TrialCourse.Route.NONE;
  private boolean armRequested, running, referenced;
  private double publishAt;
  private String lastStatus = "";

  public TrialStation(DriveSubsystem drive, Vision vision, XboxController pad) {
    this.drive = drive;
    this.pad = pad;
    vision.setSingleTagStrategy(VisionPolicy.SingleTagStrategy.PNP);
    vision.setCovarianceModel(VisionPolicy.CovarianceModel.ISOTROPIC);
    monitor = new HealthMonitor(drive, vision,
        sim ? TrialSettings.SIM_LIMITS : TrialSettings.REAL_LIMITS);
    runner = new TrialRunner(drive, course);
    fieldReviewed = sim || matchesLayout();
    chooser.setDefaultOption("NONE", TrialCourse.Route.NONE);
    for (var r : TrialCourse.Route.values())
      if (r != TrialCourse.Route.NONE) chooser.addOption(r.name(), r);
    SmartDashboard.putData("Trial Route", chooser);
    SmartDashboard.putData("Trial - Reference (Disabled Only)",
        Commands.runOnce(this::reference).ignoringDisable(true));
    SmartDashboard.putData("Trial - Arm (Disabled Only)",
        Commands.runOnce(() -> armRequested = DriverStation.isDisabled()).ignoringDisable(true));
    SmartDashboard.putData("Trial - Cancel",
        Commands.runOnce(this::cancel).ignoringDisable(true));
    SmartDashboard.putString("Robot Profile", sim ? "TRIAL SIM" : "2026 GUARDED TRIALS");
    Logger.recordOutput("Trial/Course", String.valueOf(course));
    Logger.recordOutput("Trial/Limits", String.valueOf(
        sim ? TrialSettings.SIM_LIMITS : TrialSettings.REAL_LIMITS));
    Logger.recordOutput("Trial/ReviewedLayout", fieldReviewed);
  }

  private boolean matchesLayout() {
    try {
      byte[] file = Files.readAllBytes(Filesystem.getDeployDirectory().toPath()
          .resolve(VisionConstants.APRILTAG_LAYOUT_RESOURCE));
      String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file));
      Logger.recordOutput("Trial/LayoutSHA256", hash);
      return hash.equalsIgnoreCase(TrialSettings.REVIEWED_FIELD_SHA256)
          && VisionConstants.CUSTOM_FIELD_LAYOUT.getTags().size() >= 2;
    } catch (java.io.IOException | java.security.NoSuchAlgorithmException e) {
      DriverStation.reportError("Trial field verification failed: " + e, false);
      return false;
    }
  }

  private boolean stationary() {
    if (!(Math.abs(drive.getGyroYawRateRadiansPerSecond()) < Math.toRadians(1))) return false;
    for (var m : drive.getState().ModuleStates)
      if (!(Math.abs(m.speedMetersPerSecond) < .03)) return false;
    return true;
  }

  private void reference() {
    if (!DriverStation.isDisabled() || guard.active() || !stationary()) return;
    // Real: establish wheel-only baseline at the current fused estimate. Never move the estimator.
    if (sim) drive.resetPose(course.start());
    monitor.clear();
    referenced = true;
  }

  private boolean connected() {
    return DriverStation.isDSAttached() && !DriverStation.isFMSAttached()
        && pad.isConnected() && DriverStation.getJoystickIsXbox(pad.getPort())
        && DriverStation.getStickButtonCount(pad.getPort()) >= 6;
  }

  private String fault(TrialCourse.Route route, boolean moving) {
    if (course == null || !course.valid()) return "COURSE_LOCKED";
    if (!fieldReviewed) return "CHECK_LAYOUT_HASH";
    if (route == null || route == TrialCourse.Route.NONE) return "SELECT_ROUTE";
    double length = VisionConstants.FIELD_LENGTH_METERS, width = VisionConstants.FIELD_WIDTH_METERS;
    if (!moving && !course.approved(route, length, width)) return "BLOCKED_PATH";
    if (!referenced) return "REFERENCE_REQUIRED";
    if (monitor.report().state() != LocalizationHealth.State.HEALTHY)
      return monitor.report().reason();
    if (!connected()) return "DS_XBOX_OR_FMS";
    if (drive.getCurrentCommand() != null) return "DRIVE_BUSY";
    Pose2d p = drive.getPose(), w = monitor.shadow();
    if (!course.clear(p, w, length, width, 0)) return "KEEP_OUT";
    if (moving) {
      if (!runner.inside(p) || !runner.inside(w)) return "OFF_COURSE";
    } else {
      if (!stationary()) return "MOVING";
      if (!course.atStart(p) || !course.atStart(w) || !course.atStart(monitor.multi()))
        return "CHECK_SURVEYED_START";
    }
    return "";
  }

  /** Called after the scheduler has drained this cycle's vision observations. */
  public void periodic() {
    monitor.update();
    var route = chooser.getSelected();
    boolean available = connected();
    boolean left = available && pad.getLeftBumperButton();
    boolean right = available && pad.getRightBumperButton();
    String problem = fault(route, running);
    double now = Timer.getFPGATimestamp();
    if (armRequested) {
      armRequested = false;
      selected = route;
      guard.arm(now, DriverStation.isDisabled() && DriverStation.isTeleop(), !left && !right, problem);
    }
    if (guard.active() && route != selected) guard.abort("ROUTE_CHANGED");
    if (guard.tick(now, DriverStation.isTeleop(), DriverStation.isEnabled(), left, right, problem)) {
      if (!running) {
        running = true;
        runner.begin(selected, now, guard.deadline());
      }
      runner.execute(now, guard);
    }
    if (running && !guard.active()) stop();
    Logger.recordOutput("Trial/Route", String.valueOf(selected));
    Logger.recordOutput("Trial/Phase", guard.phase().name());
    Logger.recordOutput("Trial/Reason", guard.reason());
    Logger.recordOutput("Trial/Preflight", problem);
    String status = guard.phase() + " / " + guard.reason();
    if (!status.equals(lastStatus) || now >= publishAt) {
      lastStatus = status;
      publishAt = now + .2;
      SmartDashboard.putString("Trial Status", status);
      SmartDashboard.putString("Trial Preflight", problem.isEmpty() ? "OK" : problem);
    }
  }

  private void stop() {
    runner.stop();
    running = referenced = false;
  }

  public void cancel() {
    armRequested = false;
    if (guard.active()) guard.abort("CANCEL_OR_MODE_EXIT");
    if (running) stop();
  }

  public void enterTest() {
    cancel();
    referenced = false;
    monitor.clear();
    SmartDashboard.putString("Localization Health", "PAUSED / STEERING TEST");
  }
}
