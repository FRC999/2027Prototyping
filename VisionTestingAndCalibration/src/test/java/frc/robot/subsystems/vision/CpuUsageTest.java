package frc.robot.subsystems.vision;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CpuUsageTest {
  @Test void linuxCountersUseAllCoresExcludeDoubleCountedGuestAndParseSpacesInProcessName() {
    var first = CpuUsage.Counters.parse("cpu  50 0 30 100 20 0 0 0 1 0",
        "300 (java main) S 0 0 0 0 0 0 0 0 0 0 40 10 1");
    var next = CpuUsage.Counters.parse("cpu  110 0 50 200 40 0 0 0 33 0",
        "300 (java main) S 0 0 0 0 0 0 0 0 0 0 70 20 1");
    assertTrue(Double.isNaN(first.since(null).systemPercent()));
    assertTrue(Double.isNaN(first.since(first).processPercent()));
    assertEquals(40, next.since(first).systemPercent());
    assertEquals(20, next.since(first).processPercent());
  }
}
