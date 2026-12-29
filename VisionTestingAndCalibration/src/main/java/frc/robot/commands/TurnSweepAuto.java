package frc.robot.commands;

import static frc.robot.Constants.TurnSweepConstants.*;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import frc.robot.subsystems.DriveSubsystem;
import frc.robot.subsystems.vision.Vision;
import java.util.ArrayList;
import org.littletonrobotics.junction.Logger;

/** Off-field camera characterization only. The DS owns enable and disable, never the chooser. */
public final class TurnSweepAuto {
  private final DriveSubsystem drive;
  private final Vision vision;
  private Pose2d from;
  private TurnSweepPlan.Leg leg;
  private String failure;
  private String display = "";

  public TurnSweepAuto(DriveSubsystem drive, Vision vision) {
    this.drive = drive;
    this.vision = vision;
    status("Idle");
    logLeg(0, 0, Pose2d.kZero);
  }

  private static void logLeg(int index, double rate, Pose2d target) {
    Logger.recordOutput("TurnSweep/Leg", index);
    Logger.recordOutput("TurnSweep/SignedRateDegPerSec", rate);
    Logger.recordOutput("TurnSweep/Target", target);
  }

  private void status(String text) {
    if (!text.equals(display)) {
      display = text;
      SmartDashboard.putString("Camera sweep status", text);
      Logger.recordOutput("TurnSweep/Status", text);
    }
  }

  private String problem() {
    if (DriverStation.isFMSAttached()) return "Practice field only";
    if (!TurnSweepPlan.atStart(drive.getPose())) return "Check start XY and yaw";
    if (!vision.allCamerasConnected()) return "Check camera connections";
    return "";
  }

  public void preflight() {
    if (DriverStation.isDisabled()) {
      String issue = problem();
      String value = issue.isEmpty() ? "Start pose and cameras OK" : issue;
      if (!value.equals(SmartDashboard.getString("Camera sweep preflight", ""))) {
        SmartDashboard.putString("Camera sweep preflight", value);
      }
    }
  }

  private boolean failed() {
    if (failure.isEmpty() && (!DriverStation.isAutonomousEnabled() || DriverStation.isFMSAttached()))
      failure = "Left practice Auto";
    if (failure.isEmpty() && leg != null
        && !TurnSweepPlan.insideLane(from, leg.target(), drive.getPose()))
      failure = "Outside planned lane";
    return !failure.isEmpty();
  }

  public Command build() {
    var steps = new ArrayList<Command>();
    var legs = TurnSweepPlan.legs();
    steps.add(Commands.runOnce(() -> {
      drive.stop();
      leg = null;
      failure = problem();
      logLeg(0, 0, TurnSweepPlan.START);
      status("Stationary reference");
    }, drive));
    steps.add(Commands.waitSeconds(START_PAUSE_S));
    steps.add(Commands.runOnce(() -> failure = problem()));
    for (int i = 0; i < legs.size(); i++) {
      int index = i + 1;
      var next = legs.get(i);
      var move = DriveToPosePrecisionCommand.sweep(drive, next);
      String label = index + "/" + legs.size() + " " + next.name();
      steps.add(Commands.runOnce(() -> {
        leg = next;
        from = drive.getPose();
        logLeg(index, next.signedDps(), next.target());
        status(label);
      }));
      steps.add(move);
      steps.add(Commands.runOnce(() -> {
        if (!move.didFinishSuccessfully()) {
          failure = move.sweepTrackingLost() ? "Yaw tracking lost" : "Did not settle";
        } else {
          status("Pause " + label);
        }
      }));
      steps.add(Commands.waitSeconds(PAUSE_S));
    }
    return Commands.sequence(steps.toArray(Command[]::new))
        .until(this::failed)
        .finallyDo(interrupted -> {
          drive.stop();
          status(!failure.isEmpty() ? "Stopped - " + failure
              : interrupted ? "Interrupted" : "Complete");
        }).withName(NAME);
  }
}
