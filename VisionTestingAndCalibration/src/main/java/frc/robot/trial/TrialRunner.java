package frc.robot.trial;

import com.pathplanner.lib.controllers.PPHolonomicDriveController;
import com.pathplanner.lib.trajectory.PathPlannerTrajectoryState;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.trajectory.TrapezoidProfile;
import edu.wpi.first.wpilibj.Timer;
import frc.robot.commands.DriveToPosePrecisionCommand;
import frc.robot.subsystems.DriveSubsystem;
import java.util.List;
import org.littletonrobotics.junction.Logger;

/** Only invoked from the isolated trial profile. Owns child lifecycles; no queued motions. */
final class TrialRunner {
  private final DriveSubsystem drive;
  private final TrialCourse course;
  private final TrialOutput output;
  private final PPHolonomicDriveController follower = DriveSubsystem.pathController();
  private List<Pose2d> targets = List.of();
  private int leg;
  private double tick, started, deadline, legStarted;
  private DriveToPosePrecisionCommand precision;
  private TrapezoidProfile transit;
  private boolean ending;

  TrialRunner(DriveSubsystem drive, TrialCourse course) {
    this.drive = drive;
    this.course = course;
    output = new TrialOutput(drive, course);
    DriveToPosePrecisionCommand.primeTelemetrySchema();
    Logger.recordOutput("Trial/AppliedRobot", new ChassisSpeeds());
    Logger.recordOutput("Trial/Target", Pose2d.kZero);
    Logger.recordOutput("Trial/Reference", Pose2d.kZero);
    Logger.recordOutput("Trial/Leg", 0);
    Logger.recordOutput("Trial/Stage", "IDLE");
    Logger.recordOutput("Trial/ElapsedSeconds", 0.0);
  }

  void begin(TrialCourse.Route route, double now, double deadline) {
    this.deadline = deadline;
    started = tick = legStarted = now;
    targets = course.targets(route);
    leg = 0;
    output.begin(now);
    if (route == TrialCourse.Route.FOLLOW_FORWARD) {
      follower.reset(drive.getPose(), drive.getRobotRelativeSpeeds());
      transit = new TrapezoidProfile(new TrapezoidProfile.Constraints(
          course.speed(), course.acceleration()));
    } else startPrecision();
  }

  private void startPrecision() {
    transit = null;
    legStarted = tick;
    precision = new DriveToPosePrecisionCommand(drive, targets.get(leg));
    precision.configureTrial(course, (velocity, hold) -> {
      if (!ending) output.send(velocity, hold, tick, Math.min(deadline, legStarted + 4));
    });
    precision.initialize();
  }

  boolean inside(Pose2d p) {
    return course.inCorridor(leg == 0 ? course.start() : targets.get(leg - 1), targets.get(leg), p);
  }

  private void endPrecision(boolean interrupted) {
    if (precision == null) return;
    ending = true;
    precision.end(interrupted);
    precision = null;
    ending = false;
  }

  void stop() {
    output.stop();
    endPrecision(true);
    transit = null;
    Logger.recordOutput("Trial/Stage", "IDLE");
  }

  void execute(double now, TrialGuard guard) {
    tick = now;
    if (output.expired(now)) {
      guard.abort("OUTPUT_WATCHDOG");
      return;
    }
    Pose2d goal = targets.get(leg);
    Pose2d measured = drive.getPose();
    Logger.recordOutput("Trial/Target", goal);
    Logger.recordOutput("Trial/Leg", leg + 1);
    Logger.recordOutput("Trial/ElapsedSeconds", now - started);
    // One bounded straight trajectory for A/B with FORWARD. Hand off spatially only.
    if (transit != null && goal.getTranslation().getDistance(measured.getTranslation())
        <= course.stepMeters() * .4) startPrecision();
    if (transit != null) {
      if (now - legStarted >= 4) {
        guard.abort("TRANSIT_TIMEOUT");
        return;
      }
      var q = transit.calculate(now - legStarted, new TrapezoidProfile.State(),
          new TrapezoidProfile.State(course.stepMeters(), 0));
      var ref = new PathPlannerTrajectoryState();
      ref.heading = course.start().getRotation();
      ref.pose = new Pose2d(course.start().getTranslation().plus(
          new Translation2d(q.position, ref.heading)), ref.heading);
      ref.fieldSpeeds = new ChassisSpeeds(q.velocity * ref.heading.getCos(),
          q.velocity * ref.heading.getSin(), 0);
      Logger.recordOutput("Trial/Reference", ref.pose);
      Logger.recordOutput("Trial/Stage", "FOLLOW");
      output.send(follower.calculateRobotRelativeSpeeds(measured, ref), false, tick,
          Math.min(deadline, legStarted + 4));
    } else {
      Logger.recordOutput("Trial/Stage", "PRECISION");
      if (now - legStarted >= 4) {
        guard.abort("PRECISION_TIMEOUT");
        return;
      }
      precision.execute();
      Logger.recordOutput("Trial/Reference", precision.profilePose());
      if (precision.isFinished()) {
        boolean qualified = precision.didFinishSuccessfully();
        endPrecision(false);
        if (!qualified) guard.abort("PRECISION_TIMEOUT");
        else if (++leg == targets.size()) guard.finish();
        else startPrecision();
      }
    }
    if (output.expired(Timer.getFPGATimestamp())) guard.abort("OUTPUT_WATCHDOG");
  }
}
