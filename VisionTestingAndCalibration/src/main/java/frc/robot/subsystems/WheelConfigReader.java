package frc.robot.subsystems;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;

/** Single-flight configuration reads. Only the scheduler starts, polls and abandons a capture. */
final class WheelConfigReader implements AutoCloseable {
  record Reading(int id, int status, boolean counterClockwise, double offset) {
    boolean matches(int expectedId, double expectedOffset) {
      return status == 0 && id == expectedId && counterClockwise
          && Math.abs(WheelZero.wrap(offset - expectedOffset)) < .0005;
    }
  }

  record Attempt(Reading reading, int number, double elapsedMs) {
    boolean retry() { return reading.status() != 0 && number < 4; }
  }

  private final ThreadPoolExecutor worker;
  private final BooleanSupplier disabled;
  private final IntFunction<Reading> read;
  private volatile boolean active;
  private CompletableFuture<Attempt> pending;
  private int failures;

  WheelConfigReader(BooleanSupplier disabled, IntFunction<Reading> read) {
    this.disabled = disabled;
    this.read = read;
    worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(1), task -> {
      var thread = new Thread(task, "WheelConfigReader");
      thread.setDaemon(true);
      return thread;
    });
    worker.prestartCoreThread();
  }

  boolean begin() {
    // Never queue another capture behind a stalled native call, or reuse its answer.
    if (pending != null && !pending.isDone()) return false;
    pending = null;
    failures = 0;
    active = true;
    return true;
  }

  /** Null means still waiting. One call per scheduler tick, one module at a time. */
  Attempt poll(int module) {
    if (!active) throw new IllegalStateException("Capture inactive");
    if (pending == null) {
      int number = failures + 1;
      pending = CompletableFuture.supplyAsync(() -> {
        if (!active || !disabled.getAsBoolean()) throw new IllegalStateException("Capture aborted");
        long start = System.nanoTime();
        Reading reading = read.apply(module);
        return new Attempt(reading, number, (System.nanoTime() - start) / 1e6);
      }, worker);
      return null;
    }
    Attempt result = pending.getNow(null);
    if (result != null) {
      pending = null;
      failures = result.retry() ? result.number() : 0;
    }
    return result;
  }

  // A cancelled future could look done while Phoenix is still running. Let the call drain.
  void abandon() { active = false; }

  @Override public void close() {
    abandon();
    worker.shutdown();
  }
}
