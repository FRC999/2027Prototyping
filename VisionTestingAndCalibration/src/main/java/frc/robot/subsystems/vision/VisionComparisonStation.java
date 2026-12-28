package frc.robot.subsystems.vision;

import static frc.robot.Constants.VisionConstants.*;

import java.util.Locale;
import java.util.Optional;
import java.util.function.DoubleFunction;
import java.util.function.Supplier;
import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.Logger;
import com.ctre.phoenix6.Utils;
import com.ctre.phoenix6.swerve.SwerveDrivetrain.SwerveDriveState;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.kinematics.SwerveDriveKinematics;
import edu.wpi.first.math.kinematics.SwerveDriveOdometry;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;

/** Stage 1. Runs after the scheduler and has no write path to the drivetrain or estimator. */
public final class VisionComparisonStation {
  @AutoLog
  public static class ComparisonInputs {
    public double timestamp;
    public Pose2d motion = Pose2d.kZero;
    public Pose2d ctre = Pose2d.kZero;
    public double reset;
  }

  private final ComparisonInputsAutoLogged input = new ComparisonInputsAutoLogged();
  private final CpuUsage cpu = new CpuUsage();
  private final int size = CAMERAS.size();
  private final CameraComparison check = new CameraComparison(size);
  private final CameraComparison.Frame[] frames = new CameraComparison.Frame[size];
  private final boolean[] visible = new boolean[size];
  private final String[] names = new String[size];
  private final double[] timestamps = new double[size], sigmas = new double[size],
      rawX = new double[size], rawY = new double[size],
      weights = new double[size], alignedX = new double[size], alignedY = new double[size];
  private SwerveDriveOdometry wheels;
  private double lastReset = Double.NaN;
  private boolean started;

  public VisionComparisonStation() {
    for (int i = 0; i < size; i++) {
      String name = CAMERAS.get(i).name();
      names[i] = name.substring(name.length() - 2);
    }
  }

  public void update(Vision vision, Supplier<SwerveDriveState> snapshot,
      Supplier<Translation2d[]> locations, DoubleFunction<Optional<Pose2d>> poseAt,
      double reset, double now, boolean display) {
    long start = System.nanoTime();
    try {
      if (!started) {
        started = true;
        cpu.start();
      }
      // Copy one state per robot loop. Integrate raw module positions with Pigeon yaw in
      // private odometry, never subtract two poses that may contain different vision corrections.
      if (!Logger.hasReplaySource()) {
        var state = snapshot.get();
        if (wheels == null || reset != lastReset) {
          wheels = new SwerveDriveOdometry(new SwerveDriveKinematics(locations.get()),
              state.RawHeading, state.ModulePositions, new Pose2d(0, 0, state.RawHeading));
        }
        input.timestamp = state.Timestamp - Utils.fpgaToCurrentTime(0);
        input.motion = wheels.update(state.RawHeading, state.ModulePositions);
        input.ctre = state.Pose;
        input.reset = reset;
      }
      Logger.processInputs(COMPARISON_LOG + "History", input);
      if (input.reset != lastReset) {
        check.reset();
        lastReset = input.reset;
      }
      check.setFieldRotation(input.ctre.getRotation().minus(input.motion.getRotation()));
      check.addMotion(input.timestamp, input.motion);
      for (int i = 0; i < size; i++) {
        var obs = vision.submittedThisLoop(i);
        visible[i] = vision.hasDisplayPose(i);
        frames[i] = null;
        if (obs == null || obs.timestamp() < input.reset) continue;
        double sigma = VisionPolicy.standardDeviations(
            i, obs.averageTagDistance(), obs.tagCount(), false).get(0, 0);
        frames[i] = new CameraComparison.Frame(obs.timestamp(),
            obs.pose().getX(), obs.pose().getY(), sigma);
      }
      check.update(now, frames, visible);
      int separated = check.separatedCamera();
      // The live estimate at capture time already includes CTRE's vision corrections.
      // Used for comparison only, never as the displacement between frames.
      var result = check.combined;
      Pose2d live = !Logger.hasReplaySource() && result.count() > 0 && result.time() <= input.timestamp
          ? poseAt.apply(Utils.fpgaToCurrentTime(result.time())).orElse(null) : null;
      double calculationMs = (System.nanoTime() - start) / 1e6;
      log(separated);
      Logger.recordOutput(COMPARISON_LOG + "CtreAtCaptureXMeters", live == null ? Double.NaN : live.getX());
      Logger.recordOutput(COMPARISON_LOG + "CtreAtCaptureYMeters", live == null ? Double.NaN : live.getY());
      Logger.recordOutput(COMPARISON_LOG + "DifferenceMeters", live == null ? Double.NaN
          : Math.hypot(live.getX() - result.x(), live.getY() - result.y()));
      if (display) publish(separated);
      Logger.recordOutput(COMPARISON_LOG + "CalculationMs", calculationMs);
      Logger.recordOutput(COMPARISON_LOG + "Error", "");
    } catch (RuntimeException | LinkageError failure) {
      // A failed diagnostic can invalidate only its own history.
      wheels = null;
      check.reset();
      Logger.recordOutput(COMPARISON_LOG + "Error", failure.toString());
      if (display) {
        SmartDashboard.putString("Camera disagreement", "Comparison unavailable");
        SmartDashboard.putString("Camera deviations", "--");
      }
    }
    Logger.recordOutput(COMPARISON_LOG + "TotalMs", (System.nanoTime() - start) / 1e6);
  }

