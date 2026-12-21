package frc.robot.trial;

import static org.junit.jupiter.api.Assertions.*;
import frc.robot.trial.CaptureGate.Phase;
import org.junit.jupiter.api.Test;

class CaptureGateTest {
  private final CaptureGate gate = new CaptureGate();

  @Test void settleFreshnessAndRelease() {
    gate.tick(1, false, true, true);
    assertFalse(gate.holding());
    gate.tick(2, true, false, false);
    gate.tick(2.3, false, true, false);
    gate.tick(2.5, false, true, true);
    assertEquals(Phase.SETTLING, gate.phase());
    gate.tick(3, false, true, true);
    assertEquals(Phase.COLLECTING, gate.phase());
    assertFalse(gate.fresh(2.99, 0, 3.1));
    assertFalse(gate.fresh(3, 3, 3.1));
    assertFalse(gate.fresh(3, 0, 3.4));
    assertFalse(gate.fresh(3.2, 0, 3.1));
    assertFalse(gate.fresh(Double.NaN, 0, 3.1));
    assertTrue(gate.fresh(3.05, 3, 3.1));
    gate.tick(7, true, true, true);
    assertEquals(Phase.FINISHED, gate.phase());
    gate.tick(8, true, true, true);
    gate.tick(9, false, false, true);
    assertTrue(gate.holding());
    gate.tick(10, false, true, true);
    assertFalse(gate.holding());
  }

  @Test void noMovingSampleOrRestart() {
    gate.tick(0, true, true, true);
    gate.tick(4, false, false, false);
    assertEquals(Phase.ABORTED, gate.phase());
    gate.tick(5, false, true, true);
    gate.tick(6, true, true, true);
    gate.tick(7, false, true, true);
    gate.tick(8, false, true, false);
    assertEquals(Phase.ABORTED, gate.phase());
    assertFalse(gate.fresh(8, 0, 8));
  }
}
