package frc.robot.util;

import com.ctre.phoenix6.CANBus;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.littletonrobotics.junction.Logger;

/** Observe the configured drive bus independently of the scheduler and the roboRIO CAN counters. */
public final class CANivoreMonitor implements AutoCloseable {
  private record Sample(long when, double pollMs, int status, double utilization,
      int busOff, int txFull, int rec, int tec, long failures) {}

  private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(task -> {
    Thread t = new Thread(task, "CANivoreMonitor");
    t.setDaemon(true);
    return t;
  });
  private volatile Sample latest;
  private Sample published;
  private long failures;

  public CANivoreMonitor(CANBus bus) {
    worker.scheduleWithFixedDelay(() -> sample(bus), 0, 100, TimeUnit.MILLISECONDS);
  }

  private void sample(CANBus bus) {
    long start = System.nanoTime();
    try {
      // Phoenix reuses a mutable status object. Copy the fields on this worker.
      var s = bus.getStatus();
      long end = System.nanoTime();
      if (!s.Status.isOK()) failures++;
      latest = new Sample(end, (end - start) / 1e6, s.Status.value, s.BusUtilization,
          s.BusOffCount, s.TxFullCount, s.REC, s.TEC, failures);
    } catch (RuntimeException e) {
      long end = System.nanoTime();
      latest = new Sample(end, (end - start) / 1e6, Integer.MIN_VALUE, Double.NaN,
          -1, -1, -1, -1, ++failures);
    }
  }

  /** Only the robot thread writes AdvantageKit. Age continues increasing if polling stalls. */
  public void publish() {
    Sample s = latest;
    Logger.recordOutput("CANivore/AgeMs", s == null ? -1L : (System.nanoTime() - s.when()) / 1_000_000L);
    if (s == null || s == published) return;
    published = s;
    Logger.recordOutput("CANivore/PollMs", s.pollMs());
    Logger.recordOutput("CANivore/Status", s.status());
    Logger.recordOutput("CANivore/PollFailures", s.failures());
    Logger.recordOutput("CANivore/LoadPct", s.utilization() * 100);
    Logger.recordOutput("CANivore/BusOff", s.busOff());
    Logger.recordOutput("CANivore/TxFull", s.txFull());
    Logger.recordOutput("CANivore/REC", s.rec());
    Logger.recordOutput("CANivore/TEC", s.tec());
  }

  @Override public void close() { worker.shutdown(); }
}
