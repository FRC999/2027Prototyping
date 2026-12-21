package frc.robot.trial;

/** One press, one stationary window. Every non-IDLE state inhibits motion. */
final class CaptureGate {
  enum Phase { IDLE, SETTLING, COLLECTING, FINISHED, ABORTED }
  private Phase phase = Phase.IDLE;
  private double pressed, stillSince, start;

  Phase phase() { return phase; }
  boolean holding() { return phase != Phase.IDLE; }

  void tick(double now, boolean a, boolean centered, boolean still) {
    switch (phase) {
      case IDLE -> {
        if (a) {
          pressed = stillSince = now;
          phase = Phase.SETTLING;
        }
      }
      case SETTLING -> {
        if (now - pressed > 3) phase = Phase.ABORTED;
        else if (!centered || !still) stillSince = now;
        else if (now - stillSince >= .4) {
          start = now;
          phase = Phase.COLLECTING;
        }
      }
      case COLLECTING -> {
        if (!centered || !still) phase = Phase.ABORTED;
        else if (now - start >= 4) phase = Phase.FINISHED;
      }
      case FINISHED, ABORTED -> {
        if (!a && centered && still) phase = Phase.IDLE;
      }
    }
  }

  boolean fresh(double timestamp, double last, double now) {
    return phase == Phase.COLLECTING && timestamp >= start && timestamp > last
        && timestamp <= now && now - timestamp <= .25;
  }
}
