package frc.robot.trial;

/** One disabled arm permits one fresh Teleop hold. No automatic restart on recovery. */
public final class TrialGuard {
  public enum Phase { IDLE, ARMED, WAIT_RELEASE, READY, RUNNING, ABORTED, COMPLETE }
  // Only continuous manual practice can outlast a 20 s evaluation. Both retain the
  // one-use disabled arm, 30 s ready window and release-to-abort behavior.
  private final boolean practice;
  public TrialGuard() { this(false); }
  TrialGuard(boolean practice) { this.practice = practice; }

  private Phase phase = Phase.IDLE;
  private String reason = "NOT_RUN";
  private double deadline;

  public Phase phase() { return phase; }
  public String reason() { return reason; }
  public double deadline() { return deadline; }
  public boolean active() {
    return switch (phase) {
      case ARMED, WAIT_RELEASE, READY, RUNNING -> true;
      default -> false;
    };
  }

  public void arm(double now, boolean disabledTeleop, boolean released, String fault) {
    if (!disabledTeleop || !released || active() || !Double.isFinite(now)) abort("INVALID_ARM");
    else if (!fault.isEmpty()) abort(fault);
    else {
      phase = Phase.ARMED;
      reason = "ENABLE_TELEOP";
      deadline = now + 30;
    }
  }

  public void abort(String cause) {
    reason = cause;
    phase = Phase.ABORTED;
  }

  public void finish() {
    if (phase == Phase.RUNNING) {
      phase = Phase.COMPLETE;
      reason = "VERIFY_PHYSICAL_STOP";
    }
  }

  public boolean tick(double now, boolean teleop, boolean enabled, boolean left, boolean right,
                      String fault) {
    if (!active()) return false;
    if (!teleop || (!enabled && phase != Phase.ARMED)) abort("MODE_OR_DISABLE");
    else if (!fault.isEmpty()) abort(fault);
    else if (!Double.isFinite(now) || !(now < deadline)) abort("TIMEOUT");
    else if (enabled) {
      switch (phase) {
        case ARMED, WAIT_RELEASE -> {
          phase = left || right ? Phase.WAIT_RELEASE : Phase.READY;
          reason = phase == Phase.READY ? "HOLD_BOTH" : "RELEASE_BOTH";
        }
        case READY -> {
          if (left && right) {
            phase = Phase.RUNNING;
            deadline = practice ? Double.POSITIVE_INFINITY : now + 20;
            reason = "HOLD_TO_RUN";
          }
        }
        case RUNNING -> { if (!left || !right) abort("RELEASED"); }
        default -> throw new IllegalStateException();
      }
    }
    return phase == Phase.RUNNING;
  }
}
