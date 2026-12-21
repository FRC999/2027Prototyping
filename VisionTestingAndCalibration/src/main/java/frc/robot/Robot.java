package frc.robot;

import org.littletonrobotics.junction.LoggedRobot;
import org.littletonrobotics.junction.Logger;
import org.littletonrobotics.junction.networktables.NT4Publisher;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import edu.wpi.first.wpilibj2.command.Commands;
import frc.robot.util.CANivoreMonitor;
import frc.robot.util.RotatingWPILOGWriter;
import frc.robot.util.TimedReceiver;

/**
 * Main robot lifecycle for the vision/localization prototype.
 *
 * <p>Idea traceability:
 *
 * <p>- 6328 AdvantageKit ecosystem: extend {@link LoggedRobot}, start the logger before creating
 * subsystems, write WPILOG files, and publish NT4 data so AdvantageScope can inspect live and
 * replayed behavior.
 *
 * <p>- WPILib 2026 command framework: schedule and cancel autonomous commands through
 * {@link CommandScheduler} rather than deprecated command instance helpers.
 */
public class Robot extends LoggedRobot {
  private Command autonomousCommand;
  private RobotContainer robotContainer;
  private final RotatingWPILOGWriter logWriter;
  private final TimedReceiver fileTiming;
  private final TimedReceiver ntTiming;
  private final CANivoreMonitor busMonitor;
  private long loopStart;
  private long periodicEnd;

  public Robot() {
    Logger.recordMetadata("ProjectName", "VisionTestingAndCalibration");
    Logger.recordMetadata("Team", "999 MechaRAMS");
    Logger.recordMetadata("Architecture", "2026 Worlds CTRE swerve + PhotonVision + AdvantageKit");

    /*
     * Real robot logs go to the roboRIO filesystem. Simulation logs stay inside the project so
     * desktop tests can be replayed without pulling files from the robot.
     */
    logWriter = new RotatingWPILOGWriter(isReal() ? "/home/lvuser/logs" : "logs/sim");
    fileTiming = new TimedReceiver("File", logWriter);
    ntTiming = new TimedReceiver("NT4", new NT4Publisher());
    Logger.addDataReceiver(fileTiming);
    Logger.addDataReceiver(ntTiming);

    Logger.start();
    robotContainer = new RobotContainer();
    busMonitor = new CANivoreMonitor(Constants.SwerveConstants.CAN_BUS);
    SmartDashboard.putData(
        "Close Current Log And Start New (Disabled Only)",
        Commands.runOnce(this::requestLogRotation).ignoringDisable(true));
    SmartDashboard.putData(
        "Delete Stored Logs And Start Fresh (Disabled Only)",
        Commands.runOnce(this::requestLogPurge).ignoringDisable(true));
  }

  @Override
  public void close() {
    busMonitor.close();
    super.close();
  }

  @Override
  protected void loopFunc() {
    periodicEnd = 0;
    loopStart = System.nanoTime();
    super.loopFunc();
    // WPILib updates dashboards and processes watchdog reports after robotPeriodic.
    // Never call those functions a second time just to measure them.
    if (periodicEnd != 0) {
      Logger.recordOutput("RobotLoop/FrameworkAfterMs", (System.nanoTime() - periodicEnd) / 1e6);
    }
  }

  @Override
  public void robotPeriodic() {
    if (DriverStation.isTestEnabled()) return;
    long start = System.nanoTime();
    CommandScheduler.getInstance().run();
    long afterScheduler = System.nanoTime();
    if (DriverStation.isDisabled()) robotContainer.steerCheck.disabled();
    if (robotContainer.practice != null) robotContainer.practice.periodic();
    else if (robotContainer.station != null) robotContainer.station.periodic();
    else robotContainer.logVisionTestStartPreflight();
    long afterStation = System.nanoTime();
    Logger.recordOutput("Logging/RotationPending", logWriter.isRotationPending());
    Logger.recordOutput("Logging/PurgePending", logWriter.isPurgePending());
    Logger.recordOutput("Logging/RotationCount", logWriter.getRotationCount());
    Logger.recordOutput("Logging/PurgeCount", logWriter.getPurgeCount());
    Logger.recordOutput(
        "Logging/LastRotationTimestampSeconds",
        logWriter.getLastRotationTimestampMicros() / 1_000_000.0);
    Logger.recordOutput(
        "Logging/LastPurgeTimestampSeconds",
        logWriter.getLastPurgeTimestampMicros() / 1_000_000.0);
    Logger.recordOutput("Logging/LastRotationError", logWriter.getLastError());
    Logger.recordOutput("Logging/ActiveLogPath", logWriter.getActiveLogPath());
    busMonitor.publish();
    fileTiming.publish();
    ntTiming.publish();
    long end = System.nanoTime();
    Logger.recordOutput("RobotLoop/FrameworkBeforeMs", (start - loopStart) / 1e6);
    Logger.recordOutput("RobotLoop/StationMs", (afterStation - afterScheduler) / 1e6);
    Logger.recordOutput("RobotLoop/SchedulerMs", (afterScheduler - start) / 1e6);
    Logger.recordOutput("RobotLoop/AfterSchedulerMs", (end - afterScheduler) / 1e6);
    periodicEnd = System.nanoTime();
  }

  private void requestLogRotation() {
    if (!DriverStation.isDisabled()) {
      DriverStation.reportWarning("Log rotation rejected: disable the robot first.", false);
      return;
    }

    if (logWriter.requestRotation()) {
      DriverStation.reportWarning(
          "Starting a new WPILOG and closing the previous one in the background. "
              + "Wait for Logging/RotationPending=false.",
          false);
    } else {
      DriverStation.reportWarning("Log rotation is already pending.", false);
    }
  }

  private void requestLogPurge() {
    if (!DriverStation.isDisabled()) {
      DriverStation.reportWarning("Log purge rejected: disable the robot first.", false);
      return;
    }

    if (logWriter.requestPurge()) {
      DriverStation.reportWarning(
          "Temporarily detaching file logging, deleting all files and subdirectories in the log "
              + "folder, then starting a fresh WPILOG in the background. "
              + "Wait for Logging/PurgePending=false.",
          false);
    } else {
      DriverStation.reportWarning("A log rotation or purge is already pending.", false);
    }
  }

  @Override
  public void autonomousInit() {
    if (robotContainer.practice != null) robotContainer.practice.cancel();
    if (robotContainer.station != null) robotContainer.station.cancel();
    robotContainer.steerCheck.cancel();
    autonomousCommand = robotContainer.getAutonomousCommand();
    if (autonomousCommand != null) {
      CommandScheduler.getInstance().schedule(autonomousCommand);
    }
  }

  @Override
  public void teleopInit() {
    if (robotContainer.practice != null) robotContainer.practice.teleopInit();
    robotContainer.steerCheck.cancel();
    if (autonomousCommand != null) {
      CommandScheduler.getInstance().cancel(autonomousCommand);
    }
  }

  @Override
  public void testInit() {
    CommandScheduler.getInstance().cancelAll();
    CommandScheduler.getInstance().disable();
    robotContainer.enterSteerTest();
  }

  @Override public void teleopExit() {
    if (robotContainer.practice != null) robotContainer.practice.cancel();
    if (robotContainer.station != null) robotContainer.station.cancel();
  }

  @Override public void testPeriodic() { robotContainer.steerCheck.tick(); }

  @Override public void testExit() {
    robotContainer.steerCheck.cancel();
    CommandScheduler.getInstance().enable();
  }
}
