package frc.robot.subsystems.vision;

import static frc.robot.Constants.VisionConstants.COMPARISON_MOTION_HISTORY_SECONDS;
import static frc.robot.Constants.VisionConstants.VISION_SEED_MAX_STALENESS_SECONDS;

import java.util.Arrays;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.interpolation.TimeInterpolatableBuffer;

/** Diagnostic calculations only. No access to CTRE, commands, camera settings or pose resets. */
final class CameraComparison {
  record Frame(double time, double x, double y, double sigma) {}
  record Point(double x, double y, double sigma) {
    double weight() { return 1.0 / (sigma * sigma); }
  }
  record Estimate(double time, int count, double x, double y, double sigma, double totalWeight) {
    static final Estimate EMPTY = new Estimate(
        Double.NaN, 0, Double.NaN, Double.NaN, Double.NaN, 0);
  }

  // All timestamps are in FPGA seconds. This history contains wheel/gyro motion only.
  private final TimeInterpolatableBuffer<Pose2d> motion =
      TimeInterpolatableBuffer.createBuffer(COMPARISON_MOTION_HISTORY_SECONDS);
  private Rotation2d fieldRotation = Rotation2d.kZero;
  private final double[] newest;
  private final Frame[] recent;
  private final Frame[] accepted;
  final Point[] batch;
  final Point[] peers;
  final double[] deviations;
  Estimate combined = Estimate.EMPTY;
  double peerTime;
  int peerCount;
  private int separated = -1;

  CameraComparison(int cameras) {
    newest = new double[cameras];
    recent = new Frame[cameras];
    accepted = new Frame[cameras];
    batch = new Point[cameras];
    peers = new Point[cameras];
    deviations = new double[cameras];
    reset();
  }

  void reset() {
    motion.clear();
    Arrays.fill(newest, Double.NEGATIVE_INFINITY);
    Arrays.fill(recent, null);
  }

  void setFieldRotation(Rotation2d offset) {
    fieldRotation = offset;
  }

  void addMotion(double time, Pose2d pose) {
    if (Double.isFinite(time) && Double.isFinite(pose.getX()) && Double.isFinite(pose.getY())
        && Double.isFinite(pose.getRotation().getRadians())) {
      motion.addSample(time, pose);
    }
  }

  /** Consume only new submissions for Option B. Retain at most one recent point per camera
   * separately for the dashboard, so cameras arriving in adjacent loops can still be compared. */
  void update(double now, Frame[] frames, boolean[] visible) {
    double reference = Double.NEGATIVE_INFINITY;
    for (int i = 0; i < frames.length; i++) {
      accepted[i] = null;
      var f = frames[i];
      if (!visible[i] || (recent[i] != null && !fresh(now, recent[i]))) recent[i] = null;
      if (f == null || !fresh(now, f) || f.time <= newest[i]) continue;
      accepted[i] = f;
      newest[i] = f.time;
      if (visible[i]) recent[i] = f;
      reference = Math.max(reference, f.time);
    }
    // Exclude duplicate submissions even in a batch containing other new frames.
    for (int i = 0; i < batch.length; i++) {
      batch[i] = align(accepted[i], reference);
    }
    combined = VisionPolicy.optionB(batch, reference);

    peerTime = Double.NEGATIVE_INFINITY;
    for (var f : recent) if (f != null) peerTime = Math.max(peerTime, f.time);
    peerCount = 0;
    for (int i = 0; i < peers.length; i++) {
      peers[i] = align(recent[i], peerTime);
      if (peers[i] != null) peerCount++;
    }
    if (peerCount == 0) peerTime = Double.NaN;
    separated = findSeparatedCamera();
    Arrays.fill(deviations, Double.NaN);
    if (peerCount < 2) return;
    if (peerCount == 2) {
      // Neither camera can identify the other as faulty. Preserve the full pair distance.
      int first = -1;
      for (int i = 0; i < peers.length; i++) {
        if (peers[i] == null) continue;
        if (first < 0) first = i;
        else deviations[first] = deviations[i] = separation(first, i);
      }
      return;
    }

    // One unweighted reference for the display and log. Option B above still uses every
    // eligible camera, including the one that stands apart.
    double sx = 0, sy = 0;
    int count = 0;
    for (int i = 0; i < peers.length; i++) {
      if (peers[i] == null || i == separated) continue;
      sx += peers[i].x;
      sy += peers[i].y;
      count++;
    }
    double x = sx / count, y = sy / count;
    for (int i = 0; i < peers.length; i++) {
      Point p = peers[i];
      if (p != null) deviations[i] = Math.hypot(p.x - x, p.y - y);
    }
  }

  /** Maximum spacing within the diagnostic reference group. No change to the consensus itself. */
  double referenceSpread() {
    if (peerCount < 3) return Double.NaN;
    double spread = 0;
    for (int i = 0; i < peers.length; i++) {
      if (i == separated || peers[i] == null) continue;
      for (int j = 0; j < i; j++) {
        if (j != separated && peers[j] != null) spread = Math.max(spread, separation(i, j));
      }
    }
    return spread;
  }

  /** For a given camera, require two other cameras that agree independently of it. */
  double nearestPeerPair(int slot) {
    double distance = Double.POSITIVE_INFINITY;
    for (int i = 0; i < peers.length; i++) {
      if (i == slot || peers[i] == null) continue;
      for (int j = 0; j < i; j++) {
        if (j != slot && peers[j] != null) distance = Math.min(distance, separation(i, j));
      }
    }
    return Double.isFinite(distance) ? distance : Double.NaN;
  }

  Frame newFrame(int slot) { return accepted[slot]; }

  int separatedCamera() {
    return separated;
  }

  /** Name one camera only when it is farther from every peer than the peers are
   * from each other. With two cameras there is no way to assign responsibility. */
  private int findSeparatedCamera() {
    if (peerCount < 3) return -1;
    for (int i = 0; i < peers.length; i++) {
      if (peers[i] == null) continue;
      double nearest = Double.POSITIVE_INFINITY, spread = 0;
      for (int j = 0; j < peers.length; j++) {
        if (j == i || peers[j] == null) continue;
        nearest = Math.min(nearest, separation(i, j));
        for (int k = 0; k < j; k++) {
          if (k != i && peers[k] != null) spread = Math.max(spread, separation(j, k));
        }
      }
      if (nearest > spread) return i;
    }
    return -1;
  }

  private double separation(int i, int j) {
    return Math.hypot(peers[i].x - peers[j].x, peers[i].y - peers[j].y);
  }

  private static boolean fresh(double now, Frame f) {
    return f.time <= now && now - f.time <= VISION_SEED_MAX_STALENESS_SECONDS
        && Double.isFinite(f.x) && Double.isFinite(f.y)
        && f.sigma > 0 && Double.isFinite(f.sigma) && Double.isFinite(1 / (f.sigma * f.sigma));
  }

  private Point align(Frame f, double time) {
    if (f == null || !Double.isFinite(time)) return null;
    if (f.time == time) return new Point(f.x, f.y, f.sigma);
    // WPILib clamps out-of-range requests. Do not call extrapolated points aligned.
    var samples = motion.getInternalBuffer();
    if (samples.isEmpty() || f.time < samples.firstKey() || time > samples.lastKey()) return null;
    var at = motion.getSample(f.time).orElseThrow();
    var to = motion.getSample(time).orElseThrow();
    var delta = to.getTranslation().minus(at.getTranslation()).rotateBy(fieldRotation);
    return new Point(f.x + delta.getX(), f.y + delta.getY(), f.sigma);
  }
}
