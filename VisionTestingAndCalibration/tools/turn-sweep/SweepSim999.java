import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import frc.robot.commands.DriveToPosePrecisionCommand;
import frc.robot.commands.TurnSweepAuto;
import frc.robot.commands.TurnSweepPlan;
import frc.robot.subsystems.DriveSubsystem;
import frc.robot.subsystems.vision.Vision;
import frc.robot.subsystems.vision.VisionIO;
import java.util.Locale;

/** Desktop-only CTRE smoke test. Connected camera stubs supply no observations. */
public final class SweepSim999 {
  public static void main(String[] args) {
    if (!HAL.initialize(500, 0) || !RobotBase.isSimulation()) {
      throw new IllegalStateException("Requires desktop simulation");
    }
    try {
      System.exit(run());
    } catch (Throwable failure) {
      failure.printStackTrace();
      System.exit(3);
    }
  }

  private static int run() {
    var drive = DriveSubsystem.create();
    var camera = new VisionIO() {
      @Override
      public void updateInputs(VisionIOInputs inputs) {
        inputs.connected = true;
      }
    };
    var vision = new Vision((pose, time, std) -> {}, drive::getPose, drive::getLastResetTimeSeconds,
        drive::sampleHeadingAt, camera, camera, camera, camera);
    DriveToPosePrecisionCommand.primeTelemetrySchema();
    var sequence = new TurnSweepAuto(drive, vision).build();
    var scheduler = CommandScheduler.getInstance();
    DriverStationSim.setDsAttached(true);
    DriverStationSim.setAutonomous(true);
    DriverStationSim.setEnabled(false);
    double start = Timer.getFPGATimestamp();
    double next = start;
    double peak = 0;
    String previous = "";
    boolean started = false;
    try {
      while (Timer.getFPGATimestamp() - start < 235) {
        double elapsed = Timer.getFPGATimestamp() - start;
        if (elapsed > 1.5 && !started) {
          drive.resetPose(TurnSweepPlan.START);
          DriverStationSim.setEnabled(true);
        }
        DriverStationSim.notifyNewData();
        DriverStation.refreshData();
        if (DriverStation.isAutonomousEnabled() && !started) {
          started = true;
          sequence.schedule();
        }
        scheduler.run();
        String status = SmartDashboard.getString("Camera sweep status", "?");
        peak = Math.max(peak, Math.abs(Math.toDegrees(drive.getGyroYawRateRadiansPerSecond())));
        if (!previous.equals(status)) {
          var pose = drive.getPose();
          System.out.printf(Locale.ROOT, "%.2f %s  %.2f %.2f %.1f peak %.1f%n",
              elapsed, status, pose.getX(), pose.getY(), pose.getRotation().getDegrees(), peak);
          System.out.flush();
          previous = status;
          peak = 0;
        }
        if (started && !sequence.isScheduled()) return status.equals("Complete") ? 0 : 2;
        next += 0.02;
        Timer.delay(Math.max(0, next - Timer.getFPGATimestamp()));
      }
      return 1;
    } finally {
      scheduler.cancelAll();
      DriverStationSim.setEnabled(false);
      DriverStationSim.notifyNewData();
    }
  }
}
