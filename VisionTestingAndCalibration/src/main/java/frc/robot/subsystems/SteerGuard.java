package frc.robot.subsystems;

/** One-use authorization. Time is monotonic FPGA seconds. */
public final class SteerGuard {
  public enum State { OFF, ARMED, WAIT_RELEASE, READY, STEERING, RELEASED, TIMEOUT, FAULT }
  private State state = State.OFF;
  private double expires;

  public State state() { return state; }
  public double deadline() { return expires; }
  public void expire(double now) {
    if (state == State.ARMED && now >= expires) state = State.TIMEOUT;
  }
  public void cancel() { state = State.OFF; }

  public void arm(double now, boolean allowed) {
    state = allowed ? State.ARMED : State.FAULT;
    expires = now + 30;
  }

  public boolean update(double now, boolean testEnabled, boolean healthy, boolean left, boolean right) {
    if (state != State.ARMED && state != State.WAIT_RELEASE
        && state != State.READY && state != State.STEERING) return false;
    if (!(now < expires)) state = State.TIMEOUT;
    else if (!healthy || !testEnabled) state = State.FAULT;
    else if (state == State.ARMED) state = State.WAIT_RELEASE;
    else if (state == State.WAIT_RELEASE && !left && !right) state = State.READY;
    else if (state == State.READY && left && right) {
      state = State.STEERING;
      expires = now + 2;
    } else if (state == State.STEERING && !(left && right)) state = State.RELEASED;
    return state == State.STEERING;
  }
}
