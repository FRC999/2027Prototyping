package frc.robot.trial;

import edu.wpi.first.apriltag.AprilTagFieldLayout;
import edu.wpi.first.networktables.NetworkTableInstance;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import frc.robot.Constants.VisionConstants;
import frc.robot.subsystems.vision.StationaryPose3dAccumulator;
import frc.robot.subsystems.vision.VisionIOInputsAutoLogged;
import frc.robot.subsystems.vision.VisionIOPhotonVision;
import frc.robot.trial.CaptureGate.Phase;
import java.io.IOException;
import java.util.Optional;
import org.littletonrobotics.junction.Logger;

/** Read-only survey. No estimator, mount writes, field resets or drive requests. */
final class StationaryCapture {
  private final String[] names = VisionConstants.CAMERA_NAMES.clone();
  private final VisionIOPhotonVision[] cameras = new VisionIOPhotonVision[names.length];
  private final VisionIOInputsAutoLogged[] inputs = new VisionIOInputsAutoLogged[names.length];
  private final StationaryPose3dAccumulator[] samples = new StationaryPose3dAccumulator[names.length];
  private final double[] last = new double[names.length];
  private AprilTagFieldLayout field;
  private CaptureGate gate = new CaptureGate();
  private int number;

  StationaryCapture() {
    // Load PhotonVision time sync, field geometry and AdvantageKit schemas while disabled.
    try {
      field = AprilTagFieldLayout.loadFromResource("/survey/practice-field.json");
      for (int i = 0; i < names.length; i++) {
        cameras[i] = new VisionIOPhotonVision(names[i], Optional.empty());
        Logger.processInputs("StaticSurvey/" + names[i] + "/Input", new VisionIOInputsAutoLogged());
      }
      status("IDLE");
    } catch (IOException | RuntimeException ex) {
      Logger.recordOutput("StaticSurvey/InitError", ex.toString());
      status("CAMERA INIT ERROR");
    }
  }

  boolean holding() { return gate.holding(); }

  void cancel() {
    if (gate.phase() == Phase.SETTLING || gate.phase() == Phase.COLLECTING) status("CANCELLED");
    gate = new CaptureGate();
  }

  void tick(double now, boolean a, boolean centered, boolean still) {
    Phase before = gate.phase();
    gate.tick(now, a, centered, still);
    Phase phase = gate.phase();
    if (phase == Phase.IDLE || (before == phase && phase != Phase.COLLECTING)) return;
    if (phase == Phase.SETTLING) {
      number++;
      for (int i = 0; i < names.length; i++) {
        samples[i] = new StationaryPose3dAccumulator(100);
        inputs[i] = new VisionIOInputsAutoLogged();
        last[i] = Double.NEGATIVE_INFINITY;
      }
      status("SETTLING");
    } else if (phase == Phase.COLLECTING) {
      if (before != phase) status("COLLECTING");
      for (int i = 0; i < names.length; i++) collect(i, now);
    } else if (phase == Phase.FINISHED) {
      int total = 0;
      for (int i = 0; i < names.length; i++) {
        total += samples[i].count();
        Logger.recordOutput("StaticSurvey/" + names[i] + "/Samples", samples[i].samples());
      }
      status(total == 0 ? "NO MULTITAG" : "RECORDED");
    } else status("ABORTED / MOTION OR TIMEOUT");
  }

  // Drain published feeds only during neutral stationary capture.
  private void collect(int i, double now) {
    String key = "StaticSurvey/" + names[i];
    if (samples[i].isReady()) return;
    var input = inputs[i];
    input.rawTimestamp = Double.NaN;
    input.connected = false;
    try {
      if (cameras[i] != null && NetworkTableInstance.getDefault()
          .getTopic("/photonvision/" + names[i] + "/rawBytes").exists()) {
        cameras[i].updateInputs(input, field);
      }
    } catch (RuntimeException ex) {
      input.rawTimestamp = Double.NaN;
      Logger.recordOutput(key + "/Error", ex.toString());
    }
    Logger.processInputs(key + "/Input", input);
    if (input.connected && gate.fresh(input.rawTimestamp, last[i], now)
        && StationaryPose3dAccumulator.isFinite(input.rawFieldCamera)) {
      samples[i].add(input.rawFieldCamera);
      last[i] = input.rawTimestamp;
    }
    Logger.recordOutput(key + "/Count", samples[i].count());
  }

  private void status(String text) {
    Logger.recordOutput("StaticSurvey/Number", number);
    Logger.recordOutput("StaticSurvey/Status", text);
    SmartDashboard.putNumber("Capture Number", number);
    SmartDashboard.putString("Capture Status", text);
    StringBuilder counts = new StringBuilder();
    for (int i = 0; i < names.length; i++) {
      if (i > 0) counts.append("  ");
      counts.append(names[i]).append("=").append(samples[i] == null ? 0 : samples[i].count());
    }
    SmartDashboard.putString("Capture Counts", counts.toString());
  }
}