  private void log(int separated) {
    var estimate = check.combined;
    for (int i = 0; i < size; i++) {
      var p = check.batch[i];
      timestamps[i] = frames[i] == null ? Double.NaN : frames[i].time();
      rawX[i] = frames[i] == null ? Double.NaN : frames[i].x();
      rawY[i] = frames[i] == null ? Double.NaN : frames[i].y();
      sigmas[i] = frames[i] == null ? Double.NaN : frames[i].sigma();
      alignedX[i] = p == null ? Double.NaN : p.x();
      alignedY[i] = p == null ? Double.NaN : p.y();
      weights[i] = p == null ? 0 : p.weight() / estimate.totalWeight();
    }
    Logger.recordOutput(COMPARISON_LOG + "CameraOrder", names);
    Logger.recordOutput(COMPARISON_LOG + "CaptureSeconds", timestamps);
    Logger.recordOutput(COMPARISON_LOG + "RawXMeters", rawX);
    Logger.recordOutput(COMPARISON_LOG + "RawYMeters", rawY);
    Logger.recordOutput(COMPARISON_LOG + "SigmaMeters", sigmas);
    Logger.recordOutput(COMPARISON_LOG + "AlignedXMeters", alignedX);
    Logger.recordOutput(COMPARISON_LOG + "AlignedYMeters", alignedY);
    Logger.recordOutput(COMPARISON_LOG + "Weight", weights);
    Logger.recordOutput(COMPARISON_LOG + "Count", estimate.count());
    Logger.recordOutput(COMPARISON_LOG + "ReferenceSeconds", estimate.time());
    Logger.recordOutput(COMPARISON_LOG + "CombinedXMeters", estimate.x());
    Logger.recordOutput(COMPARISON_LOG + "CombinedYMeters", estimate.y());
    Logger.recordOutput(COMPARISON_LOG + "CombinedSigmaMeters", estimate.sigma());
    Logger.recordOutput(COMPARISON_LOG + "PeerCount", check.peerCount);
    Logger.recordOutput(COMPARISON_LOG + "PeerReferenceSeconds", check.peerTime);
    Logger.recordOutput(COMPARISON_LOG + "DeviationMeters", check.deviations);
    Logger.recordOutput(COMPARISON_LOG + "SeparatedCamera", separated < 0 ? "" : names[separated]);
    var usage = cpu.latest();
    Logger.recordOutput(COMPARISON_LOG + "SystemCpuPercent", usage.systemPercent());
    Logger.recordOutput(COMPARISON_LOG + "ProcessCpuPercent", usage.processPercent());
  }

  private void publish(int separated) {
    StringBuilder list = new StringBuilder();
    for (int i = 0; i < size; i++) {
      if (!list.isEmpty()) list.append("    ");
      list.append(names[i]).append("  ");
      if (Double.isFinite(check.deviations[i])) {
        list.append(Math.round(check.deviations[i] * 1000)).append(" mm");
      } else list.append("--");
    }
    String status;
    if (check.peerCount < 2) status = "Need two recent cameras";
    else if (check.peerCount == 2) status = "Pair only - cannot identify source";
    else if (separated < 0) status = "No single camera stands apart";
    else status = String.format(Locale.ROOT, "Camera %s   %.0f mm from %d peers",
        names[separated], check.deviations[separated] * 1000, check.peerCount - 1);
    SmartDashboard.putString("Camera disagreement", status);
    SmartDashboard.putString("Camera deviations", list.toString());
  }
}
