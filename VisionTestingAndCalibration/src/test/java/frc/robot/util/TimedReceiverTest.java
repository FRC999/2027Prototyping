package frc.robot.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.littletonrobotics.junction.LogDataReceiver;
import org.littletonrobotics.junction.LogTable;

class TimedReceiverTest {
  @Test void forwardsLifecycleAndEachTableExactlyOnceAndResetsPeaks() throws Exception {
    var clock = new AtomicLong();
    var receiver = new LogDataReceiver() {
      int starts, writes, ends;
      @Override public void start() { starts++; }
      @Override public void end() { ends++; }
      @Override public void putTable(LogTable table) {
        assertEquals(++writes, table.getTimestamp());
        clock.addAndGet(writes == 17 ? 51_000_000L : 1_000_000L);
      }
    };
    var timer = new TimedReceiver("Test", receiver, clock::get);
    timer.start();
    assertFalse(timer.publish());
    for (int i = 1; i < 50; i++) timer.putTable(new LogTable(i));
    assertNull(timer.latest());
    timer.putTable(new LogTable(50));
    assertEquals(new TimedReceiver.Window(50, 17, 2, 51), timer.latest());
    assertTrue(timer.publish());
    assertFalse(timer.publish());
    for (int i = 51; i <= 100; i++) timer.putTable(new LogTable(i));
    assertEquals(new TimedReceiver.Window(100, 100, 1, 1), timer.latest());
    assertTrue(timer.publish());
    timer.end();
    assertEquals(1, receiver.starts);
    assertEquals(100, receiver.writes);
    assertEquals(1, receiver.ends);
  }

  @Test void preservesReceiverInterruption() {
    var timer = new TimedReceiver("Test", table -> { throw new InterruptedException(); });
    assertThrows(InterruptedException.class, () -> timer.putTable(new LogTable(7)));
    assertNull(timer.latest());
  }
}
