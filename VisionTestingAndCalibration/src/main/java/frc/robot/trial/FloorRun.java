package frc.robot.trial;

import frc.robot.trial.DriverControls.Mode;

/** Short independent forward trials. No heading correction or automatic speed progression. */
final class FloorRun {
  static final double DURATION = 2.0;
  static final double FINISH_AT = DURATION - .020;
  static final double RAMP = .40;
  private boolean releasedLow;
  private boolean completedMid;
  private boolean completedHigh;

  private boolean qualifying, sprintReady;
  private double stoppedAt = Double.NaN;
  private double peakSpeed;

  static double ramp(Mode mode) {
    if (mode == Mode.FLOOR_SPRINT) return .90;
    return mode == Mode.FLOOR_FAST ? .80 : RAMP;
  }

  void begin(Mode mode) {
    sprintReady = false;
    stoppedAt = Double.NaN;
    qualifying = mode == Mode.FLOOR_FAST;
    peakSpeed = 0;
  }

  void observe(double yawDeg, double lateralMps, double forwardMps) {
    qualifying &= Math.abs(yawDeg) <= 2 && Math.abs(lateralMps) <= .06;
    peakSpeed = Math.max(peakSpeed, forwardMps);
  }

  void finishFast(double now, String reason, double minMeters, double maxMeters) {
    if (qualifying && peakSpeed >= 1.75 && minMeters >= 2 && maxMeters <= 2.5
        && maxMeters - minMeters <= .10 && reason.equals("VERIFY_PHYSICAL_STOP")) stoppedAt = now;
    qualifying = false;
  }

  boolean pendingStop() { return Double.isFinite(stoppedAt); }

  void observeStop(double now, boolean healthy, double maxSpeed, double maxCoast, double yawDeg) {
    if (!pendingStop()) return;
    double elapsed = now - stoppedAt;
    if (!healthy || !(elapsed >= 0 && elapsed <= .60 && maxCoast <= .15 && Math.abs(yawDeg) <= 2)) {
      stoppedAt = Double.NaN;
    } else if (elapsed >= .30) {
      sprintReady = maxSpeed < .03;
      stoppedAt = Double.NaN;
    }
  }

  String permission(Mode mode) {
    if (mode == Mode.FLOOR_MID && !releasedLow) return "RELEASE_LOW_FIRST";
    if (mode == Mode.FLOOR_HIGH && !completedMid) return "RUN_MID_FIRST";
    if (mode == Mode.FLOOR_FAST && !completedHigh) return "COMPLETE_HIGH_FIRST";
    if (mode == Mode.FLOOR_SPRINT && !sprintReady) return "VERIFY_2MPS_STOP_FIRST";
    return "";
  }

  // Only count an observed early release after actual forward travel on every module.
  void record(Mode mode, String reason, double elapsed, double minTravel) {
    if (!(minTravel >= .04 && elapsed >= .35 && elapsed <= DURATION + .08)) return;
    if (mode == Mode.FLOOR_LOW && reason.equals("RELEASED") && elapsed < DURATION) releasedLow = true;
    if (mode == Mode.FLOOR_HIGH && completedMid && elapsed >= FINISH_AT - 1e-9
        && minTravel >= .80 && reason.equals("VERIFY_PHYSICAL_STOP")) completedHigh = true;
    if (mode == Mode.FLOOR_MID && releasedLow && elapsed >= 1
        && (reason.equals("RELEASED") || reason.equals("VERIFY_PHYSICAL_STOP"))) completedMid = true;
  }

  static double demand(Mode mode, double elapsed) {
    if (!(elapsed > 0 && elapsed < DURATION)) return 0;
    return mode.speed * Math.min(1, Math.min(elapsed, DURATION - elapsed) / ramp(mode));
  }

  static String wheelFault(Mode mode, double degrees, double mps, double travel) {
    if (!(Math.abs(degrees) <= (mode == Mode.FLOOR_SPRINT ? 3 : 5))) return "CHECK_ALIGNMENT";
    if (!(mps >= -.08 && mps <= mode.speed + .20)) return "WHEEL_SPEED";
    // The nominal profile integrates to speed * (duration minus ramp). This is an encoder trip,
    // never a guarantee of physical distance or clearance.
    if (!(travel >= -.025 && travel <= mode.speed * (DURATION - ramp(mode)) + .10)) return "WHEEL_TRAVEL";
    return "";
  }

  static String motionFault(double yawDeg, double yawRate, double strafe, double packetAge) {
    if (!(packetAge >= 0 && packetAge < .080)) return "DS_STALE";
    if (!(Math.abs(yawDeg) <= 5 && Math.abs(yawRate) <= 30)) return "YAW";
    if (!(Math.abs(strafe) <= .12)) return "STRAFE";
    return "";
  }
}
