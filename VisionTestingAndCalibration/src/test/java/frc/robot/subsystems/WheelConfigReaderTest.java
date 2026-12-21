package frc.robot.subsystems;

import static org.junit.jupiter.api.Assertions.*;

import frc.robot.subsystems.WheelConfigReader.Attempt;
import frc.robot.subsystems.WheelConfigReader.Reading;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(5)
class WheelConfigReaderTest {
  private static final Reading FL = new Reading(21, 0, true, -.474365);

  private static Attempt next(WheelConfigReader reader, int module) throws InterruptedException {
    Attempt result;
    while ((result = reader.poll(module)) == null) Thread.sleep(1);
    return result;
  }

  @Test void stalledReadLeavesSchedulerFreeAndCancelledResultCannotCrossCaptures() throws Exception {
    var entered = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    var calls = new AtomicInteger();
    try (var reader = new WheelConfigReader(() -> true, i -> {
      if (calls.incrementAndGet() == 1) {
        entered.countDown();
        try {
          if (!release.await(3, TimeUnit.SECONDS)) throw new AssertionError("scheduler blocked");
        } catch (InterruptedException e) {
          throw new AssertionError(e);
        }
        return FL;
      }
      return new Reading(23, 0, true, -.498047);
    })) {
      assertTrue(reader.begin());
      assertNull(reader.poll(0));
      assertTrue(entered.await(1, TimeUnit.SECONDS));
      // The read cannot finish during any of these scheduler passes.
      for (int tick = 0; tick < 50; tick++) assertNull(reader.poll(0));
      assertEquals(1, calls.get());
      reader.abandon();
      assertThrows(IllegalStateException.class, () -> reader.poll(0));
      assertFalse(reader.begin());
      release.countDown();
      while (!reader.begin()) Thread.sleep(1);
      assertEquals(23, next(reader, 1).reading().id());
      assertEquals(2, calls.get());
    } finally {
      release.countDown();
    }
  }

  @Test void retriesAreBoundedAndSuccessResetsAttemptForNextModule() throws Exception {
    var calls = new AtomicInteger();
    try (var reader = new WheelConfigReader(() -> true, i ->
        calls.incrementAndGet() == 2 ? FL : new Reading(21 + i * 2, -1003, true, 0))) {
      assertTrue(reader.begin());
      assertTrue(next(reader, 0).retry());
      var recovered = next(reader, 0);
      assertEquals(2, recovered.number());
      assertFalse(recovered.retry());
      assertEquals(FL, recovered.reading());
      assertTrue(recovered.elapsedMs() >= 0);
      for (int attempt = 1; attempt <= 4; attempt++) {
        var failed = next(reader, 1);
        assertEquals(attempt, failed.number());
        assertEquals(-1003, failed.reading().status());
        assertEquals(attempt < 4, failed.retry());
      }
    }
  }

  @Test void workerChecksDisableAndPropagatesFailureWithoutReusingData() throws Exception {
    var calls = new AtomicInteger();
    try (var reader = new WheelConfigReader(() -> false, i -> {
      calls.incrementAndGet();
      return FL;
    })) {
      assertTrue(reader.begin());
      assertThrows(CompletionException.class, () -> next(reader, 0));
      assertEquals(0, calls.get());
    }
    try (var reader = new WheelConfigReader(() -> true, i -> {
      if (calls.incrementAndGet() == 1) throw new IllegalStateException("native read failed");
      return FL;
    })) {
      assertTrue(reader.begin());
      assertThrows(CompletionException.class, () -> next(reader, 0));
      reader.abandon();
      assertTrue(reader.begin());
      assertEquals(FL, next(reader, 0).reading());
    }
  }

  @Test void requireMatchingIdDirectionStatusAndWrappedOffset() {
    assertTrue(FL.matches(21, -.474365));
    assertTrue(FL.matches(21, .525635));
    assertFalse(FL.matches(23, -.474365));
    assertFalse(FL.matches(21, -.473));
    assertFalse(new Reading(21, 0, true, Double.NaN).matches(21, 0));
    assertFalse(new Reading(21, 0, false, 0).matches(21, 0));
    assertFalse(new Reading(21, -1003, true, 0).matches(21, 0));
  }
}
