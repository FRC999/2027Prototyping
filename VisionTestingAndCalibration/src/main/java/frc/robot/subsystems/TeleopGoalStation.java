package frc.robot.subsystems;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.networktables.PubSubOption;
import edu.wpi.first.networktables.StringArrayPublisher;
import edu.wpi.first.networktables.StringSubscriber;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import frc.robot.Constants.AutoConstants;
import frc.robot.Constants.VisionConstants;
import frc.robot.commands.DriveToPosePrecisionCommand;
import frc.robot.commands.TeleopGoal;
import frc.robot.subsystems.vision.Vision;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.littletonrobotics.junction.Logger;

/** One dashboard click schedules one precision command. Only the robot loop schedules motion. */
public final class TeleopGoalStation {
  private final DriveSubsystem drive;
  private final BooleanSupplier manualInput;
  private final StringArrayPublisher panel;
  private final StringSubscriber requests;
  private String ticket = "";
  private long sequence;
  private double nextUpdate;
  private DriveToPosePrecisionCommand move;
  private Pose2d target;
  private String status = "Ready";

  public TeleopGoalStation(DriveSubsystem drive, BooleanSupplier manualInput) {
    this.drive = drive;
    this.manualInput = manualInput;
    var table = NetworkTableInstance.getDefault().getTable(AutoConstants.TELEOP_GOAL_TABLE);
    panel = table.getStringArrayTopic("Panel").publish();
    requests = table.getStringTopic("Request").subscribe("", PubSubOption.sendAll(true));
    panel.set(new String[0]);
    DriveToPosePrecisionCommand.primeTelemetrySchema();
    Logger.recordOutput("TeleopGoal/Status", status);
    Logger.recordOutput("TeleopGoal/FinalPose", Pose2d.kZero);
    Logger.recordOutput("TeleopGoal/FinalErrorMeters", 0.0);
    Logger.recordOutput("TeleopGoal/FinalYawErrorDegrees", 0.0);
  }

  /** Called before the scheduler. Requests received while disabled are discarded. */
  public void update() {
    var incoming = requests.readQueue();
    boolean visible = DriverStation.isDSAttached() && DriverStation.isTeleop();
    boolean enabled = visible && DriverStation.isTeleopEnabled();
    if (!enabled) {
      if (move != null) stop("Disabled");
      ticket = "";
      if (!visible) {
        if (sequence != 0) panel.set(new String[0]);
        sequence = 0;
        target = null;
        status = "Ready";
        return;
      }
    } else if (ticket.isEmpty()) {
      // A fresh ticket on each enable makes old or retained dashboard values harmless.
      ticket = UUID.randomUUID().toString();
      nextUpdate = 0;
    } else {
      if (move != null && !move.isScheduled()) {
        finish(move.didFinishSuccessfully() ? "Settled" : "Timed out or interrupted");
      }
      if (move != null && manualInput.getAsBoolean()) stop("Manual control");
      for (var request : incoming) accept(request.value);
    }
    double now = Timer.getTimestamp();
    if (now < nextUpdate) return;
    nextUpdate = now + VisionConstants.POSITION_DISPLAY_PERIOD_SECONDS;
    Pose2d pose = drive.getPose();
    String remaining = target == null ? "" : String.format(Locale.ROOT, "%.3f m   %.1f deg",
        pose.getTranslation().getDistance(target.getTranslation()),
        target.getRotation().minus(pose.getRotation()).getDegrees());
    panel.set(new String[] {Long.toString(++sequence), ticket, Vision.describePose(pose),
        enabled ? status : "Disabled  /  " + status, move == null ? "idle" : "moving",
        target == null ? "" : Vision.describePose(target), remaining,
        Double.toString(AutoConstants.TELEOP_GOAL_MAX_SPEED_METERS_PER_SECOND),
        Double.toString(Math.toDegrees(AutoConstants.TELEOP_GOAL_MAX_OMEGA_RADIANS_PER_SECOND)),
        Integer.toString(AutoConstants.TELEOP_GOAL_DEFAULT_PERCENT)});
  }

  private void accept(String request) {
    String prefix = ticket + ":";
    if (!request.startsWith(prefix)) return;
    String payload = request.substring(prefix.length());
    ticket = UUID.randomUUID().toString();
    nextUpdate = 0;
    if (payload.equals("cancel")) {
      if (move != null) stop("Cancelled");
      return;
    }
    if (move != null) return;
    TeleopGoal goal;
    try {
      goal = TeleopGoal.parse(payload);
    } catch (IllegalArgumentException invalid) {
      status = "Check X, Y, yaw and speed";
      return;
    }
    if (goal.percent() == 0) {
      status = "Speed 0% / stationary";
      return;
    }
    if (manualInput.getAsBoolean()) {
      status = "Release the sticks to start";
      return;
    }
    Pose2d start = drive.getPose();
    if (!Double.isFinite(start.getX()) || !Double.isFinite(start.getY())
        || !Double.isFinite(start.getRotation().getRadians())) {
      status = "Invalid robot pose";
      return;
    }
    target = goal.pose();
    move = DriveToPosePrecisionCommand.straightLine(drive, goal);
    CommandScheduler.getInstance().schedule(move);
    status = "Moving";
    Logger.recordOutput("TeleopGoal/Status", status);
  }

  private void stop(String reason) {
    CommandScheduler.getInstance().cancel(move);
    finish(reason);
  }

  private void finish(String reason) {
    move = null;
    status = reason;
    nextUpdate = 0;
    var pose = drive.getPose();
    Logger.recordOutput("TeleopGoal/Status", status);
    Logger.recordOutput("TeleopGoal/FinalPose", pose);
    Logger.recordOutput("TeleopGoal/FinalErrorMeters",
        pose.getTranslation().getDistance(target.getTranslation()));
    Logger.recordOutput("TeleopGoal/FinalYawErrorDegrees",
        target.getRotation().minus(pose.getRotation()).getDegrees());
  }
}
