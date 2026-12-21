package frc.robot.subsystems;

/** One-use authorization. Time is monotonic FPGA seconds. */
public final class SteerGuard {
  public enum State { OFF, ARMED, WAIT_RELEASE, READY, STEERING, DRIVING, RELEASED, TIMEOUT, FAULT }
  private State state = State.OFF;
  private boolean drive;

  public boolean driveSelected() { return drive; }
  public boolean moving() { return state == State.STEERING || state == State.DRIVING; }

  // A small voltage is the command. This is an independent measured speed trip.
  static boolean wheelOK(double degrees, double mps, boolean running) {
    return Math.abs(degrees) <= 3 && (running ? mps >= -.05 && mps <= .60 : Math.abs(mps) < .03);
  }
  private double expires;

  public State state() { return state; }
  public double deadline() { return expires; }
  public void expire(double now) {
    if (state == State.ARMED && now >= expires) state = State.TIMEOUT;
  }
  public void cancel() { state = State.OFF; drive = false; }

  public void arm(double now, boolean allowed) { arm(now, allowed, false); }

  public void arm(double now, boolean allowed, boolean motorCheck) {
    drive = motorCheck;
    state = allowed ? State.ARMED : State.FAULT;
    expires = now + 30;
  }

  public boolean update(double now, boolean testEnabled, boolean healthy, boolean left, boolean right) {
    if (state != State.ARMED && state != State.WAIT_RELEASE
        && state != State.READY && !moving()) return false;
    if (!(now < expires)) state = State.TIMEOUT;
    else if (!healthy || !testEnabled) state = State.FAULT;
    else if (state == State.ARMED) state = State.WAIT_RELEASE;
    else if (state == State.WAIT_RELEASE && !left && !right) state = State.READY;
    else if (state == State.READY && left && right) {
      state = drive ? State.DRIVING : State.STEERING;
      expires = now + 2;
    } else if (moving() && !(left && right)) state = State.RELEASED;
    return moving();
  }
}
