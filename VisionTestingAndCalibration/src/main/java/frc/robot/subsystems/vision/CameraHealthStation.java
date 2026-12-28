package frc.robot.subsystems.vision;

import static frc.robot.Constants.VisionConstants.COMPARISON_LOG;
import static frc.robot.Constants.VisionConstants.Health.*;
import java.util.Arrays;
import java.util.Locale;
import org.littletonrobotics.junction.Logger;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Rotation3d;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;

/** Read-only SmartDashboard and AdvantageKit outputs for the Stage 1 comparison. */
final class CameraHealthStation {
  private static final String ROOT = COMPARISON_LOG + "Health/";
  private static final String[] AXES = {"Yaw", "Pitch", "Roll"};
  private final AttitudeHistory history = new AttitudeHistory();
  private final Display[] displays;
  private double yawOffset = Double.NaN;
  private double spread;

  CameraHealthStation(String[] names) {
    displays = Arrays.stream(names).map(Display::new).toArray(Display[]::new);
  }

  void reset() {
    history.clear();
    yawOffset = Double.NaN;
    for (var d : displays) d.health.reset();
  }

  void update(Vision vision, CameraComparison comparison, double gyroTime,
      Rotation3d gyro, Rotation2d fieldOffset, double now) {
    // Anchor yaw once on startup/reset. Later vision corrections must not move this reference.
    if (!Double.isFinite(yawOffset)) yawOffset = fieldOffset.getRadians();
    history.add(gyroTime, new Rotation3d(gyro.getX(), gyro.getY(), gyro.getZ() + yawOffset));
    spread = comparison.referenceSpread();
    for (int i = 0; i < displays.length; i++) {
      var d = displays[i];
      var frame = comparison.newFrame(i);
      var obs = vision.submittedThisLoop(i);
      boolean multi = frame != null && obs != null && obs.tagCount() >= 2;
      double time = frame == null ? Double.NaN : frame.time();
      var at = multi ? history.at(time).orElse(null) : null;
      d.gyroAtCapture = at;
      d.deviation = comparison.deviations[i];
      d.peerPair = comparison.nearestPeerPair(i);
      d.health.update(now, vision.connected(i), vision.hasDisplayPose(i), time, d.deviation,
          Math.max(spread, d.peerPair), multi,
          at == null ? null : AttitudeHistory.differences(obs.pose().getRotation(), at));
    }
  }

  void logAndDisplay(boolean publish) {
    Logger.recordOutput(ROOT + "PeerSpreadMeters", spread);
    Logger.recordOutput(ROOT + "GyroFieldOffsetDeg", Math.toDegrees(yawOffset));
    for (var d : displays) {
      d.log();
      if (publish) d.publish();
    }
  }

  void showUnavailable() {
    for (var d : displays) {
      SmartDashboard.putString(d.key, "Unavailable");
      SmartDashboard.putString(d.anglesKey, "--");
    }
  }

  private static final class Display {
    final CameraHealth health;
    final String key, anglesKey, path;
    final HealthEvidence[] signals;
    final double[] fractions, spans, recoveries, gyro = new double[AXES.length];
    final int[] counts, good;
    final String[] levels;
    double deviation, peerPair;
    Rotation3d gyroAtCapture;

    Display(String name) {
      health = new CameraHealth(BASELINES.get(name));
      path = ROOT + name + "/";
      key = "Camera " + name + " health";
      anglesKey = "Camera " + name + " angles";
      signals = new HealthEvidence[] {health.position, health.axes[0], health.axes[1], health.axes[2]};
      int n = 0;
      for (var s : signals) n += s.windows.length;
      counts = new int[n];
      fractions = new double[n];
      spans = new double[n];
      recoveries = new double[signals.length];
      good = new int[signals.length];
      levels = new String[signals.length];
    }

    void log() {
      // Signal order XY, yaw, pitch, roll. Window order follows HealthEvidence factories.
      int k = 0;
      for (int i = 0; i < signals.length; i++) {
        var signal = signals[i];
        levels[i] = signal.level().name();
        good[i] = signal.recoveryCount();
        recoveries[i] = signal.recoverySeconds();
        for (var w : signal.windows) {
          counts[k] = w.count();
          fractions[k] = w.fraction();
          spans[k++] = w.span();
        }
      }
      if (gyroAtCapture != null) {
        gyro[0] = Math.toDegrees(gyroAtCapture.getZ());
        gyro[1] = Math.toDegrees(gyroAtCapture.getY());
        gyro[2] = Math.toDegrees(gyroAtCapture.getX());
      } else Arrays.fill(gyro, Double.NaN);
      Logger.recordOutput(path + "PeerPairMeters", peerPair);
      Logger.recordOutput(path + "XYStatus", health.xyStatus.name());
      Logger.recordOutput(path + "AngleStatus", health.angleStatus.name());
      Logger.recordOutput(path + "XYVote", health.xyVote);
      Logger.recordOutput(path + "AngleVote", health.angleVote);
      Logger.recordOutput(path + "GyroAtCaptureDeg", gyro);
      Logger.recordOutput(path + "RawDifferenceDeg", health.raw);
      Logger.recordOutput(path + "BaselineDeg", health.baseline);
      Logger.recordOutput(path + "DeviationDeg", health.degrees);
      Logger.recordOutput(path + "Levels", levels);
      Logger.recordOutput(path + "Samples", counts);
      Logger.recordOutput(path + "Fraction", fractions);
      Logger.recordOutput(path + "SpanSeconds", spans);
      Logger.recordOutput(path + "RecoveryCount", good);
      Logger.recordOutput(path + "RecoverySeconds", recoveries);
    }

    void publish() {
      StringBuilder status = new StringBuilder("XY ");
      if (health.xyStatus != CameraHealth.Status.TRACKING) status.append(health.xyStatus);
      else if (!Double.isFinite(deviation)) status.append("NEED_PEERS");
      else {
        status.append(health.position.level() == HealthEvidence.Level.OK && deviation >= WARNING_METERS
            ? "PENDING" : levels[0]).append(' ').append(Math.round(deviation * 1000)).append(" mm");
      }
      if (health.xyStatus != CameraHealth.Status.TRACKING && health.position.level() != HealthEvidence.Level.OK)
        status.append(" (last ").append(levels[0]).append(')');
      String source = health.baseline.length == 0 ? "RAW" : "BASELINE";
      status.append(" | ").append(source);
      if (health.angleStatus != CameraHealth.Status.TRACKING) status.append(' ').append(health.angleStatus);
      else if (Arrays.stream(health.axes).allMatch(a -> a.level() == HealthEvidence.Level.OK))
        status.append(Arrays.stream(health.degrees).anyMatch(a -> Math.abs(a) >= ANGLE_DEGREES)
            ? " PENDING" : " OK");
      for (int i = 0; i < AXES.length; i++) {
        if (health.axes[i].level() != HealthEvidence.Level.OK)
          status.append(' ').append(AXES[i]).append(' ').append(levels[i + 1]);
      }
      SmartDashboard.putString(key, status.toString());
      SmartDashboard.putString(anglesKey, health.angleStatus == CameraHealth.Status.TRACKING
          ? String.format(Locale.ROOT, "%s deg   Yaw %+.1f   Pitch %+.1f   Roll %+.1f",
              source, health.degrees[0], health.degrees[1], health.degrees[2])
          : health.angleStatus.name());
    }
  }
}
