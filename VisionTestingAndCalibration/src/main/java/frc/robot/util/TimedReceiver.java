package frc.robot.util;

import java.util.function.LongSupplier;
import org.littletonrobotics.junction.LogDataReceiver;
import org.littletonrobotics.junction.LogTable;
import org.littletonrobotics.junction.Logger;

/** Measure actual receiver work off the robot thread. Publish one summary per 50 tables. */
public final class TimedReceiver implements LogDataReceiver {
  record Window(long lastUs, long peakUs, double meanMs, double peakMs) {}

  private final LogDataReceiver receiver;
  private final LongSupplier clock;
  private final String key;
  private int count;
  private long total;
  private long peak;
  private long peakUs;
  private volatile Window latest;
  private Window published;

  public TimedReceiver(String name, LogDataReceiver receiver) {
    this(name, receiver, System::nanoTime);
  }

  TimedReceiver(String name, LogDataReceiver receiver, LongSupplier clock) {
    this.receiver = receiver;
    this.clock = clock;
    key = "Receiver/" + name + "/";
  }

  @Override public void start() { receiver.start(); }
  @Override public void end() { receiver.end(); }

  @Override public void putTable(LogTable table) throws InterruptedException {
    long start = clock.getAsLong();
    receiver.putTable(table);
    long elapsed = clock.getAsLong() - start;
    total += elapsed;
    if (elapsed >= peak) {
      peak = elapsed;
      peakUs = table.getTimestamp();
    }
    if (++count == 50) {
      latest = new Window(table.getTimestamp(), peakUs, total / (count * 1e6), peak / 1e6);
      count = 0;
      total = peak = 0;
    }
  }

  Window latest() { return latest; }

  /** Called only from robotPeriodic. The timestamp identifies the source table, not wall time. */
  public boolean publish() {
    Window w = latest();
    if (w == null || w == published) return false;
    published = w;
    Logger.recordOutput(key + "LastTableUs", w.lastUs());
    Logger.recordOutput(key + "PeakTableUs", w.peakUs());
    Logger.recordOutput(key + "MeanMs", w.meanMs());
    Logger.recordOutput(key + "PeakMs", w.peakMs());
    return true;
  }
}
