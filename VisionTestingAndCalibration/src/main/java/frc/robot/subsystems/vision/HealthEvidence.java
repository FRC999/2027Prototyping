package frc.robot.subsystems.vision;

import java.util.ArrayDeque;
import frc.robot.Constants.VisionConstants;
import static frc.robot.Constants.VisionConstants.Health.*;

/** One time series of diagnostic readings. No actuator or estimator access. */
final class HealthEvidence {
  enum Level { OK, WARNING, UNRELIABLE, SEVERE, INSPECT }

  /** The queue holds timestamps and votes only. A missing exposure never casts a vote. */
  static final class Window {
    final Level level;
    final double threshold;
    final double duration;
    final int minimum;
    private final ArrayDeque<Vote> votes = new ArrayDeque<>();
    private int hits;
    private record Vote(double time, boolean hit) {}

    Window(Level level, double threshold, double duration, int minimum) {
      this.level = level;
      this.threshold = threshold;
      this.duration = duration;
      this.minimum = minimum;
    }

    boolean add(double time, double value) {
      boolean hit = Math.abs(value) >= threshold;
      if (votes.isEmpty() && !hit) return false;
      votes.addLast(new Vote(time, hit));
      if (hit) hits++;
      // Keep the first exposure on or immediately before the window boundary.
      // Start timing at an actual excursion, not at a prior healthy observation.
      while (votes.size() > 1) {
        Vote oldest = votes.removeFirst();
        if (time - votes.getFirst().time < duration) {
          votes.addFirst(oldest);
          break;
        }
        if (oldest.hit) hits--;
      }
      if (hits == 0) votes.clear();
      return hit && span() >= duration && count() >= minimum && fraction() >= REQUIRED_FRACTION;
    }

    int count() { return votes.size(); }
    double fraction() { return votes.isEmpty() ? 0 : (double) hits / count(); }
    double span() { return votes.isEmpty() ? 0 : votes.getLast().time - votes.getFirst().time; }
    void clear() {
      votes.clear();
      hits = 0;
    }
  }

  final Window[] windows;
  private final double normalBelow;
  private double lastTime = Double.NEGATIVE_INFINITY;
  private double recoveryStart;
  private int good;
  private Level level = Level.OK;

  static HealthEvidence position() {
    return new HealthEvidence(WARNING_METERS,
        new Window(Level.WARNING, WARNING_METERS, WARNING_SECONDS, NORMAL_SAMPLES),
        new Window(Level.UNRELIABLE, UNRELIABLE_METERS, UNRELIABLE_SECONDS, NORMAL_SAMPLES),
        new Window(Level.SEVERE, SEVERE_METERS, SEVERE_SECONDS, SEVERE_SAMPLES),
        new Window(Level.INSPECT, WARNING_METERS, INSPECT_SECONDS, NORMAL_SAMPLES));
  }

  static HealthEvidence angle() {
    return new HealthEvidence(ANGLE_DEGREES,
        new Window(Level.WARNING, ANGLE_DEGREES, ANGLE_SECONDS, NORMAL_SAMPLES),
        new Window(Level.INSPECT, ANGLE_DEGREES, INSPECT_SECONDS, NORMAL_SAMPLES));
  }

  private HealthEvidence(double normalBelow, Window... windows) {
    this.normalBelow = normalBelow;
    this.windows = windows;
  }

  void add(double time, double value) {
    if (!Double.isFinite(time) || !Double.isFinite(value) || time <= lastTime) return;
    expire(time);
    lastTime = time;
    for (Window window : windows) {
      if (window.add(time, value) && window.level.ordinal() > level.ordinal()) level = window.level;
    }
    if (Math.abs(value) >= normalBelow) {
      good = 0;
    } else {
      if (good++ == 0) recoveryStart = time;
      if (good >= NORMAL_SAMPLES && recoverySeconds() >= RECOVERY_SECONDS) {
        level = Level.OK;
        for (Window window : windows) window.clear();
      }
    }
  }

  /** Lose pending evidence across a gap. Confirmed warnings still need a measured recovery. */
  void expire(double now) {
    if (now - lastTime > VisionConstants.VISION_SEED_MAX_STALENESS_SECONDS && Double.isFinite(lastTime)) {
      clearPending();
    }
  }

  private void clearPending() {
    for (Window window : windows) window.clear();
    good = 0;
    lastTime = Double.NEGATIVE_INFINITY;
  }

  void reset() {
    clearPending();
    level = Level.OK;
  }

  Level level() { return level; }
  int recoveryCount() { return good; }
  double recoverySeconds() { return good == 0 ? 0 : lastTime - recoveryStart; }
}
