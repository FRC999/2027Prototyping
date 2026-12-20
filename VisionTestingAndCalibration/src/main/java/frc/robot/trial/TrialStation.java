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
import org.littletonrobotics.junction.Logger;

/** Exclusive Teleop evaluation profile. No default driving, legacy bindings or autonomous routes. */
public final class TrialStation {
  private final DriveSubsystem drive;
  private final XboxController pad;
  private final HealthMonitor monitor;
  private final TrialGuard guard = new TrialGuard();
  private final boolean sim = RobotBase.isSimulation();
  private final TrialCourse course;
  private final SendableChooser<TrialCourse.Route> chooser = new SendableChooser<>();
  private final TrialRunner runner;
  private final RestrictedAreas areas;
  private String blocker = "";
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
    areas = RestrictedAreas.load(Filesystem.getDeployDirectory().toPath()
        .resolve(VisionConstants.APRILTAG_LAYOUT_RESOURCE), VisionConstants.FIELD_LENGTH_METERS,
        VisionConstants.FIELD_WIDTH_METERS, sim, TrialSettings.REVIEWED_AREAS_SHA256,
        sim ? TrialSettings.SIM_MOTION : TrialSettings.REAL_MOTION);
    course = areas.course();
    SmartDashboard.putString("Trial Plan", course == null ? "LOCKED" : String.format(
        java.util.Locale.ROOT, "X %.3f Y %.3f m / %.2f deg / step %.3f m / turn %.2f deg",
        course.start().getX(), course.start().getY(), course.start().getRotation().getDegrees(),
        course.stepMeters(), course.turnDegrees()));
    runner = new TrialRunner(drive, course);
    SmartDashboard.putString("Trial Areas", areas.ready()
        ? "LOADED / " + areas.boxes().size() + " / " + areas.areasHash().substring(0, 12)
        : areas.status());
    Logger.recordOutput("Trial/LayoutSHA256", areas.fieldHash());
    Logger.recordOutput("Trial/AreasSHA256", areas.areasHash());
    Logger.recordOutput("Trial/AreasStatus", areas.status());
    Logger.recordOutput("Trial/Areas", areas.boxes().toString());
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
    Logger.recordOutput("Trial/ReviewedLayout", areas.ready());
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
    if (sim && course != null) drive.resetPose(course.start());
    monitor.clear();
    referenced = true;
  }

  private boolean connected() {
    return DriverStation.isDSAttached() && !DriverStation.isFMSAttached()
        && pad.isConnected() && DriverStation.getJoystickIsXbox(pad.getPort())
        && DriverStation.getStickButtonCount(pad.getPort()) >= 6;
  }

  private String fault(TrialCourse.Route route, boolean moving) {
    blocker = "";
    if (!areas.ready()) return areas.status();
    if (course == null || !course.valid() || VisionConstants.CUSTOM_FIELD_LAYOUT.getTags().size() < 2)
      return "COURSE_LOCKED";
    if (route == null || route == TrialCourse.Route.NONE) return "SELECT_ROUTE";
    double length = VisionConstants.FIELD_LENGTH_METERS, width = VisionConstants.FIELD_WIDTH_METERS;
    if (!moving) {
      blocker = course.blocker(route, length, width);
      if (!blocker.isEmpty()) return "BLOCKED_PATH";
    }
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
    Logger.recordOutput("Trial/Blocker", blocker);
    String status = guard.phase() + " / " + guard.reason();
    if (!status.equals(lastStatus) || now >= publishAt) {
      lastStatus = status;
      publishAt = now + .2;
      SmartDashboard.putString("Trial Status", status);
      SmartDashboard.putString("Trial Blocker", blocker.isEmpty() ? "-" : blocker);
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
