package frc.robot.subsystems.vision;

import edu.wpi.first.math.geometry.Pose3d;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.VisionConstants;
import java.util.function.BooleanSupplier;
import org.littletonrobotics.junction.Logger;

/** Disabled-only mount survey. Never resets the estimator or writes camera configuration. */
public final class CameraSurvey extends SubsystemBase {
  private final Vision vision;
  private final BooleanSupplier stationary;
  private StationaryPose3dAccumulator samples;
  private Pose3d robot;
  private int index;
  private double start, last, progress;

  public CameraSurvey(Vision vision, BooleanSupplier stationary) {
    this.vision = vision;
    this.stationary = stationary;
    SmartDashboard.putNumber("Survey Camera", 0);
    SmartDashboard.putNumber("Survey Robot X m", -1);
    SmartDashboard.putNumber("Survey Robot Y m", -1);
    SmartDashboard.putNumber("Survey Heading deg", 999);
    SmartDashboard.putData("Survey - Capture (Disabled Only)",
        Commands.runOnce(this::begin).ignoringDisable(true));
    SmartDashboard.putData("Survey - Cancel", Commands.runOnce(() -> stop("CANCELLED")).ignoringDisable(true));
    SmartDashboard.putString("Survey Field", VisionConstants.FIELD_LENGTH_METERS + " x "
        + VisionConstants.FIELD_WIDTH_METERS + " m, IDs "
        + VisionConstants.CUSTOM_FIELD_LAYOUT.getTags().stream().map(t -> t.ID).sorted().toList());
    clear();
    stop("IDLE");
  }

  private void clear() {
    for (String name : new String[] {"X m", "Y m", "Z m", "Roll deg", "Pitch deg", "Yaw deg"}) {
      SmartDashboard.putNumber("Mount " + name, Double.NaN);
    }
    SmartDashboard.putNumber("Survey Samples", 0);
  }

  private void begin() {
    clear();
    double slot = SmartDashboard.getNumber("Survey Camera", -1);
    index = (int) slot;
    if (slot != index || index < 0 || index >= vision.getCameraCount()) {
      stop("REJECTED - select camera 0 through 3");
      return;
    }
    if (!DriverStation.isDisabled() || !stationary.getAsBoolean()) {
      stop("REJECTED - disable and hold still");
      return;
    }
    try {
      robot = CameraCalibration.surveyedRobot(SmartDashboard.getNumber("Survey Robot X m", -1),
          SmartDashboard.getNumber("Survey Robot Y m", -1),
          SmartDashboard.getNumber("Survey Heading deg", 999));
    } catch (IllegalArgumentException ex) {
      stop(ex.getMessage());
      return;
    }
    samples = new StationaryPose3dAccumulator(100);
    start = progress = last = Timer.getTimestamp();
    Logger.recordOutput("Survey/Robot", robot);
    Logger.recordOutput("Survey/Camera", index);
    status("COLLECTING " + VisionConstants.CAMERA_NAMES[index]);
  }

  private void status(String text) {
    SmartDashboard.putString("Survey Status", text);
    Logger.recordOutput("Survey/Status", text);
  }

  public void stop(String text) { samples = null; status(text); }

  @Override public void periodic() {
    if (samples == null) return;
    double now = Timer.getTimestamp();
    var input = vision.surveyInput(index);
    if (!DriverStation.isDisabled() || !stationary.getAsBoolean() || !input.connected) {
      stop("ABORTED - enabled, moving or disconnected");
      return;
    }
    if (now - start > 15) {
      stop("TIMEOUT - need 100 fresh MultiTag frames");
      return;
    }
    if (!CameraCalibration.usable(input.rawTimestamp, start, last, now)
        || !StationaryPose3dAccumulator.isFinite(input.rawFieldCamera)) return;
    samples.add(input.rawFieldCamera);
    last = input.rawTimestamp;
    if (now >= progress || samples.isReady()) {
      SmartDashboard.putNumber("Survey Samples", samples.count());
      progress = now + .25;
    }
    if (!samples.isReady()) return;
    var mount = CameraCalibration.mount(robot, samples.mean());
    Logger.recordOutput("Survey/RawSamples", samples.samples());
    Logger.recordOutput("Survey/Candidate", mount);
    SmartDashboard.putNumber("Mount X m", mount.getX());
    SmartDashboard.putNumber("Mount Y m", mount.getY());
    SmartDashboard.putNumber("Mount Z m", mount.getZ());
    SmartDashboard.putNumber("Mount Roll deg", Math.toDegrees(mount.getRotation().getX()));
    SmartDashboard.putNumber("Mount Pitch deg", Math.toDegrees(mount.getRotation().getY()));
    SmartDashboard.putNumber("Mount Yaw deg", Math.toDegrees(mount.getRotation().getZ()));
    stop("REVIEW " + VisionConstants.CAMERA_NAMES[index] + " - no changes written");
  }
}
