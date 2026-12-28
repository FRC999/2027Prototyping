package frc.robot.subsystems.vision;

import static frc.robot.Constants.VisionConstants.Health.*;
import static frc.robot.Constants.VisionConstants.VISION_SEED_MAX_STALENESS_SECONDS;
import java.util.Arrays;

/** One camera's evidence only. No authority to accept, reject or weight any measurement. */
final class CameraHealth {
  enum Status { OFFLINE, NO_DATA, NEED_PEERS, NO_CONSENSUS, NO_MULTITAG, NO_IMU, INVALID, TRACKING }

  final HealthEvidence position = HealthEvidence.position();
  final HealthEvidence[] axes = {
      HealthEvidence.angle(), HealthEvidence.angle(), HealthEvidence.angle()};
  final double[] baseline;
  final double[] degrees = new double[axes.length];
  final double[] raw = new double[axes.length];
  Status xyStatus, angleStatus;
  double capture;
  boolean xyVote, angleVote;

  CameraHealth(Baseline healthy) {
    baseline = healthy == null ? new double[0]
        : new double[] {healthy.yawDeg(), healthy.pitchDeg(), healthy.rollDeg()};
    reset();
  }

  void reset() {
    capture = Double.NEGATIVE_INFINITY;
    position.reset();
    for (var axis : axes) axis.reset();
    unavailable(Status.NO_DATA);
  }

  private void unavailable(Status status) {
    xyStatus = angleStatus = status;
    Arrays.fill(degrees, Double.NaN);
    Arrays.fill(raw, Double.NaN);
  }

  private static Status peerStatus(double deviation, double spread) {
    if (!Double.isFinite(spread) || !Double.isFinite(deviation)) return Status.NEED_PEERS;
    return spread > PEER_SPREAD_METERS ? Status.NO_CONSENSUS : Status.TRACKING;
  }

  void update(double now, boolean connected, boolean visible, double time,
      double deviation, double spread, boolean multi, double[] difference) {
    xyVote = angleVote = false;
    if (!connected || !visible || !Double.isFinite(time) || time <= capture) {
      if (!connected) unavailable(Status.OFFLINE);
      else if (!visible || now - capture > VISION_SEED_MAX_STALENESS_SECONDS) unavailable(Status.NO_DATA);
      else xyStatus = peerStatus(deviation, spread);
      position.expire(now);
      for (var axis : axes) axis.expire(now);
      return;
    }
    capture = time;
    xyStatus = peerStatus(deviation, spread);
    if (xyStatus == Status.TRACKING) {
      xyVote = true;
      position.add(time, deviation);
    }
    if (!xyVote) position.expire(time);

    // Each axis votes independently. Never learn a possibly damaged mount automatically.
    angleStatus = !multi ? Status.NO_MULTITAG : difference == null ? Status.NO_IMU : Status.TRACKING;
    if (angleStatus == Status.TRACKING) {
      for (double value : difference) if (!Double.isFinite(value)) angleStatus = Status.INVALID;
    }
    angleVote = angleStatus == Status.TRACKING;
    for (int i = 0; i < axes.length; i++) {
      if (angleVote) {
        raw[i] = difference[i];
        degrees[i] = baseline.length == 0 ? raw[i] : Math.IEEEremainder(raw[i] - baseline[i], 360);
        axes[i].add(time, degrees[i]);
      } else {
        raw[i] = degrees[i] = Double.NaN;
        axes[i].expire(time);
      }
    }
  }
}
