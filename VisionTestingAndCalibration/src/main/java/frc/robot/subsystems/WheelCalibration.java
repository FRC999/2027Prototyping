package frc.robot.subsystems;

import static frc.robot.Constants.WheelCalibrationConstants.SAMPLE_COUNT;

import java.util.Arrays;
import java.util.Locale;

/** A single all-or-nothing snapshot, in FL, FR, BL, BR order. No device writes. */
public final class WheelCalibration {
  public enum State { WAITING, READY, SAMPLING, FROZEN }
  public enum Action { NONE, CAPTURE, RESET }

  /** Angles already include the offset read from the CANcoder. Timestamps are per device. */
  public record Reading(double rotations, double timestamp, double appliedOffset) {}

  private final double[] first = new double[4];
  private final double[] sum = new double[4];
  private final double[] last = new double[4];
  private final int[] count = new int[4];
  private final String[] results = {"", "", "", ""};
  private State state = State.WAITING;

  public State state() { return state; }
  public String result(int module) { return results[module]; }
  public int progress() { return Arrays.stream(count).min().orElseThrow(); }

  /** A loss of readiness invalidates partial windows only. */
  public void unavailable() {
    if (state != State.FROZEN) state = State.WAITING;
  }

  public void update(Reading[] readings, Action action) {
    if (state == State.FROZEN) {
      if (action != Action.RESET) return;
      Arrays.fill(results, "");
      state = State.WAITING;
    }
    for (int i = 0; i < count.length; i++) {
      Reading r = readings[i];
      if (r == null || !Double.isFinite(r.rotations()) || !Double.isFinite(r.timestamp())
          || !Double.isFinite(r.appliedOffset())) {
        unavailable();
        return;
      }
    }
    if (state != State.SAMPLING) {
      state = State.READY;
      if (action != Action.CAPTURE) return;
      state = State.SAMPLING;
      Arrays.fill(count, 0);
      Arrays.fill(sum, 0);
      // Require 20 new frames per device after the button event.
      for (int i = 0; i < count.length; i++) last[i] = readings[i].timestamp();
      return;
    }
    for (int i = 0; i < count.length; i++) {
      Reading r = readings[i];
      if (count[i] == SAMPLE_COUNT || r.timestamp() <= last[i]) continue;
      last[i] = r.timestamp();
      if (count[i]++ == 0) first[i] = r.rotations();
      // Unwrap around the first reading, including across the CANcoder discontinuity.
      sum[i] += first[i] + wrap(r.rotations() - first[i]);
    }
    if (progress() < SAMPLE_COUNT) return;
    for (int i = 0; i < count.length; i++) {
      double offset = wrap(readings[i].appliedOffset() - sum[i] / SAMPLE_COUNT);
      results[i] = String.format(Locale.ROOT, "%.12f", offset);
    }
    state = State.FROZEN;
  }

  private static double wrap(double turns) {
    return turns - Math.floor(turns + 0.5);
  }
}
